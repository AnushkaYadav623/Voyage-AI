"""Unit tests for GeminiService error handling and response parsing."""

from unittest.mock import MagicMock, patch
import pytest
from pydantic import BaseModel, Field

from app.core.config import Settings
from app.core.exceptions import (
    GeminiAPIError,
    GeminiRateLimitError,
    GeminiTimeoutError,
    InvalidAIResponseError,
)
from app.services.gemini_service import GeminiService


class SampleOutput(BaseModel):
    name: str = Field(..., description="Name")
    count: int = Field(..., description="Count")


@pytest.fixture
def test_settings():
    return Settings(
        GEMINI_API_KEY="test-api-key",
        GEMINI_MODEL="gemini-3.5-flash-lite",
        GEMINI_TIMEOUT_MS=5000,
        GEMINI_MAX_RETRIES=2,
        GEMINI_TEMPERATURE=0.5,
        INTERNAL_API_KEY="test-internal-key",
        ENVIRONMENT="testing",
    )


def test_gemini_model_default_is_flash_lite():
    settings = Settings(
        GEMINI_API_KEY="test-api-key",
        INTERNAL_API_KEY="test-internal-key",
        _env_file=None,
    )

    assert settings.GEMINI_MODEL == "gemini-3.5-flash-lite"


def test_gemini_service_direct_parsed_success(test_settings):
    """Test successful generation using response.parsed directly."""
    service = GeminiService(test_settings)

    mock_response = MagicMock()
    expected = SampleOutput(name="Eiffel Tower", count=42)
    mock_response.parsed = expected

    with patch.object(service.client.models, "generate_content", return_value=mock_response):
        result = service.generate_structured(
            prompt="Test prompt",
            response_schema=SampleOutput,
            system_instruction="Test system",
        )
        assert result == expected
        assert result.name == "Eiffel Tower"
        assert result.count == 42


def test_gemini_service_dict_parsed_success(test_settings):
    """Test successful generation when response.parsed is a raw dictionary."""
    service = GeminiService(test_settings)

    mock_response = MagicMock()
    mock_response.parsed = {"name": "Colosseum", "count": 10}

    with patch.object(service.client.models, "generate_content", return_value=mock_response):
        result = service.generate_structured(
            prompt="Test prompt",
            response_schema=SampleOutput,
            system_instruction="Test system",
        )
        assert result.name == "Colosseum"
        assert result.count == 10


def test_gemini_service_fallback_json_text_success(test_settings):
    """Test fallback parsing from response.text when parsed is None."""
    service = GeminiService(test_settings)

    mock_response = MagicMock()
    mock_response.parsed = None
    mock_response.text = '{"name": "Kyoto Temple", "count": 15}'

    with patch.object(service.client.models, "generate_content", return_value=mock_response):
        result = service.generate_structured(
            prompt="Test prompt",
            response_schema=SampleOutput,
            system_instruction="Test system",
        )
        assert result.name == "Kyoto Temple"
        assert result.count == 15


def test_gemini_service_fallback_markdown_wrapped_json(test_settings):
    """Test fallback parsing when response.text is wrapped in ```json code fences."""
    service = GeminiService(test_settings)

    mock_response = MagicMock()
    mock_response.parsed = None
    mock_response.text = "```json\n{\n  \"name\": \"Swiss Alps\",\n  \"count\": 7\n}\n```"

    with patch.object(service.client.models, "generate_content", return_value=mock_response):
        result = service.generate_structured(
            prompt="Test prompt",
            response_schema=SampleOutput,
            system_instruction="Test system",
        )
        assert result.name == "Swiss Alps"
        assert result.count == 7


def test_gemini_service_empty_response_raises(test_settings):
    """Test that empty response raises InvalidAIResponseError."""
    service = GeminiService(test_settings)

    mock_response = MagicMock()
    mock_response.parsed = None
    mock_response.text = ""

    with patch.object(service.client.models, "generate_content", return_value=mock_response):
        with pytest.raises(InvalidAIResponseError, match="empty or unparseable"):
            service.generate_structured(
                prompt="Test prompt",
                response_schema=SampleOutput,
                system_instruction="Test system",
            )


def test_gemini_service_malformed_json_raises(test_settings):
    """Test that malformed JSON text raises InvalidAIResponseError."""
    service = GeminiService(test_settings)

    mock_response = MagicMock()
    mock_response.parsed = None
    mock_response.text = "This is not JSON at all"

    with patch.object(service.client.models, "generate_content", return_value=mock_response):
        with pytest.raises(InvalidAIResponseError, match="Failed to parse Gemini response"):
            service.generate_structured(
                prompt="Test prompt",
                response_schema=SampleOutput,
                system_instruction="Test system",
            )


def test_gemini_service_rate_limit_error(test_settings):
    """Test that 429 / RESOURCE_EXHAUSTED translates to GeminiRateLimitError."""
    service = GeminiService(test_settings)

    with patch.object(
        service.client.models,
        "generate_content",
        side_effect=Exception("429 RESOURCE_EXHAUSTED: quota exceeded"),
    ):
        with pytest.raises(GeminiRateLimitError, match="rate limit"):
            service.generate_structured(
                prompt="Test prompt",
                response_schema=SampleOutput,
                system_instruction="Test system",
            )


def test_gemini_service_timeout_error(test_settings):
    """Test that timeout errors translate to GeminiTimeoutError."""
    service = GeminiService(test_settings)

    with patch.object(
        service.client.models,
        "generate_content",
        side_effect=TimeoutError("Request deadline exceeded"),
    ):
        with pytest.raises(GeminiTimeoutError, match="timed out"):
            service.generate_structured(
                prompt="Test prompt",
                response_schema=SampleOutput,
                system_instruction="Test system",
            )


def test_gemini_service_generic_api_error(test_settings):
    """Test that unexpected errors translate to GeminiAPIError."""
    service = GeminiService(test_settings)

    with patch.object(
        service.client.models,
        "generate_content",
        side_effect=RuntimeError("Internal connection reset"),
    ):
        with pytest.raises(GeminiAPIError, match="Failed to communicate with Gemini API"):
            service.generate_structured(
                prompt="Test prompt",
                response_schema=SampleOutput,
                system_instruction="Test system",
            )
