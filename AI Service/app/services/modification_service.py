"""Service module for itinerary modifications with locked activity preservation."""

from datetime import datetime, timezone
import logging

from app.prompts.modification_prompts import (
    MODIFICATION_SYSTEM_INSTRUCTION,
    build_modification_prompt,
)
from app.schemas.itinerary import (
    AccommodationSuggestion,
    BudgetSummary,
    GeminiItinerary,
    ItineraryDay,
    TimeSlotActivity,
)
from app.schemas.modification import (
    ItineraryModificationRequest,
    ItineraryModificationResponse,
    ModificationChange,
)
from app.services.gemini_service import GeminiService
from app.utils.calculations import (
    build_budget_summary,
    recalculate_daily_cost,
)
from app.utils.validators import (
    validate_itinerary_day_count,
    validate_locked_activities,
)

logger = logging.getLogger("tripsync-ai.modification-service")

MODIFICATION_DISCLAIMER = (
    "The modified itinerary schedule and costs are heuristic projections based on requested alterations. "
    "All locked activities have been preserved exactly as confirmed. Final booking availability remains subject "
    "to third-party providers."
)


class ModificationService:
    """Coordinates targeted itinerary modifications while strictly preserving user-locked activities."""

    def __init__(self, gemini_service: GeminiService) -> None:
        """Initialize with Gemini client service.

        Args:
            gemini_service: Injected Gemini AI service.
        """
        self.gemini_service = gemini_service

    def modify(
        self, request: ItineraryModificationRequest, request_id: str
    ) -> ItineraryModificationResponse:
        """Apply targeted modifications to an existing itinerary while guaranteeing locked activity integrity.

        Args:
            request: Validated itinerary modification request payload.
            request_id: Unique request correlation ID.

        Returns:
            ItineraryModificationResponse containing modified days, diff log, and budget summary.

        Raises:
            ServiceValidationError: If locked activity invariants or day counts are violated.
        """
        logger.info(
            "Modifying itinerary for trip_id=%s, modification_type='%s', locked_count=%d (request_id=%s)",
            request.trip_id,
            request.modification_type,
            len(request.locked_activity_ids),
            request_id,
        )

        # 1. Pre-validation: Verify that all locked activity IDs exist in the current itinerary
        validate_locked_activities(
            original_days=request.current_itinerary,
            modified_days=request.current_itinerary,
            locked_ids=request.locked_activity_ids,
        )

        # 2. Call Gemini for modified itinerary generation
        prompt = build_modification_prompt(request)
        gemini_result: GeminiItinerary = self.gemini_service.generate_structured(
            prompt=prompt,
            response_schema=GeminiItinerary,
            system_instruction=MODIFICATION_SYSTEM_INSTRUCTION,
        )

        # 3. Domain Validation: Validate generated day count matches requested duration
        validate_itinerary_day_count(gemini_result.days, request.duration_days)

        # 4. Build domain ItineraryDay objects with recalculated daily costs
        modified_days: list[ItineraryDay] = []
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

            daily_cost = recalculate_daily_cost(
                morning_cost=m_slot.estimated_cost,
                afternoon_cost=a_slot.estimated_cost,
                evening_cost=e_slot.estimated_cost,
            )

            modified_days.append(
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

        # 5. Post-validation: Ensure ALL locked activities were strictly preserved
        preserved_locked_activities = validate_locked_activities(
            original_days=request.current_itinerary,
            modified_days=modified_days,
            locked_ids=request.locked_activity_ids,
        )

        # 6. Build changes_made by comparing original vs modified days
        orig_day_map = {d.day_number: d for d in request.current_itinerary}
        changes_made: list[ModificationChange] = []

        for mod_day in modified_days:
            orig_day = orig_day_map.get(mod_day.day_number)
            for slot_name in ("morning", "afternoon", "evening"):
                mod_slot: TimeSlotActivity = getattr(mod_day, slot_name)
                if orig_day:
                    orig_slot: TimeSlotActivity = getattr(orig_day, slot_name)
                    if (
                        orig_slot.activity.strip().lower() != mod_slot.activity.strip().lower()
                        or orig_slot.location.strip().lower() != mod_slot.location.strip().lower()
                    ):
                        changes_made.append(
                            ModificationChange(
                                day_number=mod_day.day_number,
                                time_slot=slot_name,
                                original_activity=orig_slot.activity,
                                new_activity=mod_slot.activity,
                                reason=f"Updated to reflect {request.modification_type}: {request.modification_details}",
                            )
                        )
                else:
                    # New day added (e.g. trip duration extended)
                    changes_made.append(
                        ModificationChange(
                            day_number=mod_day.day_number,
                            time_slot=slot_name,
                            original_activity=None,
                            new_activity=mod_slot.activity,
                            reason=f"Added day {mod_day.day_number} during trip duration update",
                        )
                    )

        # 7. Build updated accommodations and budget summary
        processed_accommodations = [
            AccommodationSuggestion(
                type=acc.type,
                description=acc.description,
                estimated_nightly_cost=acc.estimated_nightly_cost,
                notes=acc.notes,
            )
            for acc in gemini_result.accommodation_suggestions
        ]

        min_budget = request.budget_min if request.budget_min is not None else 0.0
        max_budget = request.budget_max if request.budget_max is not None else 100000.0

        budget_summary_dict = build_budget_summary(
            days=modified_days,
            accommodation_suggestions=processed_accommodations,
            num_travelers=request.num_travelers,
            min_budget=min_budget,
            max_budget=max_budget,
        )
        budget_summary_obj = BudgetSummary(**budget_summary_dict)

        now_iso = datetime.now(timezone.utc).isoformat()

        return ItineraryModificationResponse(
            request_id=request_id,
            trip_id=request.trip_id,
            modified_itinerary=modified_days,
            changes_made=changes_made,
            budget_summary=budget_summary_obj,
            new_conflicts=[],
            preserved_locked_activities=preserved_locked_activities,
            disclaimer=MODIFICATION_DISCLAIMER,
            assumptions=gemini_result.assumptions,
            generated_at=now_iso,
        )
