"""Security and authentication utilities for internal service-to-service communication."""

import hmac
from fastapi import HTTPException, Request, status
from app.core.config import get_settings


def verify_api_key(request: Request) -> None:
    """Validate internal service API key from the X-Internal-API-Key header.

    Raises:
        HTTPException(401): If the X-Internal-API-Key header is missing.
        HTTPException(403): If the provided API key does not match configuration.
    """
    api_key_header = request.headers.get("X-Internal-API-Key")
    if not api_key_header:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail={
                "code": "UNAUTHORIZED",
                "message": "Missing required 'X-Internal-API-Key' header",
            },
        )

    settings = get_settings()
    expected_key = settings.INTERNAL_API_KEY.get_secret_value()

    if not hmac.compare_digest(
        api_key_header.encode("utf-8"), expected_key.encode("utf-8")
    ):
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail={
                "code": "FORBIDDEN",
                "message": "Invalid internal service API key",
            },
        )

    return None
