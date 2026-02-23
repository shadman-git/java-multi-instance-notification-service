const http = require('http');
const WebSocket = require('ws');

// Configuration - 3 server instances on 3 different ports
const PORTS = [8080, 8081, 8082];
const USERS = [
    { email: 'user1@test.com', password: 'password123', port: 8080 },
    { email: 'user2@test.com', password: 'password123', port: 8081 },
    { email: 'user3@test.com', password: 'password123', port: 8082 },
    { email: 'user4@test.com', password: 'password123', port: 8081 }
];

// Store active WebSocket connections
const activeConnections = [];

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
            console.log(`📨 Message from ${user.email}: ${data}`);
        });

        ws.on('close', (code, reason) => {
            console.log(`✗ WebSocket DISCONNECTED: ${user.email} (port ${user.port}, code: ${code})`);
            // Remove from active connections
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

async function sendNotification(sender, targetUser, notificationMessage) {
    return new Promise((resolve, reject) => {
        const data = JSON.stringify({
            message: notificationMessage,
            targets: {
                type: 'UNICAST',
                users: [targetUser.email]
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

        console.log(`\n=== Sending notification from ${sender.email} to ${targetUser.email} ===`);
        // console.log(`Notification: "${notificationMessage}"`);

        const req = http.request(options, (res) => {
            let body = '';
            res.on('data', chunk => body += chunk);
            res.on('end', () => {
                try {
                    const response = JSON.parse(body);
                    console.log(`✓ Notification sent successfully`);
                    // console.log(`Response: ${JSON.stringify(response, null, 2)}`);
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
    console.log('║       Unicast Notification Test - User1 to User4           ║');
    console.log('╚════════════════════════════════════════════════════════════╝');
    console.log(`\nStart time: ${new Date().toISOString()}`);
    console.log('All 4 users will login and connect to WebSocket immediately');
    console.log('After 10s, User1 will send unicast notification to User4');
    console.log('WS Connections will timeout after 5 minutes (JWT expiry)');
    console.log('\nLogging in and connecting all users...\n');

    // Login and connect all users immediately (no intervals)
    for (const user of USERS) {
        try {
            console.log(`\n=== Processing user: ${user.email} (port ${user.port}) ===`);
            const token = await login(user);
            user.token = token; // Store token for later use
            await connectWebSocket(token, user);
        } catch (error) {
            console.log(`Failed to process ${user.email}: ${error.message}`);
        }
    }

    console.log('\n╔════════════════════════════════════════════════════════════╗');
    console.log('║  All users connected! Waiting 10s before sending...        ║');
    console.log('╚════════════════════════════════════════════════════════════╝');
    console.log(`\nActive connections: ${activeConnections.length}`);

    // Wait 10 seconds before sending notification
    await new Promise(resolve => setTimeout(resolve, 10000));

    // User1 sends unicast notification to User4
    const user1 = USERS.find(u => u.email === 'user1@test.com');
    const user4 = USERS.find(u => u.email === 'user4@test.com');

    await sendNotification(user1, user4, 'Hello User4, this is a unicast notification from User1!');

    console.log('\n╔════════════════════════════════════════════════════════════╗');
    console.log('║  Notification sent! Monitoring connections...              ║');
    console.log('╚═══════════════════════════════════════════��════════════════╝');
    console.log('\nPress Ctrl+C to exit or wait for the script to end automatically after all ws sessions disconnect\n');

    // Keep the process running
    // Connections will close automatically after 5 minutes (JWT expiry)
}

// Handle graceful shutdown
process.on('SIGINT', () => {
    console.log('\n\nShutting down... Closing all connections...');
    activeConnections.forEach(({ ws, email }) => {
        console.log(`Closing connection for ${email}...`);
        ws.close();
    });
    process.exit(0);
});

// Run the test
runTest().catch(console.error);