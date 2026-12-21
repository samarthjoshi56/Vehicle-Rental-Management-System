package com.samarth.rental.booking;

import com.samarth.rental.vehicle.Vehicle;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicle v where v.id = :id")
    Optional<Vehicle> lockVehicle(@Param("id") Long id);

    @Query("""
      select count(b) > 0 from Booking b
      where b.vehicle.id = :vehicleId
      and b.status <> com.samarth.rental.booking.BookingStatus.CANCELLED
      and b.startDate < :endDate and b.endDate > :startDate
      """)
    boolean hasOverlappingBooking(@Param("vehicleId") Long vehicleId,
                                  @Param("startDate") LocalDate startDate,
                                  @Param("endDate") LocalDate endDate);

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Booking> findAllByOrderByCreatedAtDesc();
}
