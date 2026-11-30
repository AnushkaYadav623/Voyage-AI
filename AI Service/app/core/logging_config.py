"""Logging configuration for TripSync AI service."""

import logging
import sys


def setup_logging(log_level: str = "INFO") -> logging.Logger:
    """Configure structured logging across the application.

    Args:
        log_level: The root logger log level (e.g. 'DEBUG', 'INFO', 'WARNING').

    Returns:
        Configured logger instance for the application.
    """
    numeric_level = getattr(logging, log_level.upper(), logging.INFO)
    log_format = "%(asctime)s - %(name)s - %(levelname)s - %(message)s"

    # Configure root logger handler and formatter
    root_logger = logging.getLogger()
    root_logger.setLevel(numeric_level)

    # Avoid adding duplicate handlers if already configured
    if not root_logger.handlers:
        console_handler = logging.StreamHandler(sys.stdout)
        console_handler.setLevel(numeric_level)
        formatter = logging.Formatter(log_format)
        console_handler.setFormatter(formatter)
        root_logger.addHandler(console_handler)
    else:
        for handler in root_logger.handlers:
            handler.setLevel(numeric_level)
            handler.setFormatter(logging.Formatter(log_format))

    # Suppress verbose loggers
    logging.getLogger("uvicorn.access").setLevel(logging.WARNING)
    logging.getLogger("httpx").setLevel(logging.WARNING)
    logging.getLogger("httpcore").setLevel(logging.WARNING)

    app_logger = logging.getLogger("tripsync-ai")
    app_logger.setLevel(numeric_level)
    return app_logger
