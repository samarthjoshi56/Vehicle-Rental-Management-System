package com.samarth.rental.vehicle;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class VehicleDtos {
 private VehicleDtos(){}
 public record VehicleRequest(@NotBlank @Size(max=80) String make,@NotBlank @Size(max=80) String model,
  @Min(1950) @Max(2100) int manufacturingYear,@NotBlank @Size(max=30) String registrationNumber,
  @NotBlank @Size(max=40) String category,@NotBlank String transmission,@NotBlank String fuelType,
  @Min(1) @Max(20) int seats,@NotNull @DecimalMin("0.01") BigDecimal dailyRate,String imageUrl){}
 public record VehicleResponse(Long id,String make,String model,int manufacturingYear,String registrationNumber,
  String category,String transmission,String fuelType,int seats,BigDecimal dailyRate,VehicleStatus status,String imageUrl,Instant createdAt){
  static VehicleResponse from(Vehicle v){return new VehicleResponse(v.getId(),v.getMake(),v.getModel(),v.getManufacturingYear(),v.getRegistrationNumber(),v.getCategory(),v.getTransmission(),v.getFuelType(),v.getSeats(),v.getDailyRate(),v.getStatus(),v.getImageUrl(),v.getCreatedAt());}
 }
}
