"""Configuration settings for the TripSync AI service."""

from functools import lru_cache
from pydantic import Field, SecretStr
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Application settings loaded from environment variables and .env file."""

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=True,
    )

    # Gemini API
    GEMINI_API_KEY: SecretStr = Field(..., description="Google Gemini API key")
    GEMINI_MODEL: str = Field(
        default="gemini-3.5-flash-lite",
        description="Gemini model identifier",
    )
    GEMINI_TIMEOUT_MS: int = Field(
        default=60000,
        ge=1000,
        description="Request timeout in ms",
    )
    GEMINI_MAX_RETRIES: int = Field(
        default=3,
        ge=0,
        le=10,
        description="Max retry attempts",
    )
    GEMINI_TEMPERATURE: float = Field(
        default=0.7,
        ge=0.0,
        le=2.0,
        description="Default temperature",
    )

    # Security
    INTERNAL_API_KEY: SecretStr = Field(
        ...,
        description="Shared service-to-service API key",
    )

    # Application
    ENVIRONMENT: str = Field(default="development")
    LOG_LEVEL: str = Field(default="INFO")
    MAX_REQUEST_SIZE_MB: int = Field(default=5, ge=1)
    SERVICE_NAME: str = Field(default="tripsync-ai")
    SERVICE_VERSION: str = Field(default="1.0.0")


@lru_cache
def get_settings() -> Settings:
    """Return a cached instance of application settings."""
    return Settings()
