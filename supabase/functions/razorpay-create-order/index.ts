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
    if(!/^[0-9a-f-]{36}$/i.test(bookingId)) return reply(400,{error:"Invalid booking id"});
    const {data:booking,error:bookingError}=await admin.from("bookings").select("id,user_id,booking_code,total_amount,status,payment_method").eq("id",bookingId).eq("user_id",actor.id).maybeSingle();
    if(bookingError||!booking) return reply(404,{error:"Booking not found"});
    if(booking.payment_method!=="razorpay"||booking.status!=="pending_payment") return reply(409,{error:"Booking is not awaiting Razorpay payment"});
    const rp=razorpayAuth();
    let {data:payment,error:paymentError}=await admin.from("payments").select("id,status,provider_order_id,amount").eq("booking_id",bookingId).eq("user_id",actor.id).eq("method","razorpay").maybeSingle();
    if(paymentError||!payment) return reply(404,{error:"Payment record not found"});
    if(payment.provider_order_id) return reply(200,{key_id:rp.id,order_id:payment.provider_order_id,amount:Math.round(Number(payment.amount)*100),currency:"INR",booking_id:bookingId});
    const {data:claimed,error:claimError}=await admin.from("payments").update({status:"creating",updated_at:new Date().toISOString()}).eq("id",payment.id).eq("status","pending").is("provider_order_id",null).select("id").maybeSingle();
    if(claimError) throw claimError;
    if(!claimed) return reply(409,{error:"Payment order creation is already in progress. Retry shortly."});
    const amount=Math.round(Number(booking.total_amount)*100);
    if(!Number.isSafeInteger(amount)||amount<=0) return reply(400,{error:"Invalid booking amount"});
    const response=await fetch("https://api.razorpay.com/v1/orders",{
      method:"POST",headers:{"Authorization":rp.header,"Content-Type":"application/json"},
      body:JSON.stringify({amount,currency:"INR",receipt:booking.booking_code,notes:{booking_id:bookingId}})
    });
    const order=await response.json();
    if(!response.ok) {
      await admin.from("payments").update({status:"pending",updated_at:new Date().toISOString()}).eq("id",payment.id);
      return reply(502,{error:"Payment provider could not create the order"});
    }
    const {error:updateError}=await admin.from("payments").update({provider:"razorpay",provider_order_id:order.id,status:"pending",updated_at:new Date().toISOString()}).eq("id",payment.id);
    if(updateError) throw updateError;
    return reply(200,{key_id:rp.id,order_id:order.id,amount,currency:"INR",booking_id:bookingId});
  } catch(e) {
    const message=e instanceof Error?e.message:"Unexpected server error";
    console.error("razorpay-create-order failed",e);
    return reply(message.includes("credentials")?503:500,{error:message.includes("credentials")?"Online payments are not configured yet":"Unable to start payment. Please retry."});
  }
});
