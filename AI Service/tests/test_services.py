"""Unit tests directly exercising the 6 domain service classes with mocked GeminiService."""

from datetime import date
from unittest.mock import MagicMock
import pytest

from app.schemas.budget import (
    BudgetOptimizationRequest,
    ExpenseCategory,
    GeminiBudgetOptimization,
    GeminiOptimizationSuggestion,
    MemberBudget,
)
from app.schemas.conflicts import (
    Conflict,
    ConflictMember,
    ConflictResolutionRequest,
    GeminiAlternative,
    GeminiConflictResolution,
    GeminiConflictResolutionResult,
)
from app.schemas.itinerary import (
    GeminiAccommodation,
    GeminiItinerary,
    GeminiItineraryDay,
    GeminiTimeSlot,
    ItineraryGenerationRequest,
)
from app.schemas.modification import (
    ItineraryDay,
    ItineraryModificationRequest,
    TimeSlotActivity,
)
from app.schemas.preferences import (
    GeminiCommonPreference,
    GeminiConflict,
    GeminiFeasibility,
    GeminiPreferenceAnalysis,
    MemberPreference,
    PreferenceAnalysisRequest,
)
from app.schemas.recommendations import (
    DestinationRecommendationRequest,
    GeminiDestination,
    GeminiDestinationRecommendation,
    MemberRecommendationPreference,
)
from app.prompts.itinerary_prompts import build_itinerary_prompt
from app.prompts.recommendation_prompts import build_recommendation_prompt
from app.services.budget_service import BudgetService
from app.services.conflict_service import ConflictService
from app.services.itinerary_service import ItineraryService
from app.services.modification_service import ModificationService
from app.services.preference_service import PreferenceService
from app.services.recommendation_service import RecommendationService


def test_preference_service_analyze():
    """Test PreferenceService.analyze with simulated Gemini output."""
    mock_gemini = MagicMock()
    mock_gemini.generate_structured.return_value = GeminiPreferenceAnalysis(
        group_summary="A balanced adventure and culture group.",
        overall_travel_style="Active Explorer",
        common_interests=["hiking", "photography"],
        common_preferences=[
            GeminiCommonPreference(category="Accommodation", items=["Boutique Hotel"]),
        ],
        common_constraints=["No overnight flights"],
        conflicting_preferences=[
            GeminiConflict(
                category="Budget",
                description="Member 1 has a lower budget ceiling than Member 2.",
                affected_member_ids=["user-1", "user-2"],
                severity="medium",
            )
        ],
        feasibility=GeminiFeasibility(
            is_feasible=True,
            confidence="High",
            details="Trip is viable within destination and dates.",
            challenges=["Coordinate transport"],
        ),
        suggested_next_steps=["Vote on destination shortlist"],
        assumptions=["Standard travel conditions"],
    )

    service = PreferenceService(mock_gemini)
    request = PreferenceAnalysisRequest(
        trip_id="trip-101",
        group_size=2,
        currency="USD",
        departure_location="London",
        start_date=date(2025, 6, 1),
        end_date=date(2025, 6, 10),
        duration_days=9,
        members=[
            MemberPreference(
                member_id="user-1",
                min_budget=1000.0,
                max_budget=2000.0,
                available_from=date(2025, 6, 1),
                available_to=date(2025, 6, 10),
                interests=["hiking"],
            ),
            MemberPreference(
                member_id="user-2",
                min_budget=1500.0,
                max_budget=2500.0,
                available_from=date(2025, 6, 2),
                available_to=date(2025, 6, 9),
                interests=["hiking", "photography"],
            ),
        ],
    )

    response = service.analyze(request, "req-123")
    assert response.trip_id == "trip-101"
    assert response.request_id == "req-123"
    assert response.budget_overlap.has_overlap is True
    assert response.budget_overlap.min_budget == 1500.0
    assert response.budget_overlap.max_budget == 2000.0
    assert response.date_overlap.has_overlap is True
    assert response.date_overlap.start_date == date(2025, 6, 2)
    assert response.date_overlap.end_date == date(2025, 6, 9)
    assert response.feasibility.is_feasible is True


