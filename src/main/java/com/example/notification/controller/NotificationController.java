package com.example.notification.controller;

import com.example.notification.dto.NotificationRequest;
import com.example.notification.dto.NotificationResponse;
import com.example.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
public class NotificationController {
    
    private final NotificationService notificationService;
    
    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }
    
    @PostMapping
    public ResponseEntity<NotificationResponse> sendNotification(
            @Valid @RequestBody NotificationRequest request) {
        
        // Extract senderEmail from JWT (authenticated user's email)
        String senderEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        
        NotificationResponse response = notificationService.sendNotification(request, senderEmail);
        
        System.err.println("\n ##### Ntf : "+ response.getId()+" successfully created in DB #####\n");
        return ResponseEntity.ok(response);
    }
}