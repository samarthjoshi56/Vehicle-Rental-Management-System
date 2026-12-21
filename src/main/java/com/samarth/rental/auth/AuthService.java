package com.samarth.rental.auth;

import com.samarth.rental.common.ApiException;
import com.samarth.rental.security.JwtService;
import com.samarth.rental.user.*;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
 private final UserRepository users; private final PasswordEncoder encoder; private final AuthenticationManager manager; private final JwtService jwt;
 public AuthService(UserRepository users,PasswordEncoder encoder,AuthenticationManager manager,JwtService jwt){this.users=users;this.encoder=encoder;this.manager=manager;this.jwt=jwt;}
 @Transactional public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest r){
  String email=r.email().trim().toLowerCase();
  if(users.existsByEmail(email))throw ApiException.conflict("Email is already registered");
  User u=new User();u.setFullName(r.fullName().trim());u.setEmail(email);u.setPasswordHash(encoder.encode(r.password()));u.setRole(Role.CUSTOMER);
  return response(users.save(u));
 }
 public AuthDtos.AuthResponse login(AuthDtos.LoginRequest r){
  String email=r.email().trim().toLowerCase();
  manager.authenticate(new UsernamePasswordAuthenticationToken(email,r.password()));
  return response(users.findByEmail(email).orElseThrow());
 }
 private AuthDtos.AuthResponse response(User u){return new AuthDtos.AuthResponse(jwt.generateToken(u),"Bearer",u.getId(),u.getFullName(),u.getEmail(),u.getRole().name());}
}