def test_recommendation_service_recommend():
    """Test RecommendationService.recommend with simulated Gemini output."""
    mock_gemini = MagicMock()
    mock_gemini.generate_structured.return_value = GeminiDestinationRecommendation(
        recommendations=[
            GeminiDestination(
                name="Kyoto",
                country="Japan",
                description="Ancient temples and traditional culture.",
                suitability_score=0.92,
                estimated_total_cost=4000.0,
                estimated_per_person_cost=1000.0,
                budget_compatibility="Within Budget",
                preference_match_details=["Historic sites", "Cuisine"],
                main_attractions=["Fushimi Inari", "Kinkaku-ji"],
                advantages=["Extensive public transit", "High safety"],
                disadvantages=["Can be crowded in peak season"],
                reasons=["Matches culture interest and budget"],
                assumptions=["Spring season rates"],
            )
        ],
        general_notes="All destinations have high safety standards.",
    )

    service = RecommendationService(mock_gemini)
    request = DestinationRecommendationRequest(
        trip_id="trip-202",
        group_size=4,
        currency="USD",
        departure_location="San Francisco",
        min_budget=800.0,
        max_budget=1500.0,
        interests=["culture", "food"],
    )

    response = service.recommend(request, "req-202")
    assert response.trip_id == "trip-202"
    assert len(response.recommendations) == 1
    rec = response.recommendations[0]
    assert rec.name == "Kyoto"
    assert rec.suitability_label == "Highly Suitable"
    assert rec.estimated_per_person_cost == 1000.0  # Recalculated 4000 / 4


def test_recommendation_prompt_prioritizes_member_wishlists_and_similar_vibes():
    request = DestinationRecommendationRequest(
        trip_id="trip-203",
        group_size=2,
        currency="INR",
        departure_location="Delhi",
        min_budget=50000,
        max_budget=90000,
        member_preferences=[
            MemberRecommendationPreference(
                member_name="Avery",
                preferred_destinations=["Kyoto"],
                travel_style="RELAXED",
                interests=["temples", "food"],
                min_budget=20000,
                max_budget=40000,
                date_constraints=["2027-04-01 to 2027-04-07"],
            ),
            MemberRecommendationPreference(
                member_name="Jordan",
                preferred_destinations=["Osaka"],
                travel_style="PACKED",
                interests=["nightlife"],
                min_budget=30000,
                max_budget=50000,
                date_constraints=["2027-04-03 to 2027-04-10"],
            ),
        ],
    )

    prompt = build_recommendation_prompt(request)

    assert "Group Wishlist Matches" in prompt
    assert "Similar-Vibe Matches" in prompt
    assert "Avery" in prompt and "Kyoto" in prompt and "RELAXED" in prompt
    assert "Jordan" in prompt and "Osaka" in prompt and "PACKED" in prompt
    assert "2027-04-01 to 2027-04-07" in prompt


def test_itinerary_prompt_strictly_anchors_all_activity_to_requested_destination():
    request = ItineraryGenerationRequest(
        trip_id="trip-204",
        destination="Kyoto",
        country="Japan",
        start_date=date(2027, 4, 1),
        end_date=date(2027, 4, 2),
        duration_days=2,
        num_travelers=2,
        currency="INR",
        min_budget=10000,
        max_budget=20000,
    )

    prompt = build_itinerary_prompt(request)

    assert "Keep the entire itinerary anchored in Kyoto, Japan" in prompt
    assert "do not fill any slot with a random or unrelated destination" in prompt


