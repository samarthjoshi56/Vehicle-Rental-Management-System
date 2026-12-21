package com.samarth.rental.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public final class PaymentDtos {
 private PaymentDtos(){}
 public record CheckoutResponse(String keyId,String orderId,long amountPaise,String currency,String bookingReference,boolean alreadyPaid){}
 public record VerifyRequest(@NotNull Long bookingId,@NotBlank String razorpayOrderId,@NotBlank String razorpayPaymentId,@NotBlank String razorpaySignature){}
 public record PaymentResponse(Long id,Long bookingId,String bookingReference,BigDecimal amount,String currency,PaymentStatus status,String providerPaymentId){
  static PaymentResponse from(Payment p){return new PaymentResponse(p.getId(),p.getBooking().getId(),p.getBooking().getBookingReference(),p.getAmount(),p.getCurrency(),p.getStatus(),p.getProviderPaymentId());}
 }
}
