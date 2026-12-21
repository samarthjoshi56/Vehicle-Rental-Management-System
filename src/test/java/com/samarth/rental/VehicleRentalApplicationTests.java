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
}
