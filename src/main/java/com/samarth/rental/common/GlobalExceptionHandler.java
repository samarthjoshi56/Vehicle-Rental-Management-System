package com.samarth.rental.common;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ApiException.class)
    ResponseEntity<?> handleApi(ApiException ex) {
        return ResponseEntity.status(ex.getStatus()).body(Map.of("timestamp", Instant.now(), "status", ex.getStatus().value(), "error", ex.getMessage()));
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> handleValidation(MethodArgumentNotValidException ex) {
        var errors = ex.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.toMap(e -> e.getField(), e -> e.getDefaultMessage(), (a,b) -> a));
        return ResponseEntity.badRequest().body(Map.of("timestamp", Instant.now(), "status", 400, "errors", errors));
    }
    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<?> handleCredentials() {
        return ResponseEntity.status(401).body(Map.of("timestamp", Instant.now(), "status", 401, "error", "Invalid email or password"));
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> handleConflict() {
        return ResponseEntity.status(409).body(Map.of("timestamp", Instant.now(), "status", 409, "error", "A record with the supplied unique value already exists"));
    }
}
