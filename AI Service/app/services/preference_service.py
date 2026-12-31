"""Service module for group travel preference analysis."""

from datetime import datetime, timezone
import logging

from app.prompts.preference_prompts import (
    PREFERENCE_SYSTEM_INSTRUCTION,
    build_preference_prompt,
)
from app.schemas.preferences import (
    BudgetOverlap,
    CommonPreference,
    ConflictingPreference,
    DateOverlap,
    FeasibilityAssessment,
    GeminiPreferenceAnalysis,
    PreferenceAnalysisRequest,
    PreferenceAnalysisResponse,
)
from app.services.gemini_service import GeminiService
from app.utils.calculations import (
    calculate_budget_overlap,
    calculate_date_overlap,
)

logger = logging.getLogger("tripsync-ai.preference-service")


class PreferenceService:
    """Coordinates AI preference aggregation, deterministic calculations, and feasibility analysis."""

    def __init__(self, gemini_service: GeminiService) -> None:
        """Initialize with Gemini client service.

        Args:
            gemini_service: Injected Gemini AI service.
        """
        self.gemini_service = gemini_service

    def analyze(
        self, request: PreferenceAnalysisRequest, request_id: str
    ) -> PreferenceAnalysisResponse:
        """Analyze group member preferences, calculate overlaps, and evaluate trip feasibility.

        Args:
            request: Validated group preference request payload.
            request_id: Unique request correlation ID.

        Returns:
            Comprehensive PreferenceAnalysisResponse object.
        """
        logger.info(
            "Analyzing preferences for trip_id=%s with %d members (request_id=%s)",
            request.trip_id,
            len(request.members),
            request_id,
        )

        # 1. Deterministic calculation: Budget Overlap
        budget_tuples = [(m.min_budget, m.max_budget) for m in request.members]
        overlap_min, overlap_max, has_budget_overlap = calculate_budget_overlap(budget_tuples)

        if has_budget_overlap and overlap_min is not None and overlap_max is not None:
            budget_details = (
                f"Group members share an overlapping budget range between {overlap_min:,.2f} "
                f"and {overlap_max:,.2f} {request.currency}."
            )
        elif has_budget_overlap:
            budget_details = "Budget ranges are open or partially specified with no hard conflict."
        else:
            budget_details = (
                f"Budget divergence detected. The highest minimum requirement ({overlap_min}) "
                f"exceeds the lowest maximum ceiling ({overlap_max}) in {request.currency}."
            )

        budget_overlap_obj = BudgetOverlap(
            min_budget=overlap_min,
            max_budget=overlap_max,
            has_overlap=has_budget_overlap,
            details=budget_details,
        )

        # 2. Deterministic calculation: Date Overlap
        date_tuples = [(m.available_from, m.available_to) for m in request.members]
        overlap_start, overlap_end, has_date_overlap = calculate_date_overlap(date_tuples)

        if has_date_overlap and overlap_start is not None and overlap_end is not None:
            date_details = (
                f"All members are mutually available between {overlap_start.isoformat()} "
                f"and {overlap_end.isoformat()}."
            )
        elif has_date_overlap:
            date_details = "Availability windows are flexible or partially specified with no hard clash."
        else:
            date_details = (
                f"Scheduling conflict detected. Availability windows do not overlap "
                f"(latest start: {overlap_start}, earliest end: {overlap_end})."
            )

        date_overlap_obj = DateOverlap(
            start_date=overlap_start,
            end_date=overlap_end,
            has_overlap=has_date_overlap,
            details=date_details,
        )

        # 3. Call Gemini for AI-driven qualitative and thematic analysis
        prompt = build_preference_prompt(request)
        gemini_result: GeminiPreferenceAnalysis = self.gemini_service.generate_structured(
            prompt=prompt,
            response_schema=GeminiPreferenceAnalysis,
            system_instruction=PREFERENCE_SYSTEM_INSTRUCTION,
        )

        # 4. Deterministic member counting for common preferences
        total_members = len(request.members)
        enriched_common_preferences: list[CommonPreference] = []

        for cp in gemini_result.common_preferences:
            category_lower = cp.category.lower()
            matching_members = 0

            # Count members who specified related preferences
            for m in request.members:
                found_match = False
                items_to_check: list[str] = []
                if "food" in category_lower or "dining" in category_lower:
                    items_to_check.extend(m.food_preferences)
                elif "interest" in category_lower:
                    items_to_check.extend(m.interests)
                elif "activit" in category_lower:
                    items_to_check.extend(m.activities_liked)
                elif "accom" in category_lower and m.accommodation_preference:
                    items_to_check.append(m.accommodation_preference)
                elif "trans" in category_lower and m.transport_preference:
                    items_to_check.append(m.transport_preference)
                else:
                    # Generic fallback: check all string preferences
                    items_to_check.extend(m.interests)
                    items_to_check.extend(m.activities_liked)
                    items_to_check.extend(m.preferred_destinations)

                # Check if any preference item overlaps
                for pref_item in cp.items:
                    pref_lower = pref_item.lower()
                    if any(pref_lower in item.lower() or item.lower() in pref_lower for item in items_to_check):
                        found_match = True
                        break

                if found_match:
                    matching_members += 1

            # Ensure reasonable minimum if Gemini determined it as a common preference
            effective_count = max(matching_members, min(2, total_members))

            enriched_common_preferences.append(
                CommonPreference(
                    category=cp.category,
                    items=cp.items,
                    member_count=effective_count,
                    total_members=total_members,
                )
            )

        # 5. Format conflicting preferences
        conflicts_list = [
            ConflictingPreference(
                category=c.category,
                description=c.description,
                affected_member_ids=c.affected_member_ids,
                severity=c.severity,
            )
            for c in gemini_result.conflicting_preferences
        ]

        # 6. Format feasibility assessment
        feasibility_obj = FeasibilityAssessment(
            is_feasible=gemini_result.feasibility.is_feasible,
            confidence=gemini_result.feasibility.confidence,
            details=gemini_result.feasibility.details,
            challenges=gemini_result.feasibility.challenges,
        )

        now_iso = datetime.now(timezone.utc).isoformat()

        return PreferenceAnalysisResponse(
            request_id=request_id,
            trip_id=request.trip_id,
            group_summary=gemini_result.group_summary,
            overall_travel_style=gemini_result.overall_travel_style,
            common_interests=gemini_result.common_interests,
            common_preferences=enriched_common_preferences,
            common_constraints=gemini_result.common_constraints,
            budget_overlap=budget_overlap_obj,
            date_overlap=date_overlap_obj,
            conflicting_preferences=conflicts_list,
            feasibility=feasibility_obj,
            suggested_next_steps=gemini_result.suggested_next_steps,
            assumptions=gemini_result.assumptions,
            generated_at=now_iso,
        )
