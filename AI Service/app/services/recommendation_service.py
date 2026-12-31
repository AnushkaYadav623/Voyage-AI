"""Service module for destination recommendations and feasibility scoring."""

from datetime import datetime, timezone
import logging

from app.prompts.recommendation_prompts import (
    RECOMMENDATION_SYSTEM_INSTRUCTION,
    build_recommendation_prompt,
)
from app.schemas.recommendations import (
    DestinationRecommendation,
    DestinationRecommendationRequest,
    DestinationRecommendationResponse,
    GeminiDestinationRecommendation,
)
from app.services.gemini_service import GeminiService
from app.utils.calculations import (
    calculate_per_person_cost,
    calculate_suitability_label,
)

logger = logging.getLogger("tripsync-ai.recommendation-service")

ESTIMATES_DISCLAIMER = (
    "All financial figures and cost projections are heuristic estimates based on seasonal averages "
    "and general market rates. They do not represent live real-time bookings or guaranteed prices. "
    "Actual costs may fluctuate based on availability, exchange rates, and booking timing."
)


class RecommendationService:
    """Coordinates AI destination scouting, heuristic score labeling, and per-person cost calculations."""

    def __init__(self, gemini_service: GeminiService) -> None:
        """Initialize with Gemini client service.

        Args:
            gemini_service: Injected Gemini AI service.
        """
        self.gemini_service = gemini_service

    def recommend(
        self, request: DestinationRecommendationRequest, request_id: str
    ) -> DestinationRecommendationResponse:
        """Generate tailored destination recommendations for a travel group.

        Args:
            request: Validated destination recommendation request payload.
            request_id: Unique request correlation ID.

        Returns:
            DestinationRecommendationResponse containing 3-5 enriched recommendations.
        """
        logger.info(
            "Generating destination recommendations for trip_id=%s, group_size=%d (request_id=%s)",
            request.trip_id,
            request.group_size,
            request_id,
        )

        prompt = build_recommendation_prompt(request)
        gemini_result: GeminiDestinationRecommendation = self.gemini_service.generate_structured(
            prompt=prompt,
            response_schema=GeminiDestinationRecommendation,
            system_instruction=RECOMMENDATION_SYSTEM_INSTRUCTION,
        )

        enriched_recommendations: list[DestinationRecommendation] = []

        for dest in gemini_result.recommendations:
            # Deterministically recalculate per-person cost
            per_person = calculate_per_person_cost(
                total=dest.estimated_total_cost,
                group_size=request.group_size,
            )

            # Deterministically compute suitability label
            suitability_label = calculate_suitability_label(dest.suitability_score)

            enriched_recommendations.append(
                DestinationRecommendation(
                    name=dest.name,
                    country=dest.country,
                    description=dest.description,
                    suitability_score=dest.suitability_score,
                    suitability_label=suitability_label,
                    estimated_total_cost=dest.estimated_total_cost,
                    estimated_per_person_cost=per_person,
                    budget_compatibility=dest.budget_compatibility,
                    preference_match_details=dest.preference_match_details,
                    main_attractions=dest.main_attractions,
                    advantages=dest.advantages,
                    disadvantages=dest.disadvantages,
                    reasons=dest.reasons,
                    assumptions=dest.assumptions,
                )
            )

        now_iso = datetime.now(timezone.utc).isoformat()

        return DestinationRecommendationResponse(
            request_id=request_id,
            trip_id=request.trip_id,
            recommendations=enriched_recommendations,
            group_size=request.group_size,
            currency=request.currency,
            disclaimer=ESTIMATES_DISCLAIMER,
            generated_at=now_iso,
        )
