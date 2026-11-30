"""Tests for the itinerary generation endpoint."""

from unittest.mock import MagicMock
from fastapi.testclient import TestClient

VALID_ITINERARY_PAYLOAD = {
    "trip_id": "trip-001",
    "destination": "Paris",
    "country": "France",
    "start_date": "2025-07-01",
    "end_date": "2025-07-03",
    "duration_days": 3,
    "num_travelers": 4,
    "currency": "EUR",
    "min_budget": 2000.0,
    "max_budget": 5000.0,
    "interests": ["art", "food", "history"],
    "activities": ["museum visits", "wine tasting"],
}


def test_generate_itinerary_success(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_itinerary_service: MagicMock,
) -> None:
    """Verify POST /ai/generate-itinerary returns 200 with generated days."""
    response = client.post(
        "/ai/generate-itinerary",
        headers=auth_headers,
        json=VALID_ITINERARY_PAYLOAD,
    )
    assert response.status_code == 200
    mock_itinerary_service.generate.assert_called_once()
    data = response.json()
    assert data["trip_id"] == "trip-001"
    assert data["destination"] == "Paris"
    assert len(data["days"]) == 3


def test_generate_missing_auth(client: TestClient) -> None:
    """Verify request without authentication header returns 401."""
    response = client.post(
        "/ai/generate-itinerary",
        json=VALID_ITINERARY_PAYLOAD,
    )
    assert response.status_code == 401
    data = response.json()
    assert data["error"]["code"] == "UNAUTHORIZED"


def test_generate_response_has_budget_summary(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_itinerary_service: MagicMock,
) -> None:
    """Verify response includes a comprehensive budget summary breakdown."""
    response = client.post(
        "/ai/generate-itinerary",
        headers=auth_headers,
        json=VALID_ITINERARY_PAYLOAD,
    )
    assert response.status_code == 200
    data = response.json()
    assert "budget_summary" in data
    summary = data["budget_summary"]
    assert "total_estimated_cost" in summary
    assert "per_person_cost" in summary
    assert "accommodation_total" in summary
    assert "transport_total" in summary
    assert "food_total" in summary
    assert "activity_total" in summary
    assert "miscellaneous_total" in summary
    assert "budget_status" in summary
    assert "budget_difference" in summary


def test_generate_response_has_correct_days(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_itinerary_service: MagicMock,
) -> None:
    """Verify response days count matches requested duration and time slots exist."""
    response = client.post(
        "/ai/generate-itinerary",
        headers=auth_headers,
        json=VALID_ITINERARY_PAYLOAD,
    )
    assert response.status_code == 200
    data = response.json()
    assert len(data["days"]) == VALID_ITINERARY_PAYLOAD["duration_days"]

    for idx, day in enumerate(data["days"], start=1):
        assert day["day_number"] == idx
        assert "morning" in day
        assert "afternoon" in day
        assert "evening" in day
        assert "daily_estimated_cost" in day
        assert "activity" in day["morning"]
        assert "activity" in day["afternoon"]
        assert "activity" in day["evening"]


def test_generate_invalid_duration(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify duration_days < 1 or > 30 returns 422."""
    payload_zero = dict(VALID_ITINERARY_PAYLOAD)
    payload_zero["duration_days"] = 0
    response = client.post(
        "/ai/generate-itinerary",
        headers=auth_headers,
        json=payload_zero,
    )
    assert response.status_code == 422

    payload_large = dict(VALID_ITINERARY_PAYLOAD)
    payload_large["duration_days"] = 35
    response = client.post(
        "/ai/generate-itinerary",
        headers=auth_headers,
        json=payload_large,
    )
    assert response.status_code == 422
