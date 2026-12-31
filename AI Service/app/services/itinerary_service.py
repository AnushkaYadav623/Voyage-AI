"""Service module for AI-assisted itinerary generation and financial validation."""

from datetime import datetime, timezone
import logging

from app.prompts.itinerary_prompts import (
    ITINERARY_SYSTEM_INSTRUCTION,
    build_itinerary_prompt,
)
from app.schemas.itinerary import (
    AccommodationSuggestion,
    BudgetSummary,
    GeminiItinerary,
    ItineraryDay,
    ItineraryGenerationRequest,
    ItineraryGenerationResponse,
    TimeSlotActivity,
)
from app.services.gemini_service import GeminiService
from app.utils.calculations import (
    build_budget_summary,
    recalculate_daily_cost,
)
from app.utils.validators import validate_itinerary_day_count

logger = logging.getLogger("tripsync-ai.itinerary-service")

ITINERARY_DISCLAIMER = (
    "All activity schedules, transit routes, and estimated expenses are heuristic projections "
    "intended for itinerary planning. Local admission fees, operational schedules, and rates are "
    "subject to seasonal variation and independent operator terms."
)


class ItineraryService:
    """Coordinates day-by-day itinerary generation, daily cost recalculation, and budget summarization."""

    def __init__(self, gemini_service: GeminiService) -> None:
        """Initialize with Gemini client service.

        Args:
            gemini_service: Injected Gemini AI service.
        """
        self.gemini_service = gemini_service

    def generate(
        self, request: ItineraryGenerationRequest, request_id: str
    ) -> ItineraryGenerationResponse:
        """Generate a complete day-by-day itinerary with verified day count and financial summary.

        Args:
            request: Validated itinerary generation request payload.
            request_id: Unique request correlation ID.

        Returns:
            ItineraryGenerationResponse containing day schedules and budget breakdown.
        """
        logger.info(
            "Generating %d-day itinerary for destination '%s, %s' (request_id=%s)",
            request.duration_days,
            request.destination,
            request.country,
            request_id,
        )

        prompt = build_itinerary_prompt(request)
        gemini_result: GeminiItinerary = self.gemini_service.generate_structured(
            prompt=prompt,
            response_schema=GeminiItinerary,
            system_instruction=ITINERARY_SYSTEM_INSTRUCTION,
        )

        # Domain Validation: Ensure generated days match requested duration
        validate_itinerary_day_count(gemini_result.days, request.duration_days)

        # Build domain ItineraryDay objects with recalculated daily costs
        processed_days: list[ItineraryDay] = []
        for g_day in gemini_result.days:
            m_slot = TimeSlotActivity(
                activity=g_day.morning.activity,
                location=g_day.morning.location,
                description=g_day.morning.description,
                estimated_duration_hours=g_day.morning.estimated_duration_hours,
                estimated_cost=g_day.morning.estimated_cost,
                transport_suggestion=g_day.morning.transport_suggestion,
                meal_suggestion=g_day.morning.meal_suggestion,
                leisure_suggestion=g_day.morning.leisure_suggestion,
            )
            a_slot = TimeSlotActivity(
                activity=g_day.afternoon.activity,
                location=g_day.afternoon.location,
                description=g_day.afternoon.description,
                estimated_duration_hours=g_day.afternoon.estimated_duration_hours,
                estimated_cost=g_day.afternoon.estimated_cost,
                transport_suggestion=g_day.afternoon.transport_suggestion,
                meal_suggestion=g_day.afternoon.meal_suggestion,
                leisure_suggestion=g_day.afternoon.leisure_suggestion,
            )
            e_slot = TimeSlotActivity(
                activity=g_day.evening.activity,
                location=g_day.evening.location,
                description=g_day.evening.description,
                estimated_duration_hours=g_day.evening.estimated_duration_hours,
                estimated_cost=g_day.evening.estimated_cost,
                transport_suggestion=g_day.evening.transport_suggestion,
                meal_suggestion=g_day.evening.meal_suggestion,
                leisure_suggestion=g_day.evening.leisure_suggestion,
            )

            # Deterministically recalculate daily cost from slots
            daily_cost = recalculate_daily_cost(
                morning_cost=m_slot.estimated_cost,
                afternoon_cost=a_slot.estimated_cost,
                evening_cost=e_slot.estimated_cost,
            )

            processed_days.append(
                ItineraryDay(
                    day_number=g_day.day_number,
                    date=g_day.date,
                    morning=m_slot,
                    afternoon=a_slot,
                    evening=e_slot,
                    daily_estimated_cost=daily_cost,
                    notes=g_day.notes,
                )
            )

        # Build accommodation suggestions
        processed_accommodations: list[AccommodationSuggestion] = [
            AccommodationSuggestion(
                type=acc.type,
                description=acc.description,
                estimated_nightly_cost=acc.estimated_nightly_cost,
                notes=acc.notes,
            )
            for acc in gemini_result.accommodation_suggestions
        ]

        # Deterministically compile budget summary
        budget_summary_data = build_budget_summary(
            days=processed_days,
            accommodation_suggestions=processed_accommodations,
            num_travelers=request.num_travelers,
            min_budget=request.min_budget,
            max_budget=request.max_budget,
        )
        budget_summary_obj = BudgetSummary(**budget_summary_data)

        now_iso = datetime.now(timezone.utc).isoformat()

        return ItineraryGenerationResponse(
            request_id=request_id,
            trip_id=request.trip_id,
            destination=request.destination,
            country=request.country,
            duration_days=request.duration_days,
            days=processed_days,
            accommodation_suggestions=processed_accommodations,
            budget_summary=budget_summary_obj,
            planning_notes=gemini_result.planning_notes,
            assumptions=gemini_result.assumptions,
            disclaimer=ITINERARY_DISCLAIMER,
            generated_at=now_iso,
        )
