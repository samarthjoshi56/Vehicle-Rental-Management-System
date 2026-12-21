package com.samarth.rental.vehicle;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "vehicles")
@Getter @Setter @NoArgsConstructor
public class Vehicle {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 80) private String make;
    @Column(nullable = false, length = 80) private String model;
    @Column(name = "manufacturing_year", nullable = false) private int manufacturingYear;
    @Column(name = "registration_number", nullable = false, unique = true, length = 30) private String registrationNumber;
    @Column(nullable = false, length = 40) private String category;
    @Column(nullable = false, length = 20) private String transmission;
    @Column(name = "fuel_type", nullable = false, length = 20) private String fuelType;
    @Column(nullable = false) private int seats;
    @Column(name = "daily_rate", nullable = false, precision = 12, scale = 2) private BigDecimal dailyRate;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private VehicleStatus status = VehicleStatus.ACTIVE;
    @Column(name = "image_url", length = 500) private String imageUrl;
    @Column(name = "created_at", insertable = false, updatable = false) private Instant createdAt;
}
