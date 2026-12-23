import { createClient } from "npm:@supabase/supabase-js@2";
const cors = {
  "Access-Control-Allow-Origin": Deno.env.get("APP_ORIGIN") ?? "https://vehicle-rental-management-system-samarth-3d1c.vercel.app",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Content-Type": "application/json",
};
function reply(status:number, body:Record<string,unknown>) {
  return new Response(JSON.stringify(body), { status, headers: cors });
}
function equalHex(a:string,b:string) {
  if (a.length !== b.length) return false;
  let diff=0;
  for(let i=0;i<a.length;i++) diff |= a.charCodeAt(i)^b.charCodeAt(i);
  return diff===0;
}
async function hmacHex(secret:string,message:string) {
  const key=await crypto.subtle.importKey("raw",new TextEncoder().encode(secret),{name:"HMAC",hash:"SHA-256"},false,["sign"]);
  const sig=await crypto.subtle.sign("HMAC",key,new TextEncoder().encode(message));
  return [...new Uint8Array(sig)].map(x=>x.toString(16).padStart(2,"0")).join("");
}
function clients(authHeader:string) {
  const url=Deno.env.get("SUPABASE_URL")!;
  const anon=Deno.env.get("SUPABASE_ANON_KEY")!;
  const service=Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
  const user=createClient(url,anon,{global:{headers:{Authorization:authHeader}}});
  const admin=createClient(url,service,{auth:{persistSession:false,autoRefreshToken:false}});
  return {user,admin};
}
function razorpayAuth() {
  const id=Deno.env.get("RAZORPAY_KEY_ID");
  const secret=Deno.env.get("RAZORPAY_KEY_SECRET");
  if(!id||!secret) throw new Error("Razorpay credentials are not configured on the server");
  return {id,secret,header:"Basic "+btoa(id+":"+secret)};
}

Deno.serve(async (req:Request)=>{
  if(req.method==="OPTIONS") return new Response("ok",{headers:cors});
  if(req.method!=="POST") return reply(405,{error:"Method not allowed"});
  try {
    const authHeader=req.headers.get("Authorization")??"";
    if(!authHeader.startsWith("Bearer ")) return reply(401,{error:"Authentication required"});
    const {user,admin}=clients(authHeader);
    const {data:{user:actor},error:authError}=await user.auth.getUser();
    if(authError||!actor) return reply(401,{error:"Invalid session"});
    const body=await req.json();
    const bookingId=String(body.booking_id??"");
    const orderId=String(body.razorpay_order_id??"");
    const paymentId=String(body.razorpay_payment_id??"");
    const signature=String(body.razorpay_signature??"");
    if(!bookingId||!orderId||!paymentId||!/^[a-f0-9]{64}$/i.test(signature)) return reply(400,{error:"Invalid payment response"});
    const rp=razorpayAuth();
    const expected=await hmacHex(rp.secret,orderId+"|"+paymentId);
    if(!equalHex(expected,signature.toLowerCase())) return reply(400,{error:"Payment signature verification failed"});
    const {data:payment,error}=await admin.from("payments").select("id,booking_id,user_id,amount,provider_order_id,status").eq("booking_id",bookingId).eq("user_id",actor.id).eq("provider_order_id",orderId).eq("method","razorpay").maybeSingle();
    if(error||!payment) return reply(404,{error:"Payment order not found"});
    const response=await fetch("https://api.razorpay.com/v1/payments/"+encodeURIComponent(paymentId),{headers:{Authorization:rp.header}});
    const providerPayment=await response.json();
    if(!response.ok||providerPayment.order_id!==orderId||providerPayment.currency!=="INR"||providerPayment.amount!==Math.round(Number(payment.amount)*100)||!["authorized","captured"].includes(providerPayment.status)) return reply(400,{error:"Payment provider status or amount did not match"});
    const nextStatus=providerPayment.status==="captured"?"captured":"authorized";
    const {error:updateError}=await admin.from("payments").update({provider:"razorpay",provider_payment_id:paymentId,status:nextStatus,signature_verified:true,paid_at:nextStatus==="captured"?new Date().toISOString():null,updated_at:new Date().toISOString()}).eq("id",payment.id);
    if(updateError) throw updateError;
    if(nextStatus==="captured") await admin.from("bookings").update({status:"confirmed",updated_at:new Date().toISOString()}).eq("id",bookingId).eq("status","pending_payment");
    return reply(200,{verified:true,status:nextStatus,booking_id:bookingId});
  } catch(e) { console.error("razorpay-verify-payment failed",e); return reply(500,{error:"Unable to verify payment. Contact support if money was debited."}); }
});
