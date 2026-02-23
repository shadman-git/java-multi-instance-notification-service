package com.example.notification.controller;

import com.example.notification.dto.LoginRequest;
import com.example.notification.dto.LoginResponse;
import com.example.notification.dto.RegisterRequest;
import com.example.notification.service.AuthService;
import io.github.bucket4j.Bucket;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {
    
    private final AuthService authService;
    private final Bucket authBucket;
    
    public AuthController(AuthService authService, @Qualifier("authBucket") Bucket authBucket) {
        this.authService = authService;
        this.authBucket = authBucket;
    }
    
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        if (!authBucket.tryConsume(1)) {
            return ResponseEntity.status(429).build();
        }
        
        LoginResponse response = authService.login(request);
        System.err.println("\n ##### User: "+ response.getEmail()+" successfully logged in #####\n");
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/register")
    public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest request) {
        if (!authBucket.tryConsume(1)) {
            return ResponseEntity.status(429).build();
        }
        
        authService.register(request.getEmail(), request.getPassword());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
