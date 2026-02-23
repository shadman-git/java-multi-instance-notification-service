package com.example.notification.mq;

import com.example.notification.config.RabbitMQConfig;
import com.example.notification.dto.NotificationMessage;
import com.example.notification.websocket.NotificationDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * RabbitMQ consumer for notification events.
 * Receives notifications from the queue and distributes them to connected users.
 */
@Component
public class NotificationConsumer {
    
    private static final Logger logger = LoggerFactory.getLogger(NotificationConsumer.class);
    
    private final NotificationDistributor notificationDistributor;
    
    public NotificationConsumer(NotificationDistributor notificationDistributor) {
        this.notificationDistributor = notificationDistributor;
    }
    
    /**
     * Listen for notification messages from RabbitMQ.
     * Each instance receives the message and delivers to its locally connected users.
     */
    @RabbitListener(queues = "#{@rabbitMQConfig.getNotificationQueue()}")
    public void handleNotification(NotificationMessage message) {
        logger.info("\nReceived notification {} for users: {}",
                message.getNotificationId(), message.getTargets().getUsers());
        
        try {
            int delivered = notificationDistributor.distribute(message);
            logger.info("\nNotification {} delivered to {} users on this instance",
                    message.getNotificationId(), delivered);
        } catch (Exception e) {
            logger.error("\nError distributing notification {}: {}",
                    message.getNotificationId(), e.getMessage(), e);
            // Don't rethrow - let RabbitMQ know we handled the message
            // Delivery failures are logged but don't block processing.
            // RabbitMQ requeues the message cuz this Message is NACK'd (negative acknowledge)
            // Result: Message goes BACK to queue
            // Same instance or another instance will retry
            // Could cause infinite retry loop if error is permanent
        }
    }
}