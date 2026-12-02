"""Cross-cutting validation, authentication, and error mapping tests."""

from unittest.mock import MagicMock
from fastapi.testclient import TestClient

from app.api.dependencies import get_preference_service
from app.core.exceptions import (
    GeminiAPIError,
    GeminiRateLimitError,
    GeminiTimeoutError,
    InvalidAIResponseError,
)
from app.main import app

VALID_BASE_PREFERENCES = {
    "trip_id": "trip-001",
    "group_size": 3,
    "currency": "USD",
    "departure_location": "New York",
    "members": [
        {"member_id": "u1", "min_budget": 500, "max_budget": 1500},
        {"member_id": "u2", "min_budget": 800, "max_budget": 2000},
    ],
}


def test_missing_trip_id(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify each AI endpoint rejects payloads missing trip_id with 422."""
    endpoints_and_payloads = [
        (
            "/ai/analyze-preferences",
            {
                "group_size": 2,
                "departure_location": "NYC",
                "members": [{"member_id": "u1"}, {"member_id": "u2"}],
            },
        ),
        (
            "/ai/recommend-destinations",
            {
                "group_size": 2,
                "departure_location": "NYC",
                "min_budget": 1000,
                "max_budget": 2000,
            },
        ),
        (
            "/ai/generate-itinerary",
            {
                "destination": "Paris",
                "country": "France",
                "start_date": "2025-07-01",
                "end_date": "2025-07-03",
                "duration_days": 3,
                "num_travelers": 2,
                "min_budget": 1000,
                "max_budget": 3000,
            },
        ),
        (
            "/ai/resolve-conflicts",
            {
                "group_size": 2,
                "conflicts": [
                    {
                        "conflict_id": "c1",
                        "category": "destination",
                        "description": "disagreement",
                        "members": [
                            {"member_id": "u1", "preference": "Beach"},
                            {"member_id": "u2", "preference": "City"},
                        ],
                    }
                ],
            },
        ),
        (
            "/ai/optimize-budget",
            {
                "group_size": 2,
                "trip_duration_days": 3,
                "destination": "Rome",
                "total_budget": 3000,
                "member_budgets": [
                    {"member_id": "u1", "min_budget": 500, "max_budget": 1500}
                ],
                "expenses": [{"category": "hotel", "estimated_cost": 1500}],
            },
        ),
    ]

    for endpoint, payload in endpoints_and_payloads:
        response = client.post(endpoint, headers=auth_headers, json=payload)
        assert response.status_code == 422, f"Expected 422 for {endpoint} with missing trip_id"
        data = response.json()
        assert "error" in data
        assert data["error"]["code"] == "INVALID_REQUEST"


def test_invalid_currency(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify currency with invalid length returns 422."""
    payload = dict(VALID_BASE_PREFERENCES)
    payload["currency"] = "INVALID"  # Max length is 3
    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=payload,
    )
    assert response.status_code == 422
    data = response.json()
    assert data["error"]["code"] == "INVALID_REQUEST"


def test_negative_budget(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify negative budget constraints trigger 422 validation error."""
    payload = dict(VALID_BASE_PREFERENCES)
    payload["members"] = [
        {"member_id": "u1", "min_budget": -50.0, "max_budget": 1000.0},
        {"member_id": "u2", "min_budget": 500.0, "max_budget": 1500.0},
    ]
    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=payload,
    )
    assert response.status_code == 422
    data = response.json()
    assert data["error"]["code"] == "INVALID_REQUEST"


def test_zero_group_size(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify group_size = 0 is rejected with 422."""
    payload = dict(VALID_BASE_PREFERENCES)
    payload["group_size"] = 0
    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=payload,
    )
    assert response.status_code == 422


def test_auth_missing_header(client: TestClient) -> None:
    """Verify 401 UNAUTHORIZED when X-Internal-API-Key is absent."""
    response = client.post(
        "/ai/analyze-preferences",
        json=VALID_BASE_PREFERENCES,
    )
    assert response.status_code == 401
    data = response.json()
    assert "error" in data
    assert data["error"]["code"] == "UNAUTHORIZED"
    assert "request_id" in data["error"]


def test_auth_wrong_key(client: TestClient) -> None:
    """Verify 403 FORBIDDEN when X-Internal-API-Key does not match."""
    headers = {"X-Internal-API-Key": "completely-wrong-key"}
    response = client.post(
        "/ai/analyze-preferences",
        headers=headers,
        json=VALID_BASE_PREFERENCES,
    )
    assert response.status_code == 403
    data = response.json()
    assert "error" in data
    assert data["error"]["code"] == "FORBIDDEN"
    assert "request_id" in data["error"]


def test_gemini_api_error_returns_502(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify GeminiAPIError raised during execution maps to HTTP 502."""
    mock_service = MagicMock()
    mock_service.analyze.side_effect = GeminiAPIError(
        message="Gemini backend unavailable", request_id="req-502"
    )
    app.dependency_overrides[get_preference_service] = lambda: mock_service

    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=VALID_BASE_PREFERENCES,
    )
    assert response.status_code == 502
    data = response.json()
    assert data["error"]["code"] == "AI_SERVICE_ERROR"
    assert "Gemini backend unavailable" in data["error"]["message"]


def test_gemini_timeout_returns_504(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify GeminiTimeoutError maps to HTTP 504 Gateway Timeout."""
    mock_service = MagicMock()
    mock_service.analyze.side_effect = GeminiTimeoutError(
        message="Gemini request timed out after 60s", request_id="req-504"
    )
    app.dependency_overrides[get_preference_service] = lambda: mock_service

    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=VALID_BASE_PREFERENCES,
    )
    assert response.status_code == 504
    data = response.json()
    assert data["error"]["code"] == "AI_TIMEOUT"
    assert "timed out" in data["error"]["message"]


def test_gemini_rate_limit_returns_429(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify GeminiRateLimitError maps to HTTP 429 Too Many Requests."""
    mock_service = MagicMock()
    mock_service.analyze.side_effect = GeminiRateLimitError(
        message="Quota exceeded for gemini-3.5-flash-lite", request_id="req-429"
    )
    app.dependency_overrides[get_preference_service] = lambda: mock_service

    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=VALID_BASE_PREFERENCES,
    )
    assert response.status_code == 429
    data = response.json()
    assert data["error"]["code"] == "RATE_LIMITED"
    assert "Quota exceeded" in data["error"]["message"]


def test_invalid_ai_response_returns_502(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify InvalidAIResponseError maps to HTTP 502 Bad Gateway."""
    mock_service = MagicMock()
    mock_service.analyze.side_effect = InvalidAIResponseError(
        message="Unparseable JSON from model", request_id="req-inv"
    )
    app.dependency_overrides[get_preference_service] = lambda: mock_service

    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=VALID_BASE_PREFERENCES,
    )
    assert response.status_code == 502
    data = response.json()
    assert data["error"]["code"] == "INVALID_AI_RESPONSE"
    assert "Unparseable" in data["error"]["message"]
