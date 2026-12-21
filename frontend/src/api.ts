const API_URL = import.meta.env.VITE_API_URL || "http://localhost:8080/api/v1";
const TOKEN_KEY = "roadready_token";
export type Session = { token: string; tokenType: string; userId: number; fullName: string; email: string; role: "CUSTOMER" | "ADMIN" };
export type Vehicle = { id: number; make: string; model: string; manufacturingYear: number; registrationNumber: string; category: string; transmission: string; fuelType: string; seats: number; dailyRate: number; status: string; imageUrl?: string };
export type Booking = { id: number; bookingReference: string; vehicleId: number; vehicleName: string; startDate: string; endDate: string; rentalDays: number; totalAmount: number; status: string };
export type Checkout = { keyId:string; orderId:string; amountPaise:number; currency:string; bookingReference:string; alreadyPaid:boolean };
export function getToken(){ return localStorage.getItem(TOKEN_KEY); }
export function saveToken(token: string | null){ if(token) localStorage.setItem(TOKEN_KEY,token); else localStorage.removeItem(TOKEN_KEY); }
async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers);
  headers.set("Content-Type","application/json");
  const token=getToken(); if(token) headers.set("Authorization","Bearer "+token);
  const response=await fetch(API_URL+path,{...options,headers});
  if(!response.ok){
    let message="Request failed ("+response.status+")";
    try { const body=await response.json(); message=body.error || Object.values(body.errors || {}).join(", ") || message; } catch { /* no JSON response */ }
    throw new Error(message);
  }
  if(response.status===204) return undefined as T;
  return response.json() as Promise<T>;
}
export const api = {
  register:(body:{fullName:string;email:string;password:string})=>request<Session>("/auth/register",{method:"POST",body:JSON.stringify(body)}),
  login:(body:{email:string;password:string})=>request<Session>("/auth/login",{method:"POST",body:JSON.stringify(body)}),
  vehicles:()=>request<{content:Vehicle[]}>("/vehicles?size=100"),
  adminVehicles:()=>request<Vehicle[]>("/vehicles/admin"),
  createVehicle:(body:Record<string,unknown>)=>request<Vehicle>("/vehicles",{method:"POST",body:JSON.stringify(body)}),
  setVehicleStatus:(id:number,status:string)=>request("/vehicles/"+id+"/status?status="+status,{method:"PATCH"}),
  bookings:()=>request<Booking[]>("/bookings/me"),
  adminBookings:()=>request<Booking[]>("/bookings"),
  completeBooking:(id:number)=>request<Booking>("/bookings/"+id+"/complete",{method:"PATCH"}),
  checkout:(bookingId:number)=>request<Checkout>("/payments/bookings/"+bookingId+"/checkout",{method:"POST"}),
  verifyPayment:(body:{bookingId:number;razorpayOrderId:string;razorpayPaymentId:string;razorpaySignature:string})=>request("/payments/verify",{method:"POST",body:JSON.stringify(body)}),
  paymentStatus:(bookingId:number)=>request<{status:string}>("/payments/bookings/"+bookingId),
  invoice:async(bookingId:number)=>{const headers=new Headers();const token=getToken();if(token)headers.set("Authorization","Bearer "+token);const response=await fetch(API_URL+"/payments/bookings/"+bookingId+"/invoice",{headers});if(!response.ok)throw new Error("Invoice is not available yet.");return response.blob();},
  createBooking:(body:{vehicleId:number;startDate:string;endDate:string})=>request<Booking>("/bookings",{method:"POST",body:JSON.stringify(body)}),
  cancelBooking:(id:number)=>request<Booking>("/bookings/"+id+"/cancel",{method:"PATCH"})
};
