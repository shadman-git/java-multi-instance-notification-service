package com.example.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {
    
    @NotBlank(message = "Message is required")
    private String message;
    
    @NotNull(message = "Targets are required")
    private Targets targets;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Targets {
        
        @NotNull(message = "Target type is required")
        private String type; // UNICAST, MULTICAST, BROADCAST
        
        private List<String> users;
    }
}