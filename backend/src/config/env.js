const dotenv = require("dotenv");

dotenv.config();

const DEFAULT_MONGO_URI = "mongodb://127.0.0.1:27017/screentime_db";
const DEFAULT_PORT = 5000;

const parsedPort = Number.parseInt(process.env.PORT, 10);

const env = {
  nodeEnv: process.env.NODE_ENV || "development",
  port: Number.isInteger(parsedPort) && parsedPort > 0 && parsedPort <= 65535
    ? parsedPort
    : DEFAULT_PORT,
  mongoUri: process.env.MONGODB_URI && process.env.MONGODB_URI.trim().length > 0
    ? process.env.MONGODB_URI.trim()
    : DEFAULT_MONGO_URI,
};

module.exports = env;
