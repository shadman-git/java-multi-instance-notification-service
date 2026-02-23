package com.example.notification.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class RateLimitConfig {
    
    @Value("${rate-limit.auth.requests-per-minute:10}")
    private int authRequestsPerMinute;
    
    @Value("${rate-limit.notification.requests-per-minute:100}")
    private int notificationRequestsPerMinute;
    
    @Value("${rate-limit.read.requests-per-minute:300}")
    private int readRequestsPerMinute;
    
    @Bean
    @Qualifier("authBucket")
    public Bucket authBucket() {
        return Bucket.builder()
                .addLimit(Bandwidth.simple(authRequestsPerMinute, Duration.ofMinutes(1)))
                .build();
    }
    
    @Bean
    @Qualifier("notificationBucket")
    public Bucket notificationBucket() {
        return Bucket.builder()
                .addLimit(Bandwidth.simple(notificationRequestsPerMinute, Duration.ofMinutes(1)))
                .build();
    }
    
    @Bean
    @Qualifier("readBucket")
    public Bucket readBucket() {
        return Bucket.builder()
                .addLimit(Bandwidth.simple(readRequestsPerMinute, Duration.ofMinutes(1)))
                .build();
    }
}