"""TripSync AI Service - FastAPI application entrypoint."""

from collections.abc import AsyncIterator
from contextlib import asynccontextmanager
import logging
import uuid
from fastapi import FastAPI, Request

from app.api.routes import router
from app.core.config import get_settings
from app.core.exceptions import register_exception_handlers
from app.core.logging_config import setup_logging

logger = logging.getLogger("tripsync-ai.main")


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncIterator[None]:
    """Manage application startup and shutdown lifecycle events."""
    settings = get_settings()
    setup_logging(settings.LOG_LEVEL)
    logger.info(
        "Starting %s v%s [env=%s, model=%s]",
        settings.SERVICE_NAME,
        settings.SERVICE_VERSION,
        settings.ENVIRONMENT,
        settings.GEMINI_MODEL,
    )
    yield
    logger.info("Shutting down %s service gracefully", settings.SERVICE_NAME)


settings = get_settings()

app = FastAPI(
    title="TripSync AI Service",
    description="AI-powered collaborative group trip planning, optimization, and mediation service",
    version=settings.SERVICE_VERSION,
    lifespan=lifespan,
)


@app.middleware("http")
async def add_request_id(request: Request, call_next):
    """Assign or propagate unique correlation request ID for every incoming HTTP request."""
    request_id = request.headers.get("X-Request-ID") or str(uuid.uuid4())
    request.state.request_id = request_id
    response = await call_next(request)
    response.headers["X-Request-ID"] = request_id
    return response


# Register centralized exception handlers
register_exception_handlers(app)

# Include API endpoints
app.include_router(router)
