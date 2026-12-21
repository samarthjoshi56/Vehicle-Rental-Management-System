package com.samarth.rental.payment;

import com.samarth.rental.booking.Booking;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name="payments")
@Getter @Setter @NoArgsConstructor
public class Payment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @OneToOne(fetch=FetchType.LAZY) @JoinColumn(name="booking_id",nullable=false,unique=true) private Booking booking;
 @Column(name="provider_order_id",nullable=false,unique=true,length=100) private String providerOrderId;
 @Column(name="provider_payment_id",unique=true,length=100) private String providerPaymentId;
 @Column(name="payment_signature",length=255) private String paymentSignature;
 @Column(nullable=false,precision=12,scale=2) private BigDecimal amount;
 @Column(nullable=false,length=3) private String currency="INR";
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private PaymentStatus status=PaymentStatus.PENDING;
 @Column(name="created_at",insertable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",insertable=false,updatable=false) private Instant updatedAt;
}
