"""End-to-end live integration tests against Google Gemini API.

These tests execute live calls to Google Gemini and require a valid GEMINI_API_KEY.
They are automatically skipped when GEMINI_API_KEY is not set or set to placeholder.
"""

import os
import pytest
from fastapi.testclient import TestClient

from app.main import app

LIVE_GEMINI_SKIP = pytest.mark.skipif(
    not os.environ.get("GEMINI_API_KEY")
    or os.environ.get("GEMINI_API_KEY") == "test-key-not-real",
    reason="GEMINI_API_KEY not configured for live integration tests",
)

INTERNAL_KEY = os.environ.get("INTERNAL_API_KEY", "test-internal-key")
AUTH_HEADERS = {"X-Internal-API-Key": INTERNAL_KEY}


@pytest.fixture
def live_client() -> TestClient:
    """Test client using unmocked real services."""
    return TestClient(app)


@LIVE_GEMINI_SKIP
def test_live_analyze_preferences(live_client: TestClient) -> None:
    """Live smoke test for /ai/analyze-preferences with Gemini."""
    payload = {
        "trip_id": "live-trip-001",
        "group_size": 2,
        "currency": "USD",
        "departure_location": "New York",
        "members": [
            {
                "member_id": "member-1",
                "min_budget": 500,
                "max_budget": 1500,
                "interests": ["culture", "museums"],
                "activities_liked": ["walking tours"],
            },
            {
                "member_id": "member-2",
                "min_budget": 700,
                "max_budget": 1800,
                "interests": ["food", "sightseeing"],
                "activities_liked": ["dining"],
            },
        ],
    }
    response = live_client.post(
        "/ai/analyze-preferences",
        headers=AUTH_HEADERS,
        json=payload,
    )
    assert response.status_code == 200
    data = response.json()
    assert data["trip_id"] == "live-trip-001"
    assert "group_summary" in data
    assert "feasibility" in data


@LIVE_GEMINI_SKIP
def test_live_recommend_destinations(live_client: TestClient) -> None:
    """Live smoke test for /ai/recommend-destinations with Gemini."""
    payload = {
        "trip_id": "live-trip-002",
        "group_size": 2,
        "currency": "USD",
        "departure_location": "London",
        "duration_days": 4,
        "min_budget": 800,
        "max_budget": 2000,
        "interests": ["history", "food"],
        "activities": ["sightseeing"],
    }
    response = live_client.post(
        "/ai/recommend-destinations",
        headers=AUTH_HEADERS,
        json=payload,
    )
    assert response.status_code == 200
    data = response.json()
    assert data["trip_id"] == "live-trip-002"
    assert len(data["recommendations"]) >= 1


@LIVE_GEMINI_SKIP
def test_live_generate_itinerary(live_client: TestClient) -> None:
    """Live smoke test for /ai/generate-itinerary with Gemini."""
    payload = {
        "trip_id": "live-trip-003",
        "destination": "Rome",
        "country": "Italy",
        "start_date": "2025-08-01",
        "end_date": "2025-08-02",
        "duration_days": 2,
        "num_travelers": 2,
        "currency": "EUR",
        "min_budget": 800,
        "max_budget": 2000,
        "interests": ["history", "food"],
        "activities": ["colosseum", "pasta making"],
    }
    response = live_client.post(
        "/ai/generate-itinerary",
        headers=AUTH_HEADERS,
        json=payload,
    )
    assert response.status_code == 200
    data = response.json()
    assert data["trip_id"] == "live-trip-003"
    assert len(data["days"]) == 2
    assert "budget_summary" in data


@LIVE_GEMINI_SKIP
def test_live_resolve_conflicts(live_client: TestClient) -> None:
    """Live smoke test for /ai/resolve-conflicts with Gemini."""
    payload = {
        "trip_id": "live-trip-004",
        "group_size": 2,
        "currency": "USD",
        "conflicts": [
            {
                "conflict_id": "live-c1",
                "category": "activities",
                "description": "One wants high-intensity hiking, another prefers city relaxation",
                "members": [
                    {"member_id": "m1", "preference": "Strenuous mountain trek"},
                    {"member_id": "m2", "preference": "Leisurely cafe hopping"},
                ],
                "severity": "medium",
            }
        ],
    }
    response = live_client.post(
        "/ai/resolve-conflicts",
        headers=AUTH_HEADERS,
        json=payload,
    )
    assert response.status_code == 200
    data = response.json()
    assert data["trip_id"] == "live-trip-004"
    assert len(data["resolutions"]) >= 1
    assert "disclaimer" in data


