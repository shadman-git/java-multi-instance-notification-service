package com.example.notification.config;

import com.example.notification.websocket.JwtHandshakeInterceptor;
import com.example.notification.websocket.NotificationHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    
    private final NotificationHandler notificationHandler;
    private final JwtHandshakeInterceptor jwtHandshakeInterceptor;
    
    public WebSocketConfig(NotificationHandler notificationHandler, 
                          JwtHandshakeInterceptor jwtHandshakeInterceptor) {
        this.notificationHandler = notificationHandler;
        this.jwtHandshakeInterceptor = jwtHandshakeInterceptor;
    }
    
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(notificationHandler, "/ws")
                .addInterceptors(jwtHandshakeInterceptor)
                .setAllowedOrigins("*");
    }
}