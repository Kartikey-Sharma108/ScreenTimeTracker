const mongoose = require("mongoose");
const { DATE_PATTERN, isValidDateString } = require("../utils/date");

const appUsageSchema = new mongoose.Schema(
  {
    packageName: {
      type: String,
      required: true,
      trim: true,
    },
    appName: {
      type: String,
      required: true,
      trim: true,
    },
    durationSec: {
      type: Number,
      required: true,
      min: 0,
    },
  },
  { _id: false }
);

const dailyUsageSchema = new mongoose.Schema(
  {
    date: {
      type: String,
      required: true,
      unique: true,
      match: DATE_PATTERN,
      validate: {
        validator: isValidDateString,
        message: "date must be a valid calendar date in YYYY-MM-DD format",
      },
    },
    totalScreenTimeSec: {
      type: Number,
      required: true,
      min: 0,
      default: 0,
    },
    apps: {
      type: [appUsageSchema],
      default: [],
    },
    lastSyncedAt: {
      type: Date,
      required: true,
      default: Date.now,
    },
  },
  {
    versionKey: false,
    collection: "daily_usages",
  }
);

const DailyUsage = mongoose.model("DailyUsage", dailyUsageSchema);

module.exports = DailyUsage;