@LIVE_GEMINI_SKIP
def test_live_optimize_budget(live_client: TestClient) -> None:
    """Live smoke test for /ai/optimize-budget with Gemini."""
    payload = {
        "trip_id": "live-trip-005",
        "group_size": 2,
        "currency": "USD",
        "trip_duration_days": 3,
        "destination": "Prague",
        "total_budget": 2000,
        "member_budgets": [
            {"member_id": "m1", "min_budget": 500, "max_budget": 1200},
            {"member_id": "m2", "min_budget": 600, "max_budget": 1000},
        ],
        "expenses": [
            {"category": "accommodation", "estimated_cost": 900},
            {"category": "dining", "estimated_cost": 600},
            {"category": "activities", "estimated_cost": 400},
        ],
    }
    response = live_client.post(
        "/ai/optimize-budget",
        headers=AUTH_HEADERS,
        json=payload,
    )
    assert response.status_code == 200
    data = response.json()
    assert data["trip_id"] == "live-trip-005"
    assert "optimization" in data


@LIVE_GEMINI_SKIP
def test_live_modify_itinerary(live_client: TestClient) -> None:
    """Live smoke test for /ai/modify-itinerary with Gemini."""
    payload = {
        "trip_id": "live-trip-006",
        "destination": "Rome",
        "country": "Italy",
        "duration_days": 1,
        "start_date": "2025-08-01",
        "end_date": "2025-08-01",
        "num_travelers": 2,
        "currency": "EUR",
        "current_itinerary": [
            {
                "day_number": 1,
                "date": "2025-08-01",
                "morning": {
                    "activity": "Colosseum Tour",
                    "location": "Piazza del Colosseo",
                    "description": "Ancient amphitheater",
                    "estimated_duration_hours": 3.0,
                    "estimated_cost": 80.0,
                },
                "afternoon": {
                    "activity": "Roman Forum Walk",
                    "location": "Via della Salara Vecchia",
                    "description": "Ruins walk",
                    "estimated_duration_hours": 2.5,
                    "estimated_cost": 30.0,
                },
                "evening": {
                    "activity": "Trastevere Dinner",
                    "location": "Trastevere",
                    "description": "Roman pasta dinner",
                    "estimated_duration_hours": 3.0,
                    "estimated_cost": 100.0,
                },
                "daily_estimated_cost": 210.0,
            }
        ],
        "locked_activity_ids": ["Colosseum Tour"],
        "modification_type": "replace_activity",
        "modification_details": "Change afternoon Roman Forum Walk to a Gelato Tasting and Cooking Class.",
    }
    response = live_client.post(
        "/ai/modify-itinerary",
        headers=AUTH_HEADERS,
        json=payload,
    )
    assert response.status_code == 200
    data = response.json()
    assert data["trip_id"] == "live-trip-006"
    assert "modified_itinerary" in data
    assert "changes_made" in data


def test_recommendation_contract(client: TestClient, auth_headers: dict[str, str], mock_recommendation_service) -> None:
    payload = {
        "trip_id": "42",
        "group_size": 2,
        "currency": "INR",
        "departure_location": "Not specified",
        "start_date": "2026-07-01",
        "end_date": "2026-07-03",
        "duration_days": 3,
        "min_budget": 1000,
        "max_budget": 3000,
        "interests": ["culture"],
        "preferred_environments": [],
        "member_preferences": [],
        "activities": [],
        "accommodation_preference": "hotel",
        "transport_preference": "rail",
        "constraints": [],
    }

    response = client.post("/ai/recommend-destinations", headers=auth_headers, json=payload)

    assert response.status_code == 200
    data = response.json()
    assert set(data) == {
        "request_id", "trip_id", "recommendations", "group_size", "currency", "disclaimer", "generated_at"
    }
    assert set(data["recommendations"][0]) == {
        "name", "country", "description", "suitability_score", "suitability_label",
        "estimated_total_cost", "estimated_per_person_cost", "budget_compatibility",
        "preference_match_details", "main_attractions", "advantages", "disadvantages", "reasons", "assumptions",
    }
    request = mock_recommendation_service.recommend.call_args.kwargs["request"]
    assert request.model_dump(mode="json") == payload


