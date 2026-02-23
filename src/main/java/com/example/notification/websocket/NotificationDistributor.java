package com.example.notification.websocket;

import com.example.notification.dto.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Distributes notifications to target users based on target type.
 * Checks ConnectionManager to determine which users are online on this instance.
 */
@Component
public class NotificationDistributor {
    
    private static final Logger logger = LoggerFactory.getLogger(NotificationDistributor.class);
    
    private final ConnectionManager connectionManager;
    private final NotificationHandler notificationHandler;
    
    public NotificationDistributor(ConnectionManager connectionManager, NotificationHandler notificationHandler) {
        this.connectionManager = connectionManager;
        this.notificationHandler = notificationHandler;
    }
    
    /**
     * Distribute notification to target users based on target type.
     * @param message the notification message
     * @return number of users notified on this instance
     */
    public int distribute(NotificationMessage message) {
        String targetType = message.getTargets().getType();
        List<String> targetUsers = message.getTargets().getUsers();
        
        return switch (targetType) {
            case "UNICAST" -> distributeUnicast(message, targetUsers);
            case "MULTICAST" -> distributeMulticast(message, targetUsers);
            case "BROADCAST" -> distributeBroadcast(message);
            default -> {
                logger.warn("\nUnknown target type: {}", targetType);
                yield 0; // Return 0 as the result
            }
        };
    }
    
    /**
     * Deliver to a single specified user.
     */
    private int distributeUnicast(NotificationMessage message, List<String> targetUsers) {
        if (targetUsers == null || targetUsers.isEmpty()) {
            logger.warn("\nUNICAST notification has no target users");
            return 0;
        }
        
        String targetUser = targetUsers.get(0);
        return deliverToUser(message, targetUser) ? 1 : 0;
    }
    
    /**
     * Deliver to all specified users.
     */
    private int distributeMulticast(NotificationMessage message, List<String> targetUsers) {
        if (targetUsers == null || targetUsers.isEmpty()) {
            logger.warn("\nMULTICAST notification has no target users");
            return 0;
        }
        
        int delivered = 0;
        for (String targetUser : targetUsers) {
            if (deliverToUser(message, targetUser)) {
                delivered++;
            }
        }
        return delivered;
    }
    
    /**
     * Deliver to all connected users on this instance.
     */
    private int distributeBroadcast(NotificationMessage message) {
        Set<String> connectedUsers = connectionManager.getAllConnectedUsers();
        
        if (connectedUsers.isEmpty()) {
            logger.info("BROADCAST notification {} - no connected users on this instance",
                    message.getNotificationId());
            return 0;
        }
        
        logger.info("BROADCAST notification {} - delivering to {} connected users on this instance",
                message.getNotificationId(), connectedUsers.size());
        
        int delivered = 0;
        for (String userEmail : connectedUsers) {
            if (deliverToUser(message, userEmail)) {
                delivered++;
            }
        }
        
        return delivered;
    }
    
    /**
     * Attempt to deliver notification to a specific user.
     * @param message the notification message
     * @param userEmail the target user's email
     * @return true if delivered, false if user is offline
     */
    private boolean deliverToUser(NotificationMessage message, String userEmail) {
        if (!connectionManager.isConnected(userEmail)) {
            logger.debug("\nUser {} is not connected to this instance, skipping delivery", userEmail);
            return false;
        }
        
        String notificationJson = formatNotificationMessage(message);
        boolean sent = notificationHandler.sendToUser(userEmail, notificationJson);
        
        if (sent) {
            logger.info("\nNotification {} delivered to user {}", message.getNotificationId(), userEmail);
        } else {
            logger.warn("\nFailed to deliver notification {} to user {}", message.getNotificationId(), userEmail);
        }
        
        return sent;
    }
    
    /**
     * Format notification message as JSON for WebSocket delivery.
     */
    private String formatNotificationMessage(NotificationMessage message) {
        return String.format(
                "{\"type\":\"NOTIFICATION\",\"notificationId\":%d,\"message\":\"%s\",\"senderEmail\":\"%s\",\"timestamp\":\"%s\"}",
                message.getNotificationId(),
                escapeJson(message.getMessage()),
                message.getSenderEmail(),
                message.getTimestamp()
        );
    }
    
    /**
     * Simple JSON string escaping for message content.
     */
    private String escapeJson(String input) {
        if (input == null) return "";
        return input
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}