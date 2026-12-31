"""Tests for the conflict resolution and mediation endpoint."""

from unittest.mock import MagicMock
from fastapi.testclient import TestClient

VALID_CONFLICT_PAYLOAD = {
    "trip_id": "trip-001",
    "group_size": 4,
    "currency": "USD",
    "conflicts": [
        {
            "conflict_id": "conflict-1",
            "category": "destination",
            "description": "Members disagree on destination",
            "members": [
                {"member_id": "user-1", "preference": "Mountains"},
                {"member_id": "user-2", "preference": "Beach"},
            ],
            "severity": "high",
        }
    ],
}


def test_resolve_conflicts_success(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_conflict_service: MagicMock,
) -> None:
    """Verify POST /ai/resolve-conflicts returns 200 with compromise alternatives."""
    response = client.post(
        "/ai/resolve-conflicts",
        headers=auth_headers,
        json=VALID_CONFLICT_PAYLOAD,
    )
    assert response.status_code == 200
    mock_conflict_service.resolve.assert_called_once()
    data = response.json()
    assert data["trip_id"] == "trip-001"
    assert len(data["resolutions"]) >= 1


def test_resolve_missing_auth(client: TestClient) -> None:
    """Verify request without auth header returns 401 Unauthorized."""
    response = client.post(
        "/ai/resolve-conflicts",
        json=VALID_CONFLICT_PAYLOAD,
    )
    assert response.status_code == 401
    data = response.json()
    assert data["error"]["code"] == "UNAUTHORIZED"


def test_resolve_response_has_disclaimer(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_conflict_service: MagicMock,
) -> None:
    """Verify disclaimer explicitly states conflicts are not auto-resolved."""
    response = client.post(
        "/ai/resolve-conflicts",
        headers=auth_headers,
        json=VALID_CONFLICT_PAYLOAD,
    )
    assert response.status_code == 200
    data = response.json()
    assert "disclaimer" in data
    # Disclaimer MUST mention conflicts not auto-resolved
    assert "not auto-resolved" in data["disclaimer"].lower()


def test_resolve_empty_conflicts(
    client: TestClient, auth_headers: dict[str, str]
) -> None:
    """Verify empty conflicts list returns 422 Unprocessable Entity."""
    payload = dict(VALID_CONFLICT_PAYLOAD)
    payload["conflicts"] = []  # min_length=1
    response = client.post(
        "/ai/resolve-conflicts",
        headers=auth_headers,
        json=payload,
    )
    assert response.status_code == 422
    data = response.json()
    assert data["error"]["code"] == "INVALID_REQUEST"


def test_resolve_response_structure(
    client: TestClient,
    auth_headers: dict[str, str],
    mock_conflict_service: MagicMock,
) -> None:
    """Verify complete schema structure of conflict resolution response."""
    response = client.post(
        "/ai/resolve-conflicts",
        headers=auth_headers,
        json=VALID_CONFLICT_PAYLOAD,
    )
    assert response.status_code == 200
    data = response.json()

    assert "request_id" in data
    assert "trip_id" in data
    assert "resolutions" in data
    assert "general_recommendations" in data
    assert "disclaimer" in data
    assert "generated_at" in data

    first_res = data["resolutions"][0]
    assert "conflict_id" in first_res
    assert "category" in first_res
    assert "analysis" in first_res
    assert "underlying_reason" in first_res
    assert "alternatives" in first_res
    assert "suggested_fair_solution" in first_res
    assert "reasoning" in first_res

    assert len(first_res["alternatives"]) >= 1
    first_alt = first_res["alternatives"][0]
    assert "option_number" in first_alt
    assert "title" in first_alt
    assert "description" in first_alt
    assert "advantages" in first_alt
    assert "disadvantages" in first_alt
    assert "satisfied_preferences" in first_alt
    assert "trade_offs" in first_alt
    assert "affected_members" in first_alt
