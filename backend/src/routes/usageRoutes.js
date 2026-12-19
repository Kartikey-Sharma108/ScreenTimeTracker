const express = require("express");
const { syncDailyUsage, getTodayUsage } = require("../controllers/usageController");
const { validateSyncPayload } = require("../middleware/validateUsage");

const router = express.Router();

router.post("/sync", validateSyncPayload, syncDailyUsage);
router.get("/today", getTodayUsage);

module.exports = router;
