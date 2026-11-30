"""Service module for resolving group travel conflicts through compromise alternatives."""

from datetime import datetime, timezone
import logging

from app.prompts.conflict_prompts import (
    CONFLICT_SYSTEM_INSTRUCTION,
    build_conflict_prompt,
)
from app.schemas.conflicts import (
    AlternativeSolution,
    ConflictResolution,
    ConflictResolutionRequest,
    ConflictResolutionResponse,
    GeminiConflictResolutionResult,
)
from app.services.gemini_service import GeminiService

logger = logging.getLogger("tripsync-ai.conflict-service")

CONFLICT_DISCLAIMER = (
    "These are suggested compromises only. Actual decisions require group voting and agreement. "
    "TripSync does not enforce automated resolutions without explicit member consensus."
)


class ConflictService:
    """Coordinates AI mediation to generate equitable compromise options for travel groups."""

    def __init__(self, gemini_service: GeminiService) -> None:
        """Initialize with Gemini client service.

        Args:
            gemini_service: Injected Gemini AI service.
        """
        self.gemini_service = gemini_service

    def resolve(
        self, request: ConflictResolutionRequest, request_id: str
    ) -> ConflictResolutionResponse:
        """Generate balanced compromise alternatives for identified group conflicts.

        Args:
            request: Validated conflict resolution request payload.
            request_id: Unique request correlation ID.

        Returns:
            ConflictResolutionResponse containing compromise alternatives for group voting.
        """
        logger.info(
            "Mediating %d conflicts for trip_id=%s, group_size=%d (request_id=%s)",
            len(request.conflicts),
            request.trip_id,
            request.group_size,
            request_id,
        )

        prompt = build_conflict_prompt(request)
        gemini_result: GeminiConflictResolutionResult = self.gemini_service.generate_structured(
            prompt=prompt,
            response_schema=GeminiConflictResolutionResult,
            system_instruction=CONFLICT_SYSTEM_INSTRUCTION,
        )

        processed_resolutions: list[ConflictResolution] = []
        for res in gemini_result.resolutions:
            alt_solutions = [
                AlternativeSolution(
                    option_number=alt.option_number,
                    title=alt.title,
                    description=alt.description,
                    advantages=alt.advantages,
                    disadvantages=alt.disadvantages,
                    satisfied_preferences=alt.satisfied_preferences,
                    trade_offs=alt.trade_offs,
                    affected_members=alt.affected_members,
                )
                for alt in res.alternatives
            ]

            processed_resolutions.append(
                ConflictResolution(
                    conflict_id=res.conflict_id,
                    category=res.category,
                    analysis=res.analysis,
                    underlying_reason=res.underlying_reason,
                    alternatives=alt_solutions,
                    suggested_fair_solution=res.suggested_fair_solution,
                    reasoning=res.reasoning,
                )
            )

        now_iso = datetime.now(timezone.utc).isoformat()

        return ConflictResolutionResponse(
            request_id=request_id,
            trip_id=request.trip_id,
            resolutions=processed_resolutions,
            general_recommendations=gemini_result.general_recommendations,
            disclaimer=CONFLICT_DISCLAIMER,
            generated_at=now_iso,
        )