def test_itinerary_service_generate():
    """Test ItineraryService.generate with simulated Gemini output."""
    mock_gemini = MagicMock()
    mock_gemini.generate_structured.return_value = GeminiItinerary(
        days=[
            GeminiItineraryDay(
                day_number=1,
                date="2025-07-01",
                morning=GeminiTimeSlot(
                    activity="Arrive and Check-in",
                    location="Paris Centre",
                    description="Settle into hotel",
                    estimated_duration_hours=2.0,
                    estimated_cost=0.0,
                ),
                afternoon=GeminiTimeSlot(
                    activity="Louvre Museum",
                    location="Rue de Rivoli",
                    description="Art exhibits",
                    estimated_duration_hours=3.5,
                    estimated_cost=22.0,
                ),
                evening=GeminiTimeSlot(
                    activity="Seine River Dinner Cruise",
                    location="Pont de Bir-Hakeim",
                    description="Dinner cruise with city views",
                    estimated_duration_hours=2.5,
                    estimated_cost=85.0,
                ),
                daily_estimated_cost=107.0,
                notes="Wear comfortable shoes.",
            )
        ],
        accommodation_suggestions=[
            GeminiAccommodation(
                type="Boutique Hotel",
                description="Centrally located 3-star hotel",
                estimated_nightly_cost=150.0,
                notes="Includes breakfast",
            )
        ],
        planning_notes=["Use Metro passes"],
        assumptions=["Standard ticket prices"],
    )

    service = ItineraryService(mock_gemini)
    request = ItineraryGenerationRequest(
        trip_id="trip-303",
        destination="Paris",
        country="France",
        start_date=date(2025, 7, 1),
        end_date=date(2025, 7, 1),
        duration_days=1,
        num_travelers=2,
        currency="EUR",
        min_budget=200.0,
        max_budget=600.0,
    )

    response = service.generate(request, "req-303")
    assert response.trip_id == "trip-303"
    assert len(response.days) == 1
    assert response.budget_summary.total_estimated_cost > 0
    assert response.budget_summary.per_person_cost > 0


def test_conflict_service_resolve():
    """Test ConflictService.resolve with simulated Gemini output."""
    mock_gemini = MagicMock()
    mock_gemini.generate_structured.return_value = GeminiConflictResolutionResult(
        resolutions=[
            GeminiConflictResolution(
                conflict_id="conf-1",
                category="destination",
                analysis="Disagreement between mountain hiking and seaside relaxation.",
                underlying_reason="Differing energy levels and vacation goals.",
                alternatives=[
                    GeminiAlternative(
                        option_number=1,
                        title="Coastal Mountains (Mallorca)",
                        description="Location offering both beaches and mountain trails.",
                        advantages=["Satisfies both hiking and beach preferences"],
                        disadvantages=["May require car rental"],
                        satisfied_preferences=["Hiking", "Beach"],
                        trade_offs=["Slightly higher transport expense"],
                        affected_members=["user-1", "user-2"],
                    )
                ],
                suggested_fair_solution="Choose a destination featuring coastal mountain landscapes.",
                reasoning="Balanced approach satisfying both core desires.",
            )
        ],
        general_recommendations=["Hold an anonymous vote on the 3 compromise options."],
    )

    service = ConflictService(mock_gemini)
    request = ConflictResolutionRequest(
        trip_id="trip-404",
        group_size=2,
        currency="USD",
        conflicts=[
            Conflict(
                conflict_id="conf-1",
                category="destination",
                description="Beach vs Mountains",
                members=[
                    ConflictMember(member_id="user-1", preference="Mountains"),
                    ConflictMember(member_id="user-2", preference="Beach"),
                ],
            )
        ],
    )

    response = service.resolve(request, "req-404")
    assert response.trip_id == "trip-404"
    assert len(response.resolutions) == 1
    assert "automated resolutions" in response.disclaimer.lower()


