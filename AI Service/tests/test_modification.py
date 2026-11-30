"""Tests for the itinerary modification endpoint."""

from unittest.mock import MagicMock
from fastapi.testclient import TestClient

VALID_MODIFICATION_PAYLOAD = {
    "trip_id": "trip-001",
    "destination": "Paris",
    "country": "France",
    "duration_days": 3,
    "start_date": "2025-07-01",
    "end_date": "2025-07-03",
    "num_travelers": 4,
    "currency": "EUR",
    "current_itinerary": [
        {
            "day_number": 1,
            "date": "2025-07-01",
            "morning": {
                "activity": "Louvre Museum Tour",
                "location": "Rue de Rivoli",
                "description": "Guided Louvre visit",
                "estimated_duration_hours": 3.0,
                "estimated_cost": 120.0,
                "transport_suggestion": "Metro Line 1",
            },
            "afternoon": {
                "activity": "Seine River Cruise",
                "location": "Pont de Bir-Hakeim",
                "description": "Afternoon boat cruise",
                "estimated_duration_hours": 2.0,
                "estimated_cost": 80.0,
            },
            "evening": {
                "activity": "Dinner at Montmartre",
                "location": "Montmartre",
                "description": "Classic French dinner",
                "estimated_duration_hours": 3.0,
                "estimated_cost": 200.0,
            },
            "daily_estimated_cost": 400.0,
        },
        {
            "day_number": 2,
            "date": "2025-07-02",
            "morning": {
                "activity": "Musee d'Orsay",
                "location": "Left Bank",
                "description": "Impressionist art",
                "estimated_duration_hours": 2.5,
                "estimated_cost": 100.0,
            },
            "afternoon": {
                "activity": "Latin Quarter Walking Tour",
                "location": "Latin Quarter",
                "description": "Historic walk",
                "estimated_duration_hours": 3.0,
                "estimated_cost": 40.0,
            },
            "evening": {
                "activity": "Eiffel Tower Night Illumination",
                "location": "Champ de Mars",
                "description": "Tower views",
                "estimated_duration_hours": 2.5,
                "estimated_cost": 160.0,
            },
            "daily_estimated_cost": 300.0,
        },
        {
            "day_number": 3,
            "date": "2025-07-03",
            "morning": {
                "activity": "Palace of Versailles Half-Day Trip",
                "location": "Versailles",
                "description": "Historic palace tour",
                "estimated_duration_hours": 4.0,
                "estimated_cost": 200.0,
            },
            "afternoon": {
                "activity": "Shopping at Le Marais",
                "location": "Le Marais",
                "description": "Boutique shopping",
                "estimated_duration_hours": 2.5,
                "estimated_cost": 50.0,
            },
            "evening": {
                "activity": "Farewell Wine Tasting & Dinner",
                "location": "Bastille",
                "description": "Wine tasting dinner",
                "estimated_duration_hours": 3.0,
                "estimated_cost": 250.0,
            },
            "daily_estimated_cost": 500.0,
        },
    ],
    "locked_activity_ids": ["Louvre Museum Tour", "Palace of Versailles Half-Day Trip"],
    "modification_type": "replace_activity",
    "modification_details": "Replace Day 2 afternoon walking tour with an authentic French cooking class.",
}


def test_modify_itinerary_success(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_modification_service: MagicMock,
) -> None:
    """Verify POST /ai/modify-itinerary returns 200 with updated itinerary."""
    response = client.post(
        "/ai/modify-itinerary",
        headers=auth_headers,
        json=VALID_MODIFICATION_PAYLOAD,
    )
    assert response.status_code == 200
    mock_modification_service.modify.assert_called_once()
    data = response.json()
    assert data["trip_id"] == "trip-001"
    assert "modified_itinerary" in data


def test_modify_missing_auth(client: TestClient) -> None:
    """Verify unauthenticated modification request returns 401."""
    response = client.post(
        "/ai/modify-itinerary",
        json=VALID_MODIFICATION_PAYLOAD,
    )
    assert response.status_code == 401
    data = response.json()
    assert data["error"]["code"] == "UNAUTHORIZED"


def test_modify_response_has_changes(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_modification_service: MagicMock,
) -> None:
    """Verify response includes a changes_made list detailing modifications."""
    response = client.post(
        "/ai/modify-itinerary",
        headers=auth_headers,
        json=VALID_MODIFICATION_PAYLOAD,
    )
    assert response.status_code == 200
    data = response.json()
    assert "changes_made" in data
    assert len(data["changes_made"]) >= 1

    change = data["changes_made"][0]
    assert "day_number" in change
    assert "time_slot" in change
    assert "new_activity" in change
    assert "reason" in change


def test_modify_preserves_locked_activities(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_modification_service: MagicMock,
) -> None:
    """Verify response lists preserved locked activities as requested."""
    response = client.post(
        "/ai/modify-itinerary",
        headers=auth_headers,
        json=VALID_MODIFICATION_PAYLOAD,
    )
    assert response.status_code == 200
    data = response.json()
    assert "preserved_locked_activities" in data
    preserved = data["preserved_locked_activities"]
    for locked in VALID_MODIFICATION_PAYLOAD["locked_activity_ids"]:
        assert locked in preserved


def test_modify_empty_itinerary(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify empty current_itinerary list returns 422 Unprocessable Entity."""
    payload = dict(VALID_MODIFICATION_PAYLOAD)
    payload["current_itinerary"] = []  # Empty itinerary
    response = client.post(
        "/ai/modify-itinerary",
        headers=auth_headers,
        json=payload,
    )
    assert response.status_code == 422
    data = response.json()
    assert data["error"]["code"] == "INVALID_REQUEST"
