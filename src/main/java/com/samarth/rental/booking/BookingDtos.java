package com.samarth.rental.booking;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class BookingDtos {
 private BookingDtos(){}
 public record CreateBookingRequest(@NotNull Long vehicleId,@NotNull @FutureOrPresent LocalDate startDate,@NotNull @Future LocalDate endDate){}
 public record BookingResponse(Long id,String bookingReference,Long vehicleId,String vehicleName,LocalDate startDate,LocalDate endDate,long rentalDays,BigDecimal totalAmount,BookingStatus status,Instant createdAt){
  static BookingResponse from(Booking b){return new BookingResponse(b.getId(),b.getBookingReference(),b.getVehicle().getId(),b.getVehicle().getMake()+" "+b.getVehicle().getModel(),b.getStartDate(),b.getEndDate(),java.time.temporal.ChronoUnit.DAYS.between(b.getStartDate(),b.getEndDate()),b.getTotalAmount(),b.getStatus(),b.getCreatedAt());}
 }
}
