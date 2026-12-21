package com.samarth.rental;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.util.UUID;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class VehicleRentalApplicationTests {
 @Container static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4");
 @DynamicPropertySource static void databaseProperties(DynamicPropertyRegistry registry) {
  registry.add("spring.datasource.url",MYSQL::getJdbcUrl);
  registry.add("spring.datasource.username",MYSQL::getUsername);
  registry.add("spring.datasource.password",MYSQL::getPassword);
 }
 @Autowired MockMvc mvc;
 @Autowired ObjectMapper objectMapper;

 @Test void databaseMigrationsLoadDemoVehicles() throws Exception {
  mvc.perform(get("/api/v1/vehicles")).andExpect(status().isOk())
   .andExpect(jsonPath("$.content[0].make").exists()).andExpect(jsonPath("$.content[3].make").exists());
 }
 @Test void customerCanRegisterAndUseJwtProtectedEndpoint() throws Exception {
  String email="ci-"+UUID.randomUUID()+"@example.com";
  MvcResult registration=mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
   .content("{\"fullName\":\"CI Customer\",\"email\":\""+email+"\",\"password\":\"SafePassword123!\"}"))
   .andExpect(status().isCreated()).andReturn();
  String token=objectMapper.readTree(registration.getResponse().getContentAsString()).get("token").asText();
  assertFalse(token.isBlank());
  mvc.perform(get("/api/v1/users/me").header("Authorization","Bearer "+token))
   .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
 }
 @Test void customerCanCreateViewAndCancelBookingWithoutDoubleBooking() throws Exception {
  String email="booking-"+UUID.randomUUID()+"@example.com";
  MvcResult registration=mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
   .content("{\"fullName\":\"Booking Customer\",\"email\":\""+email+"\",\"password\":\"SafePassword123!\"}"))
   .andExpect(status().isCreated()).andReturn();
  String token=objectMapper.readTree(registration.getResponse().getContentAsString()).get("token").asText();
  long vehicleId=objectMapper.readTree(mvc.perform(get("/api/v1/vehicles")).andReturn().getResponse().getContentAsString())
   .get("content").get(0).get("id").asLong();
  LocalDate start=LocalDate.now().plusDays(10),end=start.plusDays(2);
  String bookingJson="{\"vehicleId\":"+vehicleId+",\"startDate\":\""+start+"\",\"endDate\":\""+end+"\"}";
  MvcResult created=mvc.perform(post("/api/v1/bookings").header("Authorization","Bearer "+token)
   .contentType(MediaType.APPLICATION_JSON).content(bookingJson)).andExpect(status().isCreated()).andReturn();
  long bookingId=objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
  String overlappingJson="{\"vehicleId\":"+vehicleId+",\"startDate\":\""+start.plusDays(1)+"\",\"endDate\":\""+end.plusDays(1)+"\"}";
  mvc.perform(post("/api/v1/bookings").header("Authorization","Bearer "+token)
   .contentType(MediaType.APPLICATION_JSON).content(overlappingJson)).andExpect(status().isConflict());
  mvc.perform(get("/api/v1/bookings/me").header("Authorization","Bearer "+token))
   .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(bookingId));
  mvc.perform(patch("/api/v1/bookings/"+bookingId+"/cancel").header("Authorization","Bearer "+token))
   .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
 }

}
