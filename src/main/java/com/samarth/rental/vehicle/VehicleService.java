package com.samarth.rental.vehicle;

import com.samarth.rental.common.ApiException;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Locale;

@Service
public class VehicleService {
 private final VehicleRepository vehicles;
 public VehicleService(VehicleRepository vehicles){this.vehicles=vehicles;}
 public Page<VehicleDtos.VehicleResponse> search(String category,String transmission,String fuelType,Integer seats,BigDecimal maxDailyRate,int page,int size){
  if(page<0||size<1||size>100)throw ApiException.badRequest("Invalid page or page size");
  Specification<Vehicle> spec=(r,q,c)->c.equal(r.get("status"),VehicleStatus.ACTIVE);
  if(category!=null&&!category.isBlank())spec=spec.and((r,q,c)->c.equal(c.lower(r.get("category")),category.toLowerCase(Locale.ROOT)));
  if(transmission!=null&&!transmission.isBlank())spec=spec.and((r,q,c)->c.equal(c.lower(r.get("transmission")),transmission.toLowerCase(Locale.ROOT)));
  if(fuelType!=null&&!fuelType.isBlank())spec=spec.and((r,q,c)->c.equal(c.lower(r.get("fuelType")),fuelType.toLowerCase(Locale.ROOT)));
  if(seats!=null)spec=spec.and((r,q,c)->c.greaterThanOrEqualTo(r.get("seats"),seats));
  if(maxDailyRate!=null)spec=spec.and((r,q,c)->c.lessThanOrEqualTo(r.get("dailyRate"),maxDailyRate));
  return vehicles.findAll(spec,PageRequest.of(page,size,Sort.by("dailyRate").ascending())).map(VehicleDtos.VehicleResponse::from);
 }
 public java.util.List<VehicleDtos.VehicleResponse> allForAdmin(){return vehicles.findAll(Sort.by("createdAt").descending()).stream().map(VehicleDtos.VehicleResponse::from).toList();}
 public VehicleDtos.VehicleResponse get(Long id){return VehicleDtos.VehicleResponse.from(vehicles.findById(id).filter(v->v.getStatus()==VehicleStatus.ACTIVE).orElseThrow(()->ApiException.notFound("Vehicle not found")));}
 @Transactional public VehicleDtos.VehicleResponse create(VehicleDtos.VehicleRequest r){
  String reg=r.registrationNumber().trim().toUpperCase();
  if(vehicles.existsByRegistrationNumber(reg))throw ApiException.conflict("Registration number already exists");
  Vehicle v=new Vehicle();apply(v,r);v.setStatus(VehicleStatus.ACTIVE);return VehicleDtos.VehicleResponse.from(vehicles.save(v));
 }
 @Transactional public VehicleDtos.VehicleResponse update(Long id,VehicleDtos.VehicleRequest r){
  Vehicle v=vehicles.findById(id).orElseThrow(()->ApiException.notFound("Vehicle not found"));
  String reg=r.registrationNumber().trim().toUpperCase();
  if(!v.getRegistrationNumber().equals(reg)&&vehicles.existsByRegistrationNumber(reg))throw ApiException.conflict("Registration number already exists");
  apply(v,r);return VehicleDtos.VehicleResponse.from(v);
 }
 @Transactional public void updateStatus(Long id,VehicleStatus status){Vehicle v=vehicles.findById(id).orElseThrow(()->ApiException.notFound("Vehicle not found"));v.setStatus(status);}
 private void apply(Vehicle v,VehicleDtos.VehicleRequest r){
  v.setMake(r.make().trim());v.setModel(r.model().trim());v.setManufacturingYear(r.manufacturingYear());v.setRegistrationNumber(r.registrationNumber().trim().toUpperCase());
  v.setCategory(r.category().trim());v.setTransmission(r.transmission().trim().toUpperCase());v.setFuelType(r.fuelType().trim().toUpperCase());
  v.setSeats(r.seats());v.setDailyRate(r.dailyRate());v.setImageUrl(r.imageUrl());
 }
}
