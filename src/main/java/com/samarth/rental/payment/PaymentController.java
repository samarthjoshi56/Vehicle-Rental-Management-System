package com.samarth.rental.payment;

import com.samarth.rental.user.User;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
 private final PaymentService service;
 private final InvoiceService invoices;
 public PaymentController(PaymentService service,InvoiceService invoices){this.service=service;this.invoices=invoices;}
 @PostMapping("/bookings/{bookingId}/checkout")
 public PaymentDtos.CheckoutResponse checkout(@AuthenticationPrincipal User user,@PathVariable Long bookingId){return service.createCheckout(user.getEmail(),bookingId);}
 @PostMapping("/verify")
 public PaymentDtos.PaymentResponse verify(@AuthenticationPrincipal User user,@Valid @RequestBody PaymentDtos.VerifyRequest request){return service.verify(user.getEmail(),request);}
 @GetMapping("/bookings/{bookingId}")
 public PaymentDtos.PaymentResponse status(@AuthenticationPrincipal User user,@PathVariable Long bookingId){return service.status(user.getEmail(),bookingId);}
 @GetMapping("/bookings/{bookingId}/invoice") @Transactional(readOnly=true)
 public ResponseEntity<byte[]> invoice(@AuthenticationPrincipal User user,@PathVariable Long bookingId){
  Payment payment=service.getPaidPayment(user.getEmail(),bookingId);
  byte[] pdf=invoices.create(payment.getBooking(),payment);
  return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
   .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=roadready-invoice-"+bookingId+".pdf").body(pdf);
 }
}
