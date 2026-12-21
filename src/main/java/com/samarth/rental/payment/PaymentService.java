package com.samarth.rental.payment;

import com.samarth.rental.booking.*;
import com.samarth.rental.common.ApiException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class PaymentService {
 private final BookingRepository bookings;
 private final PaymentRepository payments;
 private final RazorpayClient gateway;
 public PaymentService(BookingRepository bookings,PaymentRepository payments,RazorpayClient gateway){this.bookings=bookings;this.payments=payments;this.gateway=gateway;}

 @Transactional
 public PaymentDtos.CheckoutResponse createCheckout(String email,Long bookingId){
  Booking booking=bookings.findById(bookingId).orElseThrow(()->ApiException.notFound("Booking not found"));
  assertOwner(booking,email);
  Payment payment=payments.findByBookingId(bookingId).orElse(null);
  if(payment!=null&&payment.getStatus()==PaymentStatus.PAID)
   return new PaymentDtos.CheckoutResponse(gateway.getKeyId(),payment.getProviderOrderId(),payment.getAmount().movePointRight(2).longValueExact(),payment.getCurrency(),booking.getBookingReference(),true);
  if(booking.getStatus()!=BookingStatus.CONFIRMED)throw ApiException.conflict("Only confirmed bookings can be paid");
  String orderId;
  if(payment!=null&&payment.getStatus()==PaymentStatus.PENDING)orderId=payment.getProviderOrderId();
  else orderId=gateway.createOrder(booking.getTotalAmount(),booking.getBookingReference());
  if(payment==null){payment=new Payment();payment.setBooking(booking);payment.setAmount(booking.getTotalAmount());payment.setCurrency("INR");}
  payment.setProviderOrderId(orderId);payment.setStatus(PaymentStatus.PENDING);payments.save(payment);
  return new PaymentDtos.CheckoutResponse(gateway.getKeyId(),orderId,booking.getTotalAmount().movePointRight(2).longValueExact(),"INR",booking.getBookingReference(),false);
 }

 @Transactional
 public PaymentDtos.PaymentResponse verify(String email,PaymentDtos.VerifyRequest request){
  Booking booking=bookings.findById(request.bookingId()).orElseThrow(()->ApiException.notFound("Booking not found"));
  assertOwner(booking,email);
  Payment payment=payments.findByBookingId(booking.getId()).orElseThrow(()->ApiException.notFound("Payment order not found"));
  if(payment.getStatus()==PaymentStatus.PAID)return PaymentDtos.PaymentResponse.from(payment);
  if(!payment.getProviderOrderId().equals(request.razorpayOrderId()))throw ApiException.badRequest("Payment order does not match this booking");
  if(!verifySignature(request.razorpayOrderId(),request.razorpayPaymentId(),request.razorpaySignature()))
   throw ApiException.badRequest("Payment signature verification failed");
  payment.setProviderPaymentId(request.razorpayPaymentId());
  payment.setPaymentSignature(request.razorpaySignature());
  payment.setStatus(PaymentStatus.PAID);
  return PaymentDtos.PaymentResponse.from(payment);
 }

 @Transactional(readOnly=true)
 public Payment getPaidPayment(String email,Long bookingId){
  Booking booking=bookings.findById(bookingId).orElseThrow(()->ApiException.notFound("Booking not found"));
  assertOwner(booking,email);
  Payment payment=payments.findByBookingId(bookingId).orElseThrow(()->ApiException.notFound("Payment not found"));
  if(payment.getStatus()!=PaymentStatus.PAID)throw ApiException.conflict("Invoice is available only after successful payment");
  return payment;
 }

 @Transactional(readOnly=true)
 public PaymentDtos.PaymentResponse status(String email,Long bookingId){
  Booking booking=bookings.findById(bookingId).orElseThrow(()->ApiException.notFound("Booking not found"));
  assertOwner(booking,email);
  Payment payment=payments.findByBookingId(bookingId).orElseThrow(()->ApiException.notFound("Payment not found"));
  return PaymentDtos.PaymentResponse.from(payment);
 }

 private void assertOwner(Booking booking,String email){
  if(!booking.getUser().getEmail().equals(email))throw new AccessDeniedException("You cannot access another customer's payment");
 }
 private boolean verifySignature(String orderId,String paymentId,String signature){
  try{
   Mac mac=Mac.getInstance("HmacSHA256");
   mac.init(new SecretKeySpec(gateway.getKeySecret().getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
   String expected=HexFormat.of().formatHex(mac.doFinal((orderId+"|"+paymentId).getBytes(StandardCharsets.UTF_8)));
   return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),signature.getBytes(StandardCharsets.UTF_8));
  }catch(Exception ex){throw new IllegalStateException("Unable to verify payment signature",ex);}
 }
}
