package com.example.notification.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles WebSocket connections for real-time notifications.
 * Manages per-user connections without topic subscriptions.
 */
@Component
public class NotificationHandler extends TextWebSocketHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(NotificationHandler.class);
    
    // 5 minutes in milliseconds (matches JWT expiry)
    private static final long WS_SESSION_TIMEOUT_MS = 5 * 60 * 1000L;
    
    // Track connection creation time for timeout management
    private final Map<String, Instant> connectionStartTimeMap = new ConcurrentHashMap<>();
    
    private final ConnectionManager connectionManager;
    
    public NotificationHandler(ConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }
    
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String email = getEmailFromSession(session);
        
        if (email != null) {
            // Track connection start time for timeout management
            connectionStartTimeMap.put(email, Instant.now());
            
            connectionManager.addUserToWSConnectionMapping(email, session);
            logger.info("\nWS session added for : {} (total connections: {}, timeout: {}ms)", 
                    email, connectionManager.getConnectionCount(), WS_SESSION_TIMEOUT_MS);
        } else {
            logger.warn("\nWebSocket connection was established without email");
            session.close(CloseStatus.POLICY_VIOLATION);
            logger.info("\nWebSocket connection closed");
        }
    }
    
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String email = getEmailFromSession(session);
        
        if (email != null) {
            connectionStartTimeMap.remove(email);
            connectionManager.removeUserToWSConnectionMapping(email);
            logger.info("\nWebSocket disconnected: {} (status: {}, remaining connections: {})", 
                    email, status, connectionManager.getConnectionCount());
        }
    }
    
    /**
     * Periodically check for timed-out connections and close them.
     * Runs every 30 seconds.
     */
    @Scheduled(fixedRate = 30000)  // Every 30 seconds
    public void checkAndCloseTimedOutConnections() {
        for (Map.Entry<String, Instant> entry : connectionStartTimeMap.entrySet()) {
            String email = entry.getKey();
            Instant startTime = entry.getValue();
            
            long elapsed = Instant.now().toEpochMilli() - startTime.toEpochMilli();
            
            if (elapsed > WS_SESSION_TIMEOUT_MS) {
                // Connection has exceeded timeout - close it
                connectionManager.getSession(email).ifPresent(session -> {
                    try {
                        if (session.isOpen()) {
                            session.close(CloseStatus.SESSION_NOT_RELIABLE);
                        }
                    } catch (IOException e) {
                        logger.error("\nError closing timed-out session for {}: {}", 
                                email, e.getMessage());
                    }
                });
                connectionStartTimeMap.remove(email);
            }
        }
    }
    
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // Currently no client-to-server messages expected
        // Future: could handle acknowledgment, ping/pong, etc.
        logger.debug("\nReceived message from {}: {}", getEmailFromSession(session), message.getPayload());
    }
    
    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        String email = getEmailFromSession(session);
        logger.error("\nWebSocket transport error for {}: {}", email, exception.getMessage());
        
        if (session.isOpen()) {
            session.close(CloseStatus.SERVER_ERROR);
        }
    }
    
    /**
     * Send a notification to a specific user.
     * @param email the user's email
     * @param message the notification message
     * @return true if the message was sent successfully
     */
    public boolean sendToUser(String email, String message) {
        return connectionManager.getSession(email)
                .map(session -> {
                    try {
                        session.sendMessage(new TextMessage(message));
                        return true;
                    } catch (IOException e) {
                        logger.error("\nFailed to send message to {}: {}", email, e.getMessage());
                        return false;
                    }
                })
                .orElse(false);
    }
    
    /**
     * Check if a user is connected to this instance.
     * @param email the user's email
     * @return true if the user has an active WebSocket connection
     */
    public boolean isUserOnline(String email) {
        return connectionManager.isConnected(email);
    }
    
    /**
     * Extract email from session attributes.
     * @param session the WebSocket session
     * @return the email or null if not found
     */
    private String getEmailFromSession(WebSocketSession session) {
        Object email = session.getAttributes().get("email");
        return email != null ? email.toString() : null;
    }
}