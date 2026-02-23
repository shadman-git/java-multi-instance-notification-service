package com.example.notification.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Manages WebSocket connections per user (by email).
 * Each instance maintains its own local connection mapping.
 */
@Component
public class ConnectionManager {
    
    private final Map<String, WebSocketSession> emailToSessionMap = new ConcurrentHashMap<>();
    
    /**
     * Add a WebSocket session for a user.
     * @param email the user's email (from JWT subject)
     * @param session the WebSocket session
     */
    public void addUserToWSConnectionMapping(String email, WebSocketSession session) {
        emailToSessionMap.put(email, session);
    }
    
    /**
     * Remove a WebSocket session for a user.
     * @param email the user's email
     */
    public void removeUserToWSConnectionMapping(String email) {
        emailToSessionMap.remove(email);
    }
    
    /**
     * Check if a user is currently connected to this instance.
     * @param email the user's email
     * @return true if the user has an open WebSocket connection on this instance
     */
    public boolean isConnected(String email) {
        WebSocketSession session = emailToSessionMap.get(email);
        return session != null && session.isOpen();
    }
    
    /**
     * Get the WebSocket session for a user.
     * @param email the user's email
     * @return Optional containing the session if found and open
     */
    public Optional<WebSocketSession> getSession(String email) {
        WebSocketSession session = emailToSessionMap.get(email);
        if (session != null && session.isOpen()) {
            return Optional.of(session);
        }
        return Optional.empty();
    }
    
    /**
     * Get the number of active connections on this instance.
     * @return the count of connected users
     */
    public int getConnectionCount() {
        return (int) emailToSessionMap.values().stream()
                .filter(WebSocketSession::isOpen)
                .count();
    }
    
    /**
     * Get all connected user emails on this instance.
     * @return set of email addresses for all users with open connections
     */
    public Set<String> getAllConnectedUsers() {
        return emailToSessionMap.entrySet().stream()
                .filter(e -> e.getValue().isOpen())
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }
}