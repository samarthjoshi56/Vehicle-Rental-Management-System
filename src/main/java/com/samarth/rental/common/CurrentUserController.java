package com.samarth.rental.common;

import com.samarth.rental.user.User;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/users")
public class CurrentUserController {
 @GetMapping("/me")
 public Map<String,Object> me(@AuthenticationPrincipal User user){
  return Map.of("id",user.getId(),"fullName",user.getFullName(),"email",user.getEmail(),"role",user.getRole().name());
 }
}
