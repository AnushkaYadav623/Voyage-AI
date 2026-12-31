"""Tests for the service health check endpoint."""

from fastapi.testclient import TestClient


def test_health_returns_200(client: TestClient) -> None:
    """Verify GET /health returns HTTP 200 and 'healthy' status."""
    response = client.get("/health")
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "healthy"


def test_health_no_auth_required(client: TestClient) -> None:
    """Verify GET /health works without providing an X-Internal-API-Key header."""
    response = client.get("/health")
    assert response.status_code == 200


def test_health_response_structure(client: TestClient) -> None:
    """Verify GET /health contains all required HealthResponse schema fields."""
    response = client.get("/health")
    assert response.status_code == 200
    data = response.json()

    # All required HealthResponse fields must be present and non-empty
    assert "status" in data
    assert "service" in data
    assert "version" in data
    assert "timestamp" in data

    assert data["status"] == "healthy"
    assert isinstance(data["service"], str) and len(data["service"]) > 0
    assert isinstance(data["version"], str) and len(data["version"]) > 0
    assert isinstance(data["timestamp"], str) and len(data["timestamp"]) > 0
