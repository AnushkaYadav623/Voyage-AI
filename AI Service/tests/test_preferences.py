"""Tests for the preference analysis endpoint."""

from unittest.mock import MagicMock
from fastapi.testclient import TestClient


VALID_PREFERENCE_PAYLOAD = {
    "trip_id": "trip-001",
    "group_size": 3,
    "currency": "USD",
    "departure_location": "New York",
    "start_date": "2025-06-01",
    "end_date": "2025-06-07",
    "duration_days": 7,
    "members": [
        {
            "member_id": "user-1",
            "min_budget": 500.0,
            "max_budget": 1500.0,
            "interests": ["hiking", "photography"],
            "activities_liked": ["trekking", "sightseeing"],
        },
        {
            "member_id": "user-2",
            "min_budget": 800.0,
            "max_budget": 2000.0,
            "interests": ["food", "culture"],
            "activities_liked": ["museums", "dining"],
        },
        {
            "member_id": "user-3",
            "min_budget": 600.0,
            "max_budget": 1800.0,
            "interests": ["adventure", "hiking"],
            "activities_liked": ["rafting", "camping"],
        },
    ],
}


def test_analyze_preferences_success(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_preference_service: MagicMock,
) -> None:
    """Verify POST /ai/analyze-preferences returns 200 and calls service."""
    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=VALID_PREFERENCE_PAYLOAD,
    )
    assert response.status_code == 200
    mock_preference_service.analyze.assert_called_once()
    data = response.json()
    assert data["trip_id"] == "trip-001"
    assert data["overall_travel_style"] == "Balanced cultural exploration"


def test_analyze_preferences_missing_auth(client: TestClient) -> None:
    """Verify request without X-Internal-API-Key returns 401 Unauthorized."""
    response = client.post(
        "/ai/analyze-preferences",
        json=VALID_PREFERENCE_PAYLOAD,
    )
    assert response.status_code == 401
    data = response.json()
    assert data["error"]["code"] == "UNAUTHORIZED"


def test_analyze_preferences_invalid_auth(client: TestClient) -> None:
    """Verify request with wrong API key returns 403 Forbidden."""
    bad_headers = {"X-Internal-API-Key": "invalid-secret-key"}
    response = client.post(
        "/ai/analyze-preferences",
        headers=bad_headers,
        json=VALID_PREFERENCE_PAYLOAD,
    )
    assert response.status_code == 403
    data = response.json()
    assert data["error"]["code"] == "FORBIDDEN"


def test_analyze_preferences_missing_fields(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify request missing required fields returns 422 Unprocessable Entity."""
    incomplete_payload = {
        "group_size": 3,
        # missing trip_id, departure_location, members
    }
    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=incomplete_payload,
    )
    assert response.status_code == 422
    data = response.json()
    assert data["error"]["code"] == "INVALID_REQUEST"


def test_analyze_preferences_invalid_group_size(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify group_size < 2 returns 422 Unprocessable Entity."""
    payload = VALID_PREFERENCE_PAYLOAD.copy()
    payload["group_size"] = 1  # Minimum allowed is 2
    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=payload,
    )
    assert response.status_code == 422


def test_analyze_preferences_too_few_members(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify members list with fewer than 2 members returns 422."""
    payload = dict(VALID_PREFERENCE_PAYLOAD)
    payload["members"] = [VALID_PREFERENCE_PAYLOAD["members"][0]]  # Only 1 member
    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=payload,
    )
    assert response.status_code == 422


def test_analyze_preferences_invalid_dates(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify start_date > end_date returns 422."""
    payload = dict(VALID_PREFERENCE_PAYLOAD)
    payload["start_date"] = "2025-06-15"
    payload["end_date"] = "2025-06-01"  # Before start_date
    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=payload,
    )
    assert response.status_code == 422


def test_analyze_preferences_response_structure(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_preference_service: MagicMock,
) -> None:
    """Verify complete response schema structure from /ai/analyze-preferences."""
    response = client.post(
        "/ai/analyze-preferences",
        headers=auth_headers,
        json=VALID_PREFERENCE_PAYLOAD,
    )
    assert response.status_code == 200
    data = response.json()

    assert "request_id" in data
    assert "trip_id" in data
    assert "group_summary" in data
    assert "overall_travel_style" in data
    assert "common_interests" in data
    assert "common_preferences" in data
    assert "common_constraints" in data
    assert "budget_overlap" in data
    assert "date_overlap" in data
    assert "conflicting_preferences" in data
    assert "feasibility" in data
    assert "suggested_next_steps" in data
    assert "assumptions" in data
    assert "generated_at" in data

    # Verify nested structures
    assert "min_budget" in data["budget_overlap"]
    assert "max_budget" in data["budget_overlap"]
    assert "has_overlap" in data["budget_overlap"]
    assert "is_feasible" in data["feasibility"]
    assert "confidence" in data["feasibility"]
    assert isinstance(data["common_preferences"], list)
    assert isinstance(data["conflicting_preferences"], list)
