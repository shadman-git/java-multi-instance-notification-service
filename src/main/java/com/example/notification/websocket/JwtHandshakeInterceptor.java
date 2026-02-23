package com.example.notification.websocket;

import com.example.notification.security.JwtFilter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * Intercepts WebSocket handshake to validate JWT token.
 * Extracts email from JWT subject and adds it to session attributes.
 */
@Component
public class JwtHandshakeInterceptor implements HandshakeInterceptor {
    
    private final JwtFilter jwtFilter;
    
    public JwtHandshakeInterceptor(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }
    
    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) throws Exception {
        
        // Extract JWT from query parameter
        String token = extractTokenFromRequest(request);
        
        if (token == null) {
            return false; // Reject connection - no token
        }
        
        // Validate JWT and extract email (subject)
        String email = jwtFilter.extractEmailFromToken(token);
        
        if (email == null) {
            return false; // Reject connection - invalid token
        }
        
        // Store email in session attributes for later use
        attributes.put("email", email);
        
        return true; // Proceed with handshake
    }
    
    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception) {
        // No action needed after handshake
    }
    
    /**
     * Extract JWT token from query parameter.
     * @param request the HTTP request
     * @return the JWT token or null if not found
     */
    private String extractTokenFromRequest(ServerHttpRequest request) {
        if (request instanceof ServletServerHttpRequest servletRequest) {
            String query = servletRequest.getServletRequest().getQueryString();
            if (query != null) {
                for (String param : query.split("&")) {
                    String[] keyValue = param.split("=");
                    if (keyValue.length == 2 && "token".equals(keyValue[0])) {
                        return keyValue[1];
                    }
                }
            }
        }
        return null;
    }
}