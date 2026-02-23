const http = require('http');
const WebSocket = require('ws');

// Configuration - 3 server instances on 3 different ports
const PORTS = [8080, 8081, 8082];
const USERS = [
    { email: 'user1@test.com', password: 'password123', port: 8080 },
    { email: 'user2@test.com', password: 'password123', port: 8081 },
    { email: 'user3@test.com', password: 'password123', port: 8082 }
];

// Store active WebSocket connections
const activeConnections = [];
const receivedNotifications = [];

async function login(user) {
    return new Promise((resolve, reject) => {
        const data = JSON.stringify({
            email: user.email,
            password: user.password
        });

        const options = {
            hostname: 'localhost',
            port: user.port,
            path: '/auth/login',
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Content-Length': data.length
            }
        };

        const req = http.request(options, (res) => {
            let body = '';
            res.on('data', chunk => body += chunk);
            res.on('end', () => {
                try {
                    const response = JSON.parse(body);
                    if (response.token) {
                        console.log(`✓ Login successful: ${user.email} (port ${user.port})`);
                        resolve(response.token);
                    } else {
                        console.log(`✗ Login failed: ${user.email} - ${JSON.stringify(response)}`);
                        reject(new Error('Login failed'));
                    }
                } catch (e) {
                    console.log(`✗ Login error: ${user.email} - ${e.message}`);
                    reject(e);
                }
            });
        });

        req.on('error', (e) => {
            console.log(`✗ Login error: ${user.email} - ${e.message}`);
            reject(e);
        });

        req.write(data);
        req.end();
    });
}

function connectWebSocket(token, user) {
    return new Promise((resolve, reject) => {
        const wsUrl = `ws://localhost:${user.port}/ws?token=${token}`;
        console.log(`  Connecting WebSocket for ${user.email} to port ${user.port}...`);

        const ws = new WebSocket(wsUrl);

        ws.on('open', () => {
            console.log(`✓ WebSocket CONNECTED: ${user.email} (port ${user.port})`);
            activeConnections.push({ ws, email: user.email, port: user.port, connectedAt: new Date() });
            resolve(ws);
        });

        ws.on('message', (data) => {
            const notification = JSON.parse(data.toString());
            console.log(`📨 Notification received by ${user.email}: ${notification.message}`);
            receivedNotifications.push({ user: user.email, notification });
        });

        ws.on('close', (code, reason) => {
            console.log(`✗ WebSocket DISCONNECTED: ${user.email} (port ${user.port}, code: ${code})`);
            const index = activeConnections.findIndex(c => c.email === user.email);
            if (index > -1) {
                activeConnections.splice(index, 1);
            }
        });

        ws.on('error', (error) => {
            console.log(`⚠ WebSocket ERROR: ${user.email} - ${error.message}`);
            reject(error);
        });
    });
}

async function sendBroadcastNotification(sender, notificationMessage) {
    return new Promise((resolve, reject) => {
        const data = JSON.stringify({
            message: notificationMessage,
            targets: {
                type: 'BROADCAST',
                users: []
            }
        });

        const options = {
            hostname: 'localhost',
            port: sender.port,
            path: '/notifications',
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Content-Length': data.length,
                'Authorization': `Bearer ${sender.token}`
            }
        };

        console.log(`\n=== Sending BROADCAST from ${sender.email} ===`);
        console.log(`Notification: "${notificationMessage}"`);

        const req = http.request(options, (res) => {
            let body = '';
            res.on('data', chunk => body += chunk);
            res.on('end', () => {
                try {
                    const response = JSON.parse(body);
                    console.log(`✓ Broadcast notification sent successfully`);
                    resolve(response);
                } catch (e) {
                    console.log(`✗ Notification error: ${e.message}`);
                    reject(e);
                }
            });
        });

        req.on('error', (e) => {
            console.log(`✗ Notification request error: ${e.message}`);
            reject(e);
        });

        req.write(data);
        req.end();
    });
}

async function runTest() {
    console.log('╔════════════════════════════════════════════════════════════╗');
    console.log('║          Broadcast Notification Test - Single Scenario      ║');
    console.log('╚════════════════════════════════════════════════════════════╝');
    console.log(`\nStart time: ${new Date().toISOString()}`);
    console.log('All 3 users will login and connect to WebSocket');
    console.log('Scenario: User1 sends BROADCAST notification');
    console.log('Expected: All 3 users receive the notification\n');

    // Login and connect all users
    for (const user of USERS) {
        try {
            console.log(`\n=== Processing user: ${user.email} (port ${user.port}) ===`);
            const token = await login(user);
            user.token = token;
            await connectWebSocket(token, user);
        } catch (error) {
            console.log(`Failed to process ${user.email}: ${error.message}`);
        }
    }

    console.log(`\n╔════════════════════════════════════════════════════════════╗`);
    console.log('║  All users connected! Waiting 5s before broadcast...       ║');
    console.log('╚════════════════════════════════════════════════════════════╝');
    console.log(`\nActive connections: ${activeConnections.length}`);

    // Wait 5 seconds before sending broadcast
    await new Promise(resolve => setTimeout(resolve, 5000));

    // Send broadcast notification
    const user1 = USERS.find(u => u.email === 'user1@test.com');
    await sendBroadcastNotification(
        user1,
        'This is a BROADCAST notification to all connected users!'
    );

    // Wait for all notifications to be received
    console.log('\n╔════════════════════════════════════════════════════════════╗');
    console.log('║  Waiting 3s for notifications to be delivered...           ║');
    console.log('╚════════════════════════════════════════════════════════════╝');
    await new Promise(resolve => setTimeout(resolve, 3000));

    // Report results
    console.log('\n╔════════════════════════════════════════════════════════════╗');
    console.log('║                    Test Results                             ║');
    console.log('╚════════════════════════════════════════════════════════════╝');
    console.log(`\nTotal connected users: ${activeConnections.length}`);
    console.log(`Notifications received: ${receivedNotifications.length}`);

    const uniqueUsers = [...new Set(receivedNotifications.map(r => r.user))];
    console.log(`Unique users notified: ${uniqueUsers.length}`);
    console.log(`Users: ${uniqueUsers.join(', ')}`);

    if (receivedNotifications.length === activeConnections.length) {
        console.log('\n✓ SUCCESS: All connected users received the broadcast!');
    } else {
        console.log(`\n⚠ PARTIAL: ${receivedNotifications.length}/${activeConnections.length} users received notification`);
    }

    console.log('\nTest complete. Closing connections...');
    activeConnections.forEach(({ ws, email }) => {
        ws.close();
    });

    process.exit(0);
}

// Handle graceful shutdown
process.on('SIGINT', () => {
    console.log('\n\nShutting down...');
    activeConnections.forEach(({ ws }) => ws.close());
    process.exit(0);
});

// Run the test
runTest().catch(console.error);