"""Tests for the budget optimization endpoint."""

from unittest.mock import MagicMock
from fastapi.testclient import TestClient

VALID_BUDGET_PAYLOAD = {
    "trip_id": "trip-001",
    "group_size": 4,
    "currency": "USD",
    "trip_duration_days": 5,
    "destination": "Bali",
    "total_budget": 8000.0,
    "member_budgets": [
        {"member_id": "user-1", "min_budget": 1000.0, "max_budget": 2500.0},
        {"member_id": "user-2", "min_budget": 1500.0, "max_budget": 3000.0},
        {"member_id": "user-3", "min_budget": 800.0, "max_budget": 2000.0},
        {"member_id": "user-4", "min_budget": 1200.0, "max_budget": 2500.0},
    ],
    "expenses": [
        {"category": "accommodation", "estimated_cost": 3000.0},
        {"category": "transportation", "estimated_cost": 2000.0},
        {"category": "food", "estimated_cost": 1500.0},
        {"category": "activities", "estimated_cost": 1000.0},
        {"category": "miscellaneous", "estimated_cost": 500.0},
    ],
}


def test_optimize_budget_success(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_budget_service: MagicMock,
) -> None:
    """Verify POST /ai/optimize-budget returns 200 with optimization breakdown."""
    response = client.post(
        "/ai/optimize-budget",
        headers=auth_headers,
        json=VALID_BUDGET_PAYLOAD,
    )
    assert response.status_code == 200
    mock_budget_service.optimize.assert_called_once()
    data = response.json()
    assert data["trip_id"] == "trip-001"
    assert "optimization" in data


def test_optimize_missing_auth(client: TestClient) -> None:
    """Verify unauthenticated budget request returns 401."""
    response = client.post(
        "/ai/optimize-budget",
        json=VALID_BUDGET_PAYLOAD,
    )
    assert response.status_code == 401
    data = response.json()
    assert data["error"]["code"] == "UNAUTHORIZED"


def test_optimize_response_has_savings(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_budget_service: MagicMock,
) -> None:
    """Verify response includes savings totals and optimization suggestions."""
    response = client.post(
        "/ai/optimize-budget",
        headers=auth_headers,
        json=VALID_BUDGET_PAYLOAD,
    )
    assert response.status_code == 200
    data = response.json()
    opt = data["optimization"]
    assert "total_savings" in opt
    assert opt["total_savings"] > 0
    assert len(opt["suggestions"]) >= 1


def test_optimize_response_financial_correctness(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_budget_service: MagicMock,
) -> None:
    """Verify financial calculation correctness: savings = original - optimized."""
    response = client.post(
        "/ai/optimize-budget",
        headers=auth_headers,
        json=VALID_BUDGET_PAYLOAD,
    )
    assert response.status_code == 200
    data = response.json()
    opt = data["optimization"]

    orig = opt["original_total"]
    optimized = opt["optimized_total"]
    savings = opt["total_savings"]
    assert round(orig - optimized, 2) == round(savings, 2)

    per_person_orig = opt["per_person_original"]
    per_person_opt = opt["per_person_optimized"]
    per_person_savings = opt["per_person_savings"]
    assert round(per_person_orig - per_person_opt, 2) == round(per_person_savings, 2)


def test_optimize_invalid_budget(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify negative budget or member min_budget > max_budget returns 422."""
    payload = dict(VALID_BUDGET_PAYLOAD)
    payload["total_budget"] = -100.0  # ge=0 violated
    response = client.post(
        "/ai/optimize-budget",
        headers=auth_headers,
        json=payload,
    )
    assert response.status_code == 422

    payload_bad_member = dict(VALID_BUDGET_PAYLOAD)
    payload_bad_member["member_budgets"] = [
        {"member_id": "user-1", "min_budget": 5000.0, "max_budget": 2000.0}
    ]
    response = client.post(
        "/ai/optimize-budget",
        headers=auth_headers,
        json=payload_bad_member,
    )
    assert response.status_code == 422
