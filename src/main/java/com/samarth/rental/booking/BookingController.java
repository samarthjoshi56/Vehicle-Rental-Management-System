package com.samarth.rental.booking;

import com.samarth.rental.user.User;
import com.samarth.rental.user.Role;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {
 private final BookingService service;
 public BookingController(BookingService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED)
 public BookingDtos.BookingResponse create(@AuthenticationPrincipal User user,@Valid @RequestBody BookingDtos.CreateBookingRequest r){return service.create(user.getEmail(),r);}
 @GetMapping("/me")public List<BookingDtos.BookingResponse> mine(@AuthenticationPrincipal User user){return service.mine(user.getEmail());}
 @GetMapping @PreAuthorize("hasRole('ADMIN')")public List<BookingDtos.BookingResponse> all(){return service.all();}
 @PatchMapping("/{id}/complete") @PreAuthorize("hasRole('ADMIN')") public BookingDtos.BookingResponse complete(@PathVariable Long id){return service.complete(id);}
 @PatchMapping("/{id}/cancel")public BookingDtos.BookingResponse cancel(@AuthenticationPrincipal User user,@PathVariable Long id){return service.cancel(user.getEmail(),id,user.getRole()==Role.ADMIN);}
}
