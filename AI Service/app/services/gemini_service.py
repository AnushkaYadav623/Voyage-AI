"""Google Gemini API service for structured AI generation."""

import json
import logging
from typing import TypeVar
from pydantic import BaseModel, ValidationError

from google import genai
from google.genai import types
from google.genai.errors import APIError

from app.core.config import Settings
from app.core.exceptions import (
    GeminiAPIError,
    GeminiRateLimitError,
    GeminiTimeoutError,
    InvalidAIResponseError,
)

logger = logging.getLogger("tripsync-ai.gemini")

T = TypeVar("T", bound=BaseModel)


class GeminiService:
    """Encapsulates interaction with the Google Gemini API using structured outputs."""

    def __init__(self, settings: Settings) -> None:
        """Initialize the Gemini client with timeouts and retry options.

        Args:
            settings: Application settings containing API credentials and parameters.
        """
        http_opts = types.HttpOptions(
            timeout=settings.GEMINI_TIMEOUT_MS,
            retry_options=types.HttpRetryOptions(
                initial_delay=1.0,
                attempts=settings.GEMINI_MAX_RETRIES,
                http_status_codes=[408, 429, 500, 502, 503, 504],
            ),
        )
        self.client = genai.Client(
            api_key=settings.GEMINI_API_KEY.get_secret_value(),
            http_options=http_opts,
        )
        self.model = settings.GEMINI_MODEL
        self.default_temperature = settings.GEMINI_TEMPERATURE

    def generate_structured(
        self,
        prompt: str,
        response_schema: type[T],
        system_instruction: str,
        temperature: float | None = None,
    ) -> T:
        """Generate structured JSON output from Gemini, validated against response_schema.

        Args:
            prompt: User prompt containing context and detailed instructions.
            response_schema: Pydantic model class to constrain and validate the output.
            system_instruction: Guiding system persona and strict rules.
            temperature: Sampling temperature override; uses default if omitted.

        Returns:
            An instance of response_schema populated with Gemini's response.

        Raises:
            GeminiRateLimitError: If API rate limits or quotas are exceeded.
            GeminiTimeoutError: If request exceeds configured timeout threshold.
            GeminiAPIError: If an upstream error is returned by the Gemini API.
            InvalidAIResponseError: If response fails schema validation or JSON decoding.
        """
        config = types.GenerateContentConfig(
            system_instruction=system_instruction,
            temperature=temperature if temperature is not None else self.default_temperature,
            response_mime_type="application/json",
            response_schema=response_schema,
        )

        try:
            logger.debug(
                "Calling Gemini model %s with schema %s",
                self.model,
                response_schema.__name__,
            )
            response = self.client.models.generate_content(
                model=self.model,
                contents=prompt,
                config=config,
            )
        except APIError as exc:
            err_msg = str(exc)
            status_code = getattr(exc, "code", None) or getattr(exc, "status_code", None)
            logger.error("Gemini API error (status=%s): %s", status_code, err_msg)

            if status_code == 429 or "RESOURCE_EXHAUSTED" in err_msg or "rate limit" in err_msg.lower() or "quota" in err_msg.lower():
                raise GeminiRateLimitError(
                    message=f"Gemini API rate limit exceeded: {err_msg}"
                ) from exc
            if status_code in (408, 504) or "DEADLINE_EXCEEDED" in err_msg or "timeout" in err_msg.lower() or "timed out" in err_msg.lower():
                raise GeminiTimeoutError(
                    message=f"Gemini API request timed out: {err_msg}"
                ) from exc

            raise GeminiAPIError(
                message=f"Gemini API error ({status_code}): {err_msg}"
            ) from exc
        except TimeoutError as exc:
            logger.error("Gemini network timeout: %s", exc)
            raise GeminiTimeoutError(
                message=f"Gemini API request timed out: {exc}"
            ) from exc
        except Exception as exc:
            err_msg = str(exc)
            logger.error("Unexpected Gemini error: %s", err_msg)
            if "429" in err_msg or "RESOURCE_EXHAUSTED" in err_msg or "rate limit" in err_msg.lower() or "quota" in err_msg.lower():
                raise GeminiRateLimitError(
                    message=f"Gemini API rate limit exceeded: {err_msg}"
                ) from exc
            if "timeout" in err_msg.lower() or "timed out" in err_msg.lower() or "DEADLINE_EXCEEDED" in err_msg:
                raise GeminiTimeoutError(
                    message=f"Gemini API request timed out: {err_msg}"
                ) from exc
            raise GeminiAPIError(
                message=f"Failed to communicate with Gemini API: {err_msg}"
            ) from exc

        # First attempt: Check SDK parsed result
        if response.parsed is not None:
            if isinstance(response.parsed, response_schema):
                return response.parsed
            try:
                if isinstance(response.parsed, dict):
                    return response_schema.model_validate(response.parsed)
                return response_schema.model_validate(response.parsed)
            except (ValidationError, TypeError) as val_err:
                logger.warning(
                    "response.parsed could not be directly validated into %s: %s. Attempting fallback parse.",
                    response_schema.__name__,
                    val_err,
                )

        # Fallback attempt: Parse raw text
        raw_text = getattr(response, "text", None)
        if not raw_text:
            logger.error("Gemini returned response without text or parsed payload")
            raise InvalidAIResponseError(
                message="Gemini returned an empty or unparseable response"
            )

        cleaned_text = raw_text.strip()
        if cleaned_text.startswith("```"):
            lines = cleaned_text.splitlines()
            if lines[0].startswith("```"):
                lines = lines[1:]
            if lines and lines[-1].strip() == "```":
                lines = lines[:-1]
            cleaned_text = "\n".join(lines).strip()

        try:
            return response_schema.model_validate_json(cleaned_text)
        except (json.JSONDecodeError, ValidationError) as val_err:
            logger.error(
                "Fallback parse failed for %s. Raw text snippet: %.200s. Error: %s",
                response_schema.__name__,
                cleaned_text,
                val_err,
            )
            raise InvalidAIResponseError(
                message=f"Failed to parse Gemini response into {response_schema.__name__}: {val_err}"
            ) from val_err
