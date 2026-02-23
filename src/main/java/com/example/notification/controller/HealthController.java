package com.example.notification.controller;
import javax.sql.DataSource;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;


@RestController
public class HealthController {
    @Autowired private DataSource dataSource;
    @Autowired private StringRedisTemplate redisTemplate;
    @Autowired private RabbitTemplate rabbitTemplate;
    
    @GetMapping("/health")
    public String health() {
        try {
            // Test PostgreSQL
            dataSource.getConnection();
            
            // Test Redis
            redisTemplate.opsForValue().set("health-check", "ok");
            redisTemplate.delete("health-check");
            
            // Test RabbitMQ
            rabbitTemplate.convertAndSend("", "health-check-queue", "test");
            
            return "All connected! ✅";
        } catch (Exception e) {
            return "\n ######## Error: " + e.getMessage();
        }
    }
}
