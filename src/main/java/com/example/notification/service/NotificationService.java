package com.example.notification.service;

import com.example.notification.config.RabbitMQConfig;
import com.example.notification.dto.NotificationMessage;
import com.example.notification.dto.NotificationRequest;
import com.example.notification.dto.NotificationResponse;
import com.example.notification.entity.Notification;
import com.example.notification.repository.NotificationRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {
    
    private final NotificationRepository notificationRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;
    
    public NotificationService(
            NotificationRepository notificationRepository,
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper,
            RabbitTemplate rabbitTemplate) {
        this.notificationRepository = notificationRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.rabbitTemplate = rabbitTemplate;
    }
    
    /**
     * JPA version of sendNotification using Spring Data JPA repository
     */
    // public NotificationResponse sendNotification(NotificationRequest request, String senderEmail) {
    //     String targetUsers = serializeUsers(request.getTargets().getUsers());
        
    //     Notification notification = Notification.builder()
    //             .message(request.getMessage())
    //             .targetType(request.getTargets().getType())
    //             .targetUsers(targetUsers)
    //             .senderEmail(senderEmail)
    //             .createdAt(LocalDateTime.now())
    //             .build();
        
    //     notification = notificationRepository.save(notification);
        
    //     return NotificationResponse.builder()
    //             .id(notification.getId())
    //             .message(notification.getMessage())
    //             .senderEmail(notification.getSenderEmail())
    //             .createdAt(notification.getCreatedAt())
    //             .build();
    // }
    
    /**
     * Raw SQL version of sendNotification using JDBC template
     */
    public NotificationResponse sendNotification(NotificationRequest request, String senderEmail) {
        String targetUsers = serializeUsers(request.getTargets().getUsers());
        String message = request.getMessage();
        String targetType = request.getTargets().getType();
        LocalDateTime createdAt = LocalDateTime.now();
        
        // Insert notification using raw SQL
        String sql = "INSERT INTO notifications (message, targettype, targetusers, senderemail, createdat) " +
                     "VALUES (?, ?, ?, ?, ?) RETURNING id";
        
        Long id = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                message,
                targetType,
                targetUsers,
                senderEmail,
                createdAt
        );
        
        // Publish to RabbitMQ for multi-instance distribution
        publishToRabbitMQ(id, senderEmail, message, targetType, request.getTargets().getUsers());
        
        return NotificationResponse.builder()
                .id(id)
                .message(message)
                .senderEmail(senderEmail)
                .createdAt(createdAt)
                .build();
    }
    
    private void publishToRabbitMQ(Long notificationId, String senderEmail, String message, 
                                   String targetType, List<String> targetUsers) {
        NotificationMessage notificationMessage = NotificationMessage.builder()
                .notificationId(notificationId)
                .senderEmail(senderEmail)
                .message(message)
                .targets(NotificationMessage.TargetInfo.builder()
                        .type(targetType)
                        .users(targetUsers)
                        .build())
                .timestamp(Instant.now())
                .build();
        
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.NOTIFICATION_EXCHANGE,
                "notification.new",
                notificationMessage
        );
    }
    
    private String serializeUsers(List<String> users) {
        if (users == null || users.isEmpty()) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(users);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }
}