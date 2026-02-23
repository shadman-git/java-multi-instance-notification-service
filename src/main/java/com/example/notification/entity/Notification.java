package com.example.notification.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, length = 1000)
    private String message;
    
    @Column(name = "targettype", nullable = false)
    private String targetType; // UNICAST, MULTICAST, BROADCAST
    
    @Column(name = "targetusers", columnDefinition = "TEXT")
    private String targetUsers; // JSON array of user IDs e.g. "targetUsers": "[\"user-001\", \"user-002\", \"user-003\"]",
    
    @Column(name = "senderemail", nullable = false)
    private String senderEmail;
    
    @Column(nullable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}