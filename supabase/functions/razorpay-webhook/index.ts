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
  if(req.method!=="POST") return reply(405,{error:"Method not allowed"});
  try {
    const secret=Deno.env.get("RAZORPAY_WEBHOOK_SECRET");
    if(!secret) return reply(503,{error:"Webhook secret is not configured"});
    const raw=await req.text();
    const supplied=req.headers.get("x-razorpay-signature")??"";
    const eventId=req.headers.get("x-razorpay-event-id")??"";
    if(!eventId||!/^[a-f0-9]{64}$/i.test(supplied)) return reply(400,{error:"Missing or invalid webhook headers"});
    const expected=await hmacHex(secret,raw);
    if(!equalHex(expected,supplied.toLowerCase())) return reply(400,{error:"Invalid webhook signature"});
    const payload=JSON.parse(raw);
    const {admin}=clients("Bearer "+Deno.env.get("SUPABASE_SERVICE_ROLE_KEY"));
    const digest=[...new Uint8Array(await crypto.subtle.digest("SHA-256",new TextEncoder().encode(raw)))].map(x=>x.toString(16).padStart(2,"0")).join("");
    const {data:existing}=await admin.from("payment_webhook_events").select("id,processing_status").eq("provider","razorpay").eq("provider_event_id",eventId).maybeSingle();
    if(existing?.processing_status==="processed"||existing?.processing_status==="ignored") return reply(200,{received:true,duplicate:true});
    if(!existing) {
      const {error:insertError}=await admin.from("payment_webhook_events").insert({provider:"razorpay",provider_event_id:eventId,event_type:String(payload.event??"unknown"),payload_sha256:digest});
      if(insertError) {
        const {data:duplicate}=await admin.from("payment_webhook_events").select("processing_status").eq("provider","razorpay").eq("provider_event_id",eventId).maybeSingle();
        if(duplicate?.processing_status==="processed"||duplicate?.processing_status==="ignored") return reply(200,{received:true,duplicate:true});
        if(!duplicate) throw insertError;
      }
    }
    const event=String(payload.event??"");
    const entity=payload.payload?.payment?.entity;
    if(!entity?.order_id) {
      await admin.from("payment_webhook_events").update({processing_status:"ignored",processed_at:new Date().toISOString()}).eq("provider","razorpay").eq("provider_event_id",eventId);
      return reply(200,{received:true,ignored:true});
    }
    const {data:payment,error}=await admin.from("payments").select("id,booking_id,amount,status").eq("provider_order_id",entity.order_id).eq("method","razorpay").maybeSingle();
    if(error||!payment) throw new Error("No matching payment order");
    if(entity.currency!=="INR"||entity.amount!==Math.round(Number(payment.amount)*100)) throw new Error("Webhook amount or currency mismatch");
    if(event==="payment.captured"||event==="order.paid") {
      if(entity.status!=="captured" && event!=="order.paid") throw new Error("Payment is not captured");
      const {error:updateError}=await admin.from("payments").update({status:"captured",provider_payment_id:entity.id,signature_verified:true,paid_at:new Date().toISOString(),updated_at:new Date().toISOString()}).eq("id",payment.id);
      if(updateError) throw updateError;
      const {error:bookingError}=await admin.from("bookings").update({status:"confirmed",updated_at:new Date().toISOString()}).eq("id",payment.booking_id).eq("status","pending_payment");
      if(bookingError) throw bookingError;
    } else if(event==="payment.failed") {
      await admin.from("payments").update({status:"failed",provider_payment_id:entity.id,updated_at:new Date().toISOString()}).eq("id",payment.id);
    } else {
      await admin.from("payment_webhook_events").update({processing_status:"ignored",processed_at:new Date().toISOString()}).eq("provider","razorpay").eq("provider_event_id",eventId);
      return reply(200,{received:true,ignored:true});
    }
    await admin.from("payment_webhook_events").update({processing_status:"processed",processed_at:new Date().toISOString()}).eq("provider","razorpay").eq("provider_event_id",eventId);
    return reply(200,{received:true,processed:true});
  } catch(e) {
    console.error("razorpay-webhook processing failed",e);
    return reply(500,{error:"Webhook processing failed"});
  }
});
