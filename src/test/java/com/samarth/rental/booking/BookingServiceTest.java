package com.samarth.rental.booking;

import com.samarth.rental.common.ApiException;
import com.samarth.rental.user.*;
import com.samarth.rental.vehicle.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
 @Mock BookingRepository bookings;
 @Mock UserRepository users;
 @Mock com.samarth.rental.payment.PaymentRepository payments;
 @InjectMocks BookingService service;
 User customer;
 Vehicle vehicle;

 @BeforeEach void setUp(){
  customer=new User();customer.setId(11L);customer.setEmail("customer@example.com");customer.setRole(Role.CUSTOMER);
  vehicle=new Vehicle();vehicle.setId(7L);vehicle.setMake("Toyota");vehicle.setModel("Etios");vehicle.setDailyRate(new BigDecimal("1500.00"));vehicle.setStatus(VehicleStatus.ACTIVE);
 }
 @Test void createsBookingAndCalculatesTotalFromNumberOfDays(){
  LocalDate start=LocalDate.now().plusDays(3),end=start.plusDays(4);
  when(bookings.lockVehicle(7L)).thenReturn(Optional.of(vehicle));
  when(bookings.hasOverlappingBooking(7L,start,end)).thenReturn(false);
  when(users.findByEmail("customer@example.com")).thenReturn(Optional.of(customer));
  when(bookings.save(any(Booking.class))).thenAnswer(inv->inv.getArgument(0));
  var result=service.create("customer@example.com",new BookingDtos.CreateBookingRequest(7L,start,end));
  assertEquals(4,result.rentalDays());
  assertEquals(new BigDecimal("6000.00"),result.totalAmount());
  assertEquals(BookingStatus.CONFIRMED,result.status());
  verify(bookings).save(any(Booking.class));
 }
 @Test void rejectsOverlappingBooking(){
  LocalDate start=LocalDate.now().plusDays(2),end=start.plusDays(2);
  when(bookings.lockVehicle(7L)).thenReturn(Optional.of(vehicle));
  when(bookings.hasOverlappingBooking(7L,start,end)).thenReturn(true);
  assertThrows(ApiException.class,()->service.create("customer@example.com",new BookingDtos.CreateBookingRequest(7L,start,end)));
  verify(bookings,never()).save(any());
 }
 @Test void rejectsInactiveVehicle(){
  vehicle.setStatus(VehicleStatus.MAINTENANCE);
  when(bookings.lockVehicle(7L)).thenReturn(Optional.of(vehicle));
  LocalDate start=LocalDate.now().plusDays(1);
  assertThrows(ApiException.class,()->service.create("customer@example.com",new BookingDtos.CreateBookingRequest(7L,start,start.plusDays(1))));
  verify(bookings,never()).save(any());
 }
}
