function notFoundHandler(req, res) {
  res.status(404).json({
    success: false,
    error: `Route not found: ${req.method} ${req.originalUrl}`,
  });
}

// eslint-disable-next-line no-unused-vars
function errorHandler(err, req, res, next) {
  if (err && err.type === "entity.parse.failed") {
    return res.status(400).json({
      success: false,
      error: "Invalid JSON payload",
    });
  }

  if (err && err.name === "ValidationError") {
    return res.status(400).json({
      success: false,
      error: err.message,
    });
  }

  console.error("[ERROR]", err);

  return res.status(500).json({
    success: false,
    error: "Internal server error",
  });
}

module.exports = {
  notFoundHandler,
  errorHandler,
};