def test_budget_service_optimize():
    """Test BudgetService.optimize with simulated Gemini output and financial recalculation."""
    mock_gemini = MagicMock()
    mock_gemini.generate_structured.return_value = GeminiBudgetOptimization(
        suggestions=[
            GeminiOptimizationSuggestion(
                category="Accommodation",
                current_cost=1500.0,
                suggested_cost=1000.0,
                suggestion="Switch from luxury resort to central vacation rental.",
                description="Book a 3-bedroom apartment for the whole group.",
                trade_off="Less daily room service",
                impact="medium",
            )
        ],
        recommendations=["Book group passes for local transit"],
        member_budget_analysis=["All members fit within suggested total"],
        assumptions=["Off-peak apartment rental rates"],
    )

    service = BudgetService(mock_gemini)
    request = BudgetOptimizationRequest(
        trip_id="trip-505",
        group_size=4,
        currency="USD",
        trip_duration_days=5,
        destination="Rome",
        total_budget=3000.0,
        member_budgets=[
            MemberBudget(member_id="u1", min_budget=500.0, max_budget=1000.0),
            MemberBudget(member_id="u2", min_budget=600.0, max_budget=900.0),
        ],
        expenses=[
            ExpenseCategory(category="Accommodation", estimated_cost=1500.0),
            ExpenseCategory(category="Transportation", estimated_cost=800.0),
        ],
    )

    response = service.optimize(request, "req-505")
    assert response.trip_id == "trip-505"
    assert response.optimization.original_total == 2300.0
    assert response.optimization.optimized_total == 1800.0  # 1000 + 800
    assert response.optimization.total_savings == 500.0     # 2300 - 1800
    assert response.optimization.suggestions[0].savings == 500.0


def test_modification_service_modify():
    """Test ModificationService.modify preserves locked activity and recalcs changes."""
    mock_gemini = MagicMock()
    mock_gemini.generate_structured.return_value = GeminiItinerary(
        days=[
            GeminiItineraryDay(
                day_number=1,
                date="2025-06-01",
                morning=GeminiTimeSlot(
                    activity="Locked Eiffel Tour",
                    location="Champ de Mars",
                    description="Pre-booked morning summit visit",
                    estimated_duration_hours=3.0,
                    estimated_cost=30.0,
                ),
                afternoon=GeminiTimeSlot(
                    activity="Orsay Museum",  # Changed from Louvre
                    location="Esplanade Valery Giscard d'Estaing",
                    description="Impressionist art",
                    estimated_duration_hours=2.5,
                    estimated_cost=16.0,
                ),
                evening=GeminiTimeSlot(
                    activity="Latin Quarter Dinner",
                    location="Latin Quarter",
                    description="Casual bistro dining",
                    estimated_duration_hours=2.0,
                    estimated_cost=35.0,
                ),
                daily_estimated_cost=81.0,
            )
        ],
        accommodation_suggestions=[],
        planning_notes=[],
        assumptions=[],
    )

    service = ModificationService(mock_gemini)
    original_days = [
        ItineraryDay(
            day_number=1,
            date="2025-06-01",
            morning=TimeSlotActivity(
                activity="Locked Eiffel Tour",
                location="Champ de Mars",
                description="Pre-booked morning summit visit",
                estimated_duration_hours=3.0,
                estimated_cost=30.0,
            ),
            afternoon=TimeSlotActivity(
                activity="Louvre Museum",
                location="Rue de Rivoli",
                description="Classic art tour",
                estimated_duration_hours=3.0,
                estimated_cost=22.0,
            ),
            evening=TimeSlotActivity(
                activity="Bistro Dinner",
                location="Saint-Germain",
                description="French dinner",
                estimated_duration_hours=2.0,
                estimated_cost=45.0,
            ),
            daily_estimated_cost=97.0,
        )
    ]

    request = ItineraryModificationRequest(
        trip_id="trip-606",
        destination="Paris",
        country="France",
        duration_days=1,
        start_date=date(2025, 6, 1),
        end_date=date(2025, 6, 1),
        num_travelers=2,
        currency="EUR",
        current_itinerary=original_days,
        locked_activity_ids=["day_1_morning"],
        modification_type="replace_activity",
        modification_details="Swap afternoon museum for impressionist art",
    )

    response = service.modify(request, "req-606")
    assert response.trip_id == "trip-606"
    assert "day_1_morning" in response.preserved_locked_activities
    assert len(response.changes_made) >= 1
    # Check that day 1 afternoon was reported as changed
    afternoon_changes = [c for c in response.changes_made if c.time_slot == "afternoon"]
    assert len(afternoon_changes) == 1
    assert afternoon_changes[0].new_activity == "Orsay Museum"