def test_itinerary_contract(client: TestClient, auth_headers: dict[str, str], mock_itinerary_service) -> None:
    payload = {
        "trip_id": "42",
        "destination": "Kyoto",
        "country": "Japan",
        "start_date": "2026-07-01",
        "end_date": "2026-07-02",
        "duration_days": 2,
        "num_travelers": 2,
        "currency": "INR",
        "min_budget": 1000,
        "max_budget": 3000,
        "interests": ["culture"],
        "activities": [],
        "food_preferences": [],
        "dietary_restrictions": [],
        "accommodation_preference": None,
        "transport_preference": None,
        "constraints": [],
    }

    response = client.post("/ai/generate-itinerary", headers=auth_headers, json=payload)

    assert response.status_code == 200
    data = response.json()
    assert set(data) == {
        "request_id", "trip_id", "destination", "country", "duration_days", "days",
        "accommodation_suggestions", "budget_summary", "planning_notes", "assumptions",
        "disclaimer", "generated_at",
    }
    assert set(data["days"][0]) == {
        "day_number", "date", "morning", "afternoon", "evening", "daily_estimated_cost", "notes"
    }
    assert set(data["days"][0]["morning"]) == {
        "activity", "location", "description", "estimated_duration_hours", "estimated_cost",
        "transport_suggestion", "meal_suggestion", "leisure_suggestion",
    }
    request = mock_itinerary_service.generate.call_args.kwargs["request"]
    assert request.model_dump(mode="json") == payload


def test_conflict_contract(client: TestClient, auth_headers: dict[str, str], mock_conflict_service) -> None:
    payload = {
        "trip_id": "42",
        "group_size": 2,
        "currency": "INR",
        "conflicts": [
            {
                "conflict_id": "budget-42",
                "category": "budget",
                "description": "Member budget ranges do not overlap.",
                "members": [
                    {"member_id": "1", "preference": "Budget range: 100 to 200 INR", "details": "A"},
                    {"member_id": "2", "preference": "Budget range: 500 to 700 INR", "details": "B"},
                ],
                "severity": "high",
            }
        ],
        "group_preferences_summary": "2 trip members submitted preferences.",
        "constraints": [],
    }

    response = client.post("/ai/resolve-conflicts", headers=auth_headers, json=payload)

    assert response.status_code == 200
    data = response.json()
    assert set(data) == {
        "request_id", "trip_id", "resolutions", "general_recommendations", "disclaimer", "generated_at"
    }
    assert set(data["resolutions"][0]) == {
        "conflict_id", "category", "analysis", "underlying_reason", "alternatives",
        "suggested_fair_solution", "reasoning",
    }
    request = mock_conflict_service.resolve.call_args.kwargs["request"]
    assert request.model_dump(mode="json") == payload


def test_modification_contract(
    client: TestClient, auth_headers: dict[str, str], mock_modification_service
) -> None:
    payload = {
        "trip_id": "42",
        "destination": "Kyoto",
        "country": "Japan",
        "duration_days": 1,
        "start_date": "2026-07-01",
        "end_date": "2026-07-01",
        "num_travelers": 2,
        "currency": "INR",
        "current_itinerary": [
            {
                "day_number": 1,
                "date": "2026-07-01",
                "morning": {
                    "activity": "Temple visit",
                    "location": "Kyoto",
                    "description": "Visit a temple",
                    "estimated_duration_hours": 2,
                    "estimated_cost": 100,
                    "transport_suggestion": None,
                    "meal_suggestion": None,
                    "leisure_suggestion": None,
                },
                "afternoon": {
                    "activity": "Market",
                    "location": "Kyoto",
                    "description": "Explore a market",
                    "estimated_duration_hours": 2,
                    "estimated_cost": 50,
                    "transport_suggestion": None,
                    "meal_suggestion": None,
                    "leisure_suggestion": None,
                },
                "evening": {
                    "activity": "Dinner",
                    "location": "Kyoto",
                    "description": "Local dinner",
                    "estimated_duration_hours": 2,
                    "estimated_cost": 80,
                    "transport_suggestion": None,
                    "meal_suggestion": None,
                    "leisure_suggestion": None,
                },
                "daily_estimated_cost": 230,
                "notes": None,
            }
        ],
        "locked_activity_ids": [],
        "modification_type": "replace_activity",
        "modification_details": "Replace the afternoon activity.",
        "budget_min": 200,
        "budget_max": 500,
        "preferences": [],
    }

    response = client.post("/ai/modify-itinerary", headers=auth_headers, json=payload)

    assert response.status_code == 200
    data = response.json()
    assert set(data) == {
        "request_id", "trip_id", "modified_itinerary", "changes_made", "budget_summary",
        "new_conflicts", "preserved_locked_activities", "disclaimer", "assumptions", "generated_at",
    }
    request = mock_modification_service.modify.call_args.kwargs["request"]
    assert request.model_dump(mode="json") == payload


def test_contract_rejects_invalid_internal_api_key(client: TestClient) -> None:
    response = client.post(
        "/ai/recommend-destinations",
        headers={"X-Internal-API-Key": "invalid-contract-test-key"},
        json={
            "trip_id": "42",
            "departure_location": "Not specified",
            "min_budget": 0,
            "max_budget": 0,
        },
    )

    assert response.status_code == 403
    assert response.json()["error"]["code"] == "FORBIDDEN"
