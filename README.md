# Notification Service

A real-time multi-instance notification system built with Spring Boot, RabbitMQ, and WebSocket for instant message delivery across distributed services.

## Flow

1. **User Login** - User authenticates via `POST /auth/login` and receives a short-lived JWT token
2. **WebSocket Connection** - User establishes a STOMP WebSocket connection with the token
3. **Notification API** - Sender posts notification via `POST /notifications` with target type (UNICAST | MULTICAST | BROADCAST)
4. **Audit Storage** - Notification is stored in PostgreSQL as an audit log entry
5. **Event Publishing** - Notification is published to RabbitMQ topic exchange, fanning out to all instances
6. **Real-time Delivery** - Each instance delivers to its locally connected users via WebSocket

## Running

Start all required services using Docker Compose:

```bash
docker-compose up -d
```

This starts:
- PostgreSQL (port 5432)
- RabbitMQ (port 5672)

Then run the Spring Boot application on multiple ports for multi-instance testing:

```bash
# Terminal 1
mvn spring-boot:run

# Terminal 2
mvn spring-boot:run -Dspring-boot.run.port=8081

# Terminal 3
mvn spring-boot:run -Dspring-boot.run.port=8082
```

## Testing

Run the unicast delivery test:

```bash
node test-unicast-delivery.js
```

Run the multicast delivery test:

```bash
node test-multicast-delivery.js
```

Run the broadcast delivery test:

```bash
node test-broadcast-delivery.js
```

Both tests automatically log in users, establish WebSocket connections, and verify notification delivery across multiple instances.