package com.samarth.rental.vehicle;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/vehicles")
public class VehicleController {
 private final VehicleService service;
 public VehicleController(VehicleService service){this.service=service;}
 @GetMapping public Page<VehicleDtos.VehicleResponse> search(@RequestParam(required=false)String category,@RequestParam(required=false)String transmission,
  @RequestParam(required=false)String fuelType,@RequestParam(required=false)Integer seats,@RequestParam(required=false)BigDecimal maxDailyRate,
  @RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.search(category,transmission,fuelType,seats,maxDailyRate,page,size);}
 @GetMapping("/admin") @PreAuthorize("hasRole('ADMIN')") public java.util.List<VehicleDtos.VehicleResponse> allForAdmin(){return service.allForAdmin();}
 @GetMapping("/{id}")public VehicleDtos.VehicleResponse get(@PathVariable Long id){return service.get(id);}
 @PostMapping @PreAuthorize("hasRole('ADMIN')") @ResponseStatus(HttpStatus.CREATED)
 public VehicleDtos.VehicleResponse create(@Valid @RequestBody VehicleDtos.VehicleRequest r){return service.create(r);}
 @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
 public VehicleDtos.VehicleResponse update(@PathVariable Long id,@Valid @RequestBody VehicleDtos.VehicleRequest r){return service.update(id,r);}
 @PatchMapping("/{id}/status") @PreAuthorize("hasRole('ADMIN')")
 public Map<String,String> status(@PathVariable Long id,@RequestParam VehicleStatus status){service.updateStatus(id,status);return Map.of("message","Vehicle status updated","status",status.name());}
}
