const DailyUsage = require("../models/DailyUsage");
const { formatLocalDate, formatDuration } = require("../utils/date");

/**
 * POST /api/usage/sync
 * Upserts a daily usage document by date so repeated syncs update in place.
 */
async function syncDailyUsage(req, res, next) {
  try {
    const { date, totalScreenTimeSec, apps } = req.validatedUsage;
    const syncedAt = new Date();

    const updatedDoc = await DailyUsage.findOneAndUpdate(
      { date },
      {
        $set: {
          date,
          totalScreenTimeSec,
          apps,
          lastSyncedAt: syncedAt,
        },
      },
      {
        upsert: true,
        new: true,
        runValidators: true,
        setDefaultsOnInsert: true,
      }
    ).lean();

    console.log(
      `[SYNC] OKAY | date=${date} | total=${formatDuration(totalScreenTimeSec)} (${totalScreenTimeSec}s) | apps=${apps.length} | at=${syncedAt.toISOString()}`
    );

    return res.status(200).json({
      success: true,
      message: "Daily usage synced successfully",
      data: updatedDoc,
    });
  } catch (err) {
    return next(err);
  }
}

/**
 * GET /api/usage/today
 * Returns today's DailyUsage document with apps sorted by durationSec descending.
 */
async function getTodayUsage(req, res, next) {
  try {
    const today = formatLocalDate(new Date());
    const doc = await DailyUsage.findOne({ date: today }).lean();

    if (!doc) {
      return res.status(404).json({
        success: false,
        error: `No usage data synced yet for ${today}`,
        date: today,
      });
    }

    const sortedApps = Array.isArray(doc.apps)
      ? [...doc.apps].sort((a, b) => b.durationSec - a.durationSec)
      : [];

    return res.status(200).json({
      success: true,
      data: {
        ...doc,
        apps: sortedApps,
      },
    });
  } catch (err) {
    return next(err);
  }
}

module.exports = {
  syncDailyUsage,
  getTodayUsage,
};
