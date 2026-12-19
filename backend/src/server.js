const env = require("./config/env");
const { connectDatabase, disconnectDatabase } = require("./db/connect");
const createApp = require("./app");

async function startServer() {
  try {
    await connectDatabase(env.mongoUri);

    const app = createApp();
    // Bind to 0.0.0.0 so devices on the same local Wi-Fi network can reach this API.
    const server = app.listen(env.port, "0.0.0.0", () => {
      console.log(`[SERVER] Listening on http://0.0.0.0:${env.port} (${env.nodeEnv})`);
      console.log(`[SERVER] Health check: http://127.0.0.1:${env.port}/api/health`);
      console.log(`[SERVER] Sync endpoint: POST http://<YOUR_LOCAL_IP>:${env.port}/api/usage/sync`);
    });

    const shutdown = async (signal) => {
      console.log(`\n[SERVER] Received ${signal}. Shutting down gracefully...`);
      server.close(async () => {
        await disconnectDatabase();
        process.exit(0);
      });
    };

    process.on("SIGINT", () => shutdown("SIGINT"));
    process.on("SIGTERM", () => shutdown("SIGTERM"));
  } catch (err) {
    console.error("[SERVER] Failed to start:", err.message);
    process.exit(1);
  }
}

startServer();
