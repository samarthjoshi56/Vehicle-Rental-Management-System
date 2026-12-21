package com.samarth.rental.booking;

import com.samarth.rental.common.ApiException;
import com.samarth.rental.user.*;
import com.samarth.rental.payment.PaymentRepository;
import com.samarth.rental.payment.PaymentStatus;
import com.samarth.rental.vehicle.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {
 private final BookingRepository bookings;private final UserRepository users;private final PaymentRepository payments;
 public BookingService(BookingRepository bookings,UserRepository users,PaymentRepository payments){this.bookings=bookings;this.users=users;this.payments=payments;}
 @Transactional public BookingDtos.BookingResponse create(String email,BookingDtos.CreateBookingRequest r){
  if(!r.endDate().isAfter(r.startDate()))throw ApiException.badRequest("End date must be after start date");
  if(r.startDate().isBefore(LocalDate.now()))throw ApiException.badRequest("Start date cannot be in the past");
  Vehicle v=bookings.lockVehicle(r.vehicleId()).orElseThrow(()->ApiException.notFound("Vehicle not found"));
  if(v.getStatus()!=VehicleStatus.ACTIVE)throw ApiException.conflict("Vehicle is not available for booking");
  if(bookings.hasOverlappingBooking(v.getId(),r.startDate(),r.endDate()))throw ApiException.conflict("Vehicle is already booked for the selected dates");
  User u=users.findByEmail(email).orElseThrow(()->ApiException.notFound("User not found"));
  long days=java.time.temporal.ChronoUnit.DAYS.between(r.startDate(),r.endDate());
  Booking b=new Booking();b.setBookingReference(UUID.randomUUID().toString());b.setUser(u);b.setVehicle(v);
  b.setStartDate(r.startDate());b.setEndDate(r.endDate());b.setTotalAmount(v.getDailyRate().multiply(java.math.BigDecimal.valueOf(days)).setScale(2,RoundingMode.HALF_UP));b.setStatus(BookingStatus.CONFIRMED);
  return BookingDtos.BookingResponse.from(bookings.save(b));
 }
 @Transactional(readOnly=true)public List<BookingDtos.BookingResponse> mine(String email){User u=users.findByEmail(email).orElseThrow(()->ApiException.notFound("User not found"));return bookings.findByUserIdOrderByCreatedAtDesc(u.getId()).stream().map(BookingDtos.BookingResponse::from).toList();}
 @Transactional(readOnly=true)public List<BookingDtos.BookingResponse> all(){return bookings.findAllByOrderByCreatedAtDesc().stream().map(BookingDtos.BookingResponse::from).toList();}
 @Transactional public BookingDtos.BookingResponse complete(Long id){
  Booking b=bookings.findById(id).orElseThrow(()->ApiException.notFound("Booking not found"));
  if(b.getStatus()!=BookingStatus.CONFIRMED)throw ApiException.conflict("Only confirmed bookings can be completed");
  if(!payments.existsByBookingIdAndStatus(id,PaymentStatus.PAID))throw ApiException.conflict("A booking must be paid before it can be completed");
  if(b.getEndDate().isAfter(LocalDate.now()))throw ApiException.conflict("A booking cannot be completed before its return date");
  b.setStatus(BookingStatus.COMPLETED);return BookingDtos.BookingResponse.from(b);
 }
 @Transactional public BookingDtos.BookingResponse cancel(String email,Long id,boolean admin){
  Booking b=bookings.findById(id).orElseThrow(()->ApiException.notFound("Booking not found"));
  if(!admin&&!b.getUser().getEmail().equals(email))throw new org.springframework.security.access.AccessDeniedException("You cannot cancel another customer's booking");
  if(b.getStatus()!=BookingStatus.CONFIRMED)throw ApiException.conflict("Only confirmed bookings can be cancelled");
  if(payments.existsByBookingIdAndStatus(id,PaymentStatus.PAID))throw ApiException.conflict("A paid booking cannot be cancelled until a refund workflow is available");
  if(!b.getStartDate().isAfter(LocalDate.now()))throw ApiException.conflict("A booking that has started cannot be cancelled online");
  b.setStatus(BookingStatus.CANCELLED);return BookingDtos.BookingResponse.from(b);
 }
}
