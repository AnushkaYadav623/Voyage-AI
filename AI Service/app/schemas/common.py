"""Common schemas shared across TripSync AI endpoints."""

from pydantic import BaseModel, Field


class ErrorDetail(BaseModel):
    """Detailed error object containing code, human-readable message, and request ID."""

    code: str = Field(..., description="Application error code")
    message: str = Field(..., description="Human-readable error message")
    request_id: str = Field(..., description="Unique request identifier")


class ErrorResponse(BaseModel):
    """Top-level error response envelope."""

    error: ErrorDetail


class HealthResponse(BaseModel):
    """Health check endpoint response payload."""

    status: str = Field(..., description="Service status")
    service: str = Field(..., description="Service name")
    version: str = Field(..., description="Service version")
    timestamp: str = Field(..., description="Current ISO timestamp")
