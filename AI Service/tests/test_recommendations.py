"""Tests for the destination recommendation endpoint."""

from unittest.mock import MagicMock
from fastapi.testclient import TestClient

VALID_RECOMMENDATION_PAYLOAD = {
    "trip_id": "trip-001",
    "group_size": 4,
    "currency": "USD",
    "departure_location": "London",
    "duration_days": 5,
    "min_budget": 1000.0,
    "max_budget": 3000.0,
    "interests": ["history", "food", "architecture"],
    "preferred_environments": ["city", "coastal"],
    "member_preferences": [
        {
            "member_name": "Avery",
            "preferred_destinations": ["Kyoto"],
            "travel_style": "RELAXED",
            "interests": ["temples", "food"],
            "min_budget": 800.0,
            "max_budget": 1600.0,
            "date_constraints": ["2027-04-01 to 2027-04-07"],
        }
    ],
    "activities": ["sightseeing", "dining"],
}


def test_recommend_success(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_recommendation_service: MagicMock,
) -> None:
    """Verify POST /ai/recommend-destinations returns 200 with recommendations."""
    response = client.post(
        "/ai/recommend-destinations",
        headers=auth_headers,
        json=VALID_RECOMMENDATION_PAYLOAD,
    )
    assert response.status_code == 200
    mock_recommendation_service.recommend.assert_called_once()
    request = mock_recommendation_service.recommend.call_args.kwargs["request"]
    assert request.member_preferences[0].preferred_destinations == ["Kyoto"]
    assert request.member_preferences[0].travel_style == "RELAXED"
    data = response.json()
    assert data["trip_id"] == "trip-001"
    assert len(data["recommendations"]) >= 1


def test_recommend_missing_auth(client: TestClient) -> None:
    """Verify unauthenticated request returns 401."""
    response = client.post(
        "/ai/recommend-destinations",
        json=VALID_RECOMMENDATION_PAYLOAD,
    )
    assert response.status_code == 401
    data = response.json()
    assert data["error"]["code"] == "UNAUTHORIZED"


def test_recommend_invalid_budget(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify min_budget > max_budget triggers 422 validation error."""
    payload = dict(VALID_RECOMMENDATION_PAYLOAD)
    payload["min_budget"] = 4000.0
    payload["max_budget"] = 2000.0  # min > max
    response = client.post(
        "/ai/recommend-destinations",
        headers=auth_headers,
        json=payload,
    )
    assert response.status_code == 422
    data = response.json()
    assert data["error"]["code"] == "INVALID_REQUEST"


def test_recommend_response_has_disclaimer(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_recommendation_service: MagicMock,
) -> None:
    """Verify response includes a non-empty disclaimer string."""
    response = client.post(
        "/ai/recommend-destinations",
        headers=auth_headers,
        json=VALID_RECOMMENDATION_PAYLOAD,
    )
    assert response.status_code == 200
    data = response.json()
    assert "disclaimer" in data
    assert len(data["disclaimer"]) > 10


def test_recommend_response_structure(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_recommendation_service: MagicMock,
) -> None:
    """Verify complete schema structure of destination recommendation response."""
    response = client.post(
        "/ai/recommend-destinations",
        headers=auth_headers,
        json=VALID_RECOMMENDATION_PAYLOAD,
    )
    assert response.status_code == 200
    data = response.json()

    assert "request_id" in data
    assert "trip_id" in data
    assert "recommendations" in data
    assert "group_size" in data
    assert "currency" in data
    assert "disclaimer" in data
    assert "generated_at" in data

    first_rec = data["recommendations"][0]
    assert "name" in first_rec
    assert "country" in first_rec
    assert "description" in first_rec
    assert "suitability_score" in first_rec
    assert "suitability_label" in first_rec
    assert "estimated_total_cost" in first_rec
    assert "estimated_per_person_cost" in first_rec
    assert "budget_compatibility" in first_rec
    assert "preference_match_details" in first_rec
    assert "main_attractions" in first_rec
    assert "advantages" in first_rec
    assert "disadvantages" in first_rec
    assert "reasons" in first_rec
    assert "assumptions" in first_rec
