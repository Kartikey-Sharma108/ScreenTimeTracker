const { isValidDateString } = require("../utils/date");

function isFiniteNonNegativeNumber(value) {
  return typeof value === "number" && Number.isFinite(value) && value >= 0;
}

/**
 * Validates and normalizes POST /api/usage/sync payloads.
 * Deduplicates apps by packageName (summing durationSec) and sorts descending.
 */
function validateSyncPayload(req, res, next) {
  const body = req.body;

  if (!body || typeof body !== "object" || Array.isArray(body)) {
    return res.status(400).json({
      success: false,
      error: "Request body must be a JSON object",
    });
  }

  const { date, totalScreenTimeSec, apps } = body;

  if (!isValidDateString(date)) {
    return res.status(400).json({
      success: false,
      error: "Field 'date' is required and must be a valid YYYY-MM-DD string",
    });
  }

  if (!isFiniteNonNegativeNumber(totalScreenTimeSec)) {
    return res.status(400).json({
      success: false,
      error: "Field 'totalScreenTimeSec' is required and must be a non-negative number",
    });
  }

  if (!Array.isArray(apps)) {
    return res.status(400).json({
      success: false,
      error: "Field 'apps' is required and must be an array",
    });
  }

  const appMap = new Map();

  for (let i = 0; i < apps.length; i += 1) {
    const item = apps[i];

    if (!item || typeof item !== "object" || Array.isArray(item)) {
      return res.status(400).json({
        success: false,
        error: `apps[${i}] must be an object`,
      });
    }

    const packageName = typeof item.packageName === "string" ? item.packageName.trim() : "";
    const appName = typeof item.appName === "string" ? item.appName.trim() : "";
    const durationSec = item.durationSec;

    if (packageName.length === 0) {
      return res.status(400).json({
        success: false,
        error: `apps[${i}].packageName must be a non-empty string`,
      });
    }

    if (appName.length === 0) {
      return res.status(400).json({
        success: false,
        error: `apps[${i}].appName must be a non-empty string`,
      });
    }

    if (!isFiniteNonNegativeNumber(durationSec)) {
      return res.status(400).json({
        success: false,
        error: `apps[${i}].durationSec must be a non-negative number`,
      });
    }

    const roundedDuration = Math.round(durationSec);
    if (roundedDuration === 0) {
      continue;
    }

    if (appMap.has(packageName)) {
      const existing = appMap.get(packageName);
      existing.durationSec += roundedDuration;
    } else {
      appMap.set(packageName, {
        packageName,
        appName,
        durationSec: roundedDuration,
      });
    }
  }

  const normalizedApps = Array.from(appMap.values()).sort(
    (a, b) => b.durationSec - a.durationSec
  );

  req.validatedUsage = {
    date,
    totalScreenTimeSec: Math.round(totalScreenTimeSec),
    apps: normalizedApps,
  };

  return next();
}

module.exports = {
  validateSyncPayload,
};
