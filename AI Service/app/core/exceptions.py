"""Custom exceptions and centralized exception handlers for TripSync AI service."""

import logging
import uuid
from typing import Any
from fastapi import FastAPI, Request, status
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from starlette.exceptions import HTTPException as StarletteHTTPException

logger = logging.getLogger("tripsync-ai.exceptions")


class AIServiceError(Exception):
    """Base exception for TripSync AI service errors."""

    def __init__(
        self,
        message: str,
        code: str = "AI_SERVICE_ERROR",
        status_code: int = status.HTTP_500_INTERNAL_SERVER_ERROR,
        request_id: str = "",
    ) -> None:
        super().__init__(message)
        self.message = message
        self.code = code
        self.status_code = status_code
        self.request_id = request_id


class GeminiAPIError(AIServiceError):
    """Raised when Google Gemini API encounters an upstream error."""

    def __init__(
        self,
        message: str = "Google Gemini API error occurred",
        request_id: str = "",
    ) -> None:
        super().__init__(
            message=message,
            code="AI_SERVICE_ERROR",
            status_code=status.HTTP_502_BAD_GATEWAY,
            request_id=request_id,
        )


class GeminiRateLimitError(AIServiceError):
    """Raised when Google Gemini API rate limits are exceeded."""

    def __init__(
        self,
        message: str = "Google Gemini API rate limit exceeded",
        request_id: str = "",
    ) -> None:
        super().__init__(
            message=message,
            code="RATE_LIMITED",
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            request_id=request_id,
        )


class GeminiTimeoutError(AIServiceError):
    """Raised when Google Gemini API requests time out."""

    def __init__(
        self,
        message: str = "Google Gemini API request timed out",
        request_id: str = "",
    ) -> None:
        super().__init__(
            message=message,
            code="AI_TIMEOUT",
            status_code=status.HTTP_504_GATEWAY_TIMEOUT,
            request_id=request_id,
        )


class InvalidAIResponseError(AIServiceError):
    """Raised when Gemini returns a response that cannot be parsed into the expected schema."""

    def __init__(
        self,
        message: str = "Gemini returned an invalid or unparseable response",
        request_id: str = "",
    ) -> None:
        super().__init__(
            message=message,
            code="INVALID_AI_RESPONSE",
            status_code=status.HTTP_502_BAD_GATEWAY,
            request_id=request_id,
        )


class InsufficientDataError(AIServiceError):
    """Raised when input data is insufficient to perform meaningful AI analysis."""

    def __init__(
        self,
        message: str = "Insufficient data provided for analysis",
        request_id: str = "",
    ) -> None:
        super().__init__(
            message=message,
            code="INSUFFICIENT_DATA",
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT if hasattr(status, "HTTP_422_UNPROCESSABLE_CONTENT") else 422,
            request_id=request_id,
        )


class ServiceValidationError(AIServiceError):
    """Raised when service-level domain validation fails."""

    def __init__(
        self,
        message: str = "Validation error",
        request_id: str = "",
    ) -> None:
        super().__init__(
            message=message,
            code="VALIDATION_ERROR",
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT if hasattr(status, "HTTP_422_UNPROCESSABLE_CONTENT") else 422,
            request_id=request_id,
        )


def _get_request_id(request: Request) -> str:
    """Retrieve request ID from request state or generate a fallback UUID."""
    return getattr(request.state, "request_id", None) or str(uuid.uuid4())


def register_exception_handlers(app: FastAPI) -> None:
    """Register custom exception handlers with the FastAPI application instance."""

    @app.exception_handler(AIServiceError)
    async def ai_service_error_handler(
        request: Request, exc: AIServiceError
    ) -> JSONResponse:
        req_id = exc.request_id or _get_request_id(request)
        logger.error(
            "AIServiceError [%s]: %s (request_id=%s)",
            exc.code,
            exc.message,
            req_id,
        )
        return JSONResponse(
            status_code=exc.status_code,
            content={
                "error": {
                    "code": exc.code,
                    "message": exc.message,
                    "request_id": req_id,
                }
            },
        )

    @app.exception_handler(RequestValidationError)
    async def validation_error_handler(
        request: Request, exc: RequestValidationError
    ) -> JSONResponse:
        req_id = _get_request_id(request)
        errors = exc.errors()
        error_msgs = []
        for err in errors:
            loc = " -> ".join(str(item) for item in err.get("loc", []))
            msg = err.get("msg", "Invalid value")
            error_msgs.append(f"{loc}: {msg}" if loc else msg)
        combined_message = "; ".join(error_msgs) if error_msgs else "Invalid request data"
        logger.warning(
            "RequestValidationError: %s (request_id=%s)",
            combined_message,
            req_id,
        )
        return JSONResponse(
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT if hasattr(status, "HTTP_422_UNPROCESSABLE_CONTENT") else 422,
            content={
                "error": {
                    "code": "INVALID_REQUEST",
                    "message": combined_message,
                    "request_id": req_id,
                }
            },
        )

    @app.exception_handler(StarletteHTTPException)
    async def http_exception_handler(
        request: Request, exc: StarletteHTTPException
    ) -> JSONResponse:
        req_id = _get_request_id(request)
        if isinstance(exc.detail, dict):
            code = exc.detail.get("code", f"HTTP_{exc.status_code}")
            message = exc.detail.get("message", str(exc.detail))
            req_id = exc.detail.get("request_id", req_id)
        else:
            if exc.status_code == status.HTTP_401_UNAUTHORIZED:
                code = "UNAUTHORIZED"
            elif exc.status_code == status.HTTP_403_FORBIDDEN:
                code = "FORBIDDEN"
            elif exc.status_code == status.HTTP_404_NOT_FOUND:
                code = "NOT_FOUND"
            else:
                code = f"HTTP_{exc.status_code}"
            message = str(exc.detail)

        logger.warning(
            "HTTPException [%s] (%d): %s (request_id=%s)",
            code,
            exc.status_code,
            message,
            req_id,
        )
        return JSONResponse(
            status_code=exc.status_code,
            content={
                "error": {
                    "code": code,
                    "message": message,
                    "request_id": req_id,
                }
            },
        )

    @app.exception_handler(Exception)
    async def generic_exception_handler(
        request: Request, exc: Exception
    ) -> JSONResponse:
        req_id = _get_request_id(request)
        logger.exception(
            "Unhandled internal exception occurred (request_id=%s): %s",
            req_id,
            exc,
        )
        return JSONResponse(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            content={
                "error": {
                    "code": "INTERNAL_ERROR",
                    "message": "An unexpected error occurred. Please try again later.",
                    "request_id": req_id,
                }
            },
        )
