import { createClient } from "npm:@supabase/supabase-js@2";
const cors={
 "Access-Control-Allow-Origin":Deno.env.get("APP_ORIGIN")??"https://vehicle-rental-management-system-samarth-3d1c.vercel.app",
 "Access-Control-Allow-Headers":"authorization, x-client-info, apikey, content-type",
 "Access-Control-Allow-Methods":"POST, OPTIONS",
 "Content-Type":"application/json",
};
function reply(status:number,body:Record<string,unknown>){return new Response(JSON.stringify(body),{status,headers:cors});}
Deno.serve(async(req:Request)=>{
 if(req.method==="OPTIONS")return new Response("ok",{headers:cors});
 if(req.method!=="POST")return reply(405,{error:"Method not allowed"});
 try{
  const authorization=req.headers.get("Authorization")??"";
  if(!authorization.startsWith("Bearer "))return reply(401,{error:"Authentication required"});
  const url=Deno.env.get("SUPABASE_URL")!;
  const anon=Deno.env.get("SUPABASE_ANON_KEY")!;
  const service=Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
  const userClient=createClient(url,anon,{global:{headers:{Authorization:authorization}}});
  const admin=createClient(url,service,{auth:{persistSession:false,autoRefreshToken:false}});
  const {data:{user},error:authError}=await userClient.auth.getUser();
  if(authError||!user)return reply(401,{error:"Invalid session"});
  const body=await req.json();
  const vehicleId=String(body.vehicle_id??"");
  const pickupAt=String(body.pickup_at??"");
  const returnAt=String(body.return_at??"");
  const paymentMethod=String(body.payment_method??"");
  const pickupLocation=String(body.pickup_location??"").trim().slice(0,120);
  const returnLocation=String(body.return_location??"").trim().slice(0,120);
  if(!/^[0-9a-f-]{36}$/i.test(vehicleId))return reply(400,{error:"Invalid vehicle"});
  const pickup=new Date(pickupAt),ret=new Date(returnAt);
  if(!Number.isFinite(pickup.getTime())||!Number.isFinite(ret.getTime())||ret<=pickup||pickup<=new Date())return reply(400,{error:"Invalid pickup or return dates"});
  if(!["cod","razorpay"].includes(paymentMethod))return reply(400,{error:"Unsupported payment method"});
  const {data:booking,error}=await admin.rpc("create_booking",{
   p_user_id:user.id,p_vehicle_id:vehicleId,p_pickup_at:pickup.toISOString(),p_return_at:ret.toISOString(),
   p_pickup_location:pickupLocation||null,p_return_location:returnLocation||null,p_payment_method:paymentMethod
  });
  if(error){
   console.error("create-booking rejected",error.code,error.message);
   const message=error.message??"";
   const status=message.includes("already booked")?409:message.includes("not available")?409:400;
   return reply(status,{error:message.includes("already booked")?"This vehicle is no longer available for those dates":message.includes("not available")?"This vehicle is unavailable":"Could not create booking. Check the dates and try again."});
  }
  return reply(201,booking as Record<string,unknown>);
 }catch(error){
  console.error("create-booking failed",error);
  return reply(500,{error:"Could not create booking. Please retry."});
 }
});
