"""Pytest configuration and shared fixtures for TripSync AI service tests."""

import os
from unittest.mock import MagicMock
import pytest
from fastapi.testclient import TestClient

# Ensure test environment variables are set before any app modules are imported
os.environ.setdefault("GEMINI_API_KEY", "test-key-not-real")
os.environ.setdefault("INTERNAL_API_KEY", "test-internal-key")
os.environ.setdefault("ENVIRONMENT", "testing")

from app.api.dependencies import (
    get_budget_service,
    get_conflict_service,
    get_gemini_service,
    get_itinerary_service,
    get_modification_service,
    get_preference_service,
    get_recommendation_service,
)
from app.main import app
from app.schemas.budget import (
    BudgetOptimizationResponse,
    ExpenseCategory,
    MemberBudgetAnalysis,
    OptimizationSuggestion,
    OptimizedBudget,
)
from app.schemas.conflicts import (
    AlternativeSolution,
    ConflictResolution,
    ConflictResolutionResponse,
)
from app.schemas.itinerary import (
    AccommodationSuggestion,
    BudgetSummary,
    ItineraryDay,
    ItineraryGenerationResponse,
    TimeSlotActivity,
)
from app.schemas.modification import (
    ItineraryModificationResponse,
    ModificationChange,
)
from app.schemas.preferences import (
    BudgetOverlap,
    CommonPreference,
    ConflictingPreference,
    DateOverlap,
    FeasibilityAssessment,
    PreferenceAnalysisResponse,
)
from app.schemas.recommendations import (
    DestinationRecommendation,
    DestinationRecommendationResponse,
)

AUTH_HEADERS = {"X-Internal-API-Key": "test-internal-key"}


@pytest.fixture(autouse=True)
def clean_dependency_overrides():
    """Ensure FastAPI dependency overrides are cleared after each test."""
    yield
    app.dependency_overrides.clear()


@pytest.fixture
def client() -> TestClient:
    """FastAPI TestClient fixture."""
    return TestClient(app)


@pytest.fixture
def auth_headers() -> dict[str, str]:
    """Valid authentication headers fixture."""
    return AUTH_HEADERS.copy()


@pytest.fixture
def mock_gemini_service() -> MagicMock:
    """Mock GeminiService instance."""
    mock = MagicMock()
    app.dependency_overrides[get_gemini_service] = lambda: mock
    return mock


# ============================================================================
# Mock Response Builders
# ============================================================================

def build_mock_preference_response() -> PreferenceAnalysisResponse:
    """Construct a complete, valid PreferenceAnalysisResponse object."""
    return PreferenceAnalysisResponse(
        request_id="test-req-001",
        trip_id="trip-001",
        group_summary="A balanced group interested in culture, dining, and scenic walks.",
        overall_travel_style="Balanced cultural exploration",
        common_interests=["food", "sightseeing", "nature"],
        common_preferences=[
            CommonPreference(
                category="food",
                items=["local dining", "seafood"],
                member_count=3,
                total_members=3,
            ),
            CommonPreference(
                category="activities",
                items=["museums", "walking tours"],
                member_count=3,
                total_members=3,
            ),
        ],
        common_constraints=["Dietary: one vegetarian traveler"],
        budget_overlap=BudgetOverlap(
            min_budget=800.0,
            max_budget=1500.0,
            has_overlap=True,
            details="Compatible budget window identified: $800.00 - $1,500.00",
        ),
        date_overlap=DateOverlap(
            start_date=None,
            end_date=None,
            has_overlap=True,
            details="All members available within target date range",
        ),
        conflicting_preferences=[
            ConflictingPreference(
                category="pacing",
                description="User 1 prefers early mornings, User 2 prefers late nights",
                affected_member_ids=["user-1", "user-2"],
                severity="low",
            )
        ],
        feasibility=FeasibilityAssessment(
            is_feasible=True,
            confidence="high",
            details="The trip parameters align across all active members.",
            challenges=["Coordinate departure times"],
        ),
        suggested_next_steps=[
            "Vote on destination shortlist",
            "Establish shared lodging preferences",
        ],
        assumptions=["Standard currency exchange rates applied"],
        generated_at="2026-11-29T22:00:00Z",
    )


def build_mock_recommendation_response() -> DestinationRecommendationResponse:
    """Construct a complete, valid DestinationRecommendationResponse object."""
    return DestinationRecommendationResponse(
        request_id="test-req-002",
        trip_id="trip-001",
        recommendations=[
            DestinationRecommendation(
                name="Barcelona",
                country="Spain",
                description="Vibrant coastal city famed for Gaudi architecture and world-class tapas.",
                suitability_score=0.92,
                suitability_label="Highly Suitable",
                estimated_total_cost=2400.0,
                estimated_per_person_cost=600.0,
                budget_compatibility="Within budget with moderate flexibility",
                preference_match_details=["Architecture matches interest", "Beach matches coastal preference"],
                main_attractions=["Sagrada Familia", "Park Guell", "Gothic Quarter"],
                advantages=["Walkable city", "Great public transit", "Exceptional dining scene"],
                disadvantages=["Peak season crowds"],
                reasons=["Aligns with cultural and culinary interests"],
                assumptions=["Based on 4-star hotel twin rooms"],
            ),
            DestinationRecommendation(
                name="Lisbon",
                country="Portugal",
                description="Historic hills, coastal scenery, and lively dining markets.",
                suitability_score=0.85,
                suitability_label="Highly Suitable",
                estimated_total_cost=2100.0,
                estimated_per_person_cost=525.0,
                budget_compatibility="Well within budget",
                preference_match_details=["Historic sights", "Coastal location"],
                main_attractions=["Belem Tower", "Time Out Market", "Alfama"],
                advantages=["Affordable dining", "Scenic viewpoints"],
                disadvantages=["Hilly terrain requires significant walking"],
                reasons=["Great value for money"],
                assumptions=["Accommodation booked 2 months in advance"],
            ),
        ],
        group_size=4,
        currency="USD",
        disclaimer="Estimates are advisory and subject to seasonal fluctuations and provider availability.",
        generated_at="2026-11-29T22:00:00Z",
    )


def build_mock_itinerary_response() -> ItineraryGenerationResponse:
    """Construct a complete, valid ItineraryGenerationResponse object."""
    return ItineraryGenerationResponse(
        request_id="test-req-003",
        trip_id="trip-001",
        destination="Paris",
        country="France",
        duration_days=3,
        days=[
            ItineraryDay(
                day_number=1,
                date="2025-07-01",
                morning=TimeSlotActivity(
                    activity="Louvre Museum Tour",
                    location="Rue de Rivoli",
                    description="Guided morning highlights of the iconic Louvre.",
                    estimated_duration_hours=3.0,
                    estimated_cost=120.0,
                    transport_suggestion="Metro Line 1 to Palais Royal",
                    meal_suggestion="Croissants at nearby bakery",
                    leisure_suggestion="Relax in the Tuileries Garden",
                ),
                afternoon=TimeSlotActivity(
                    activity="Seine River Cruise",
                    location="Pont de Bir-Hakeim",
                    description="Scenic afternoon boat cruise down the River Seine.",
                    estimated_duration_hours=2.0,
                    estimated_cost=80.0,
                    transport_suggestion="Short metro ride or riverside stroll",
                    meal_suggestion="Bistro lunch in Saint-Germain",
                    leisure_suggestion="Coffee along boulevard",
                ),
                evening=TimeSlotActivity(
                    activity="Dinner at Montmartre",
                    location="Montmartre Hill",
                    description="Classic French bistro dining with panoramic city views.",
                    estimated_duration_hours=3.0,
                    estimated_cost=200.0,
                    transport_suggestion="Metro Line 12 to Abbesses",
                    meal_suggestion="Traditional raclette or duck confit",
                    leisure_suggestion="Sunset watching by Sacre-Coeur",
                ),
                daily_estimated_cost=400.0,
                notes="Comfortable walking shoes recommended for cobbled streets.",
            ),
            ItineraryDay(
                day_number=2,
                date="2025-07-02",
                morning=TimeSlotActivity(
                    activity="Musee d'Orsay",
                    location="1 Rue de la Legion d'Honneur",
                    description="Impressionist masterpieces housed in a converted railway station.",
                    estimated_duration_hours=2.5,
                    estimated_cost=100.0,
                    transport_suggestion="RER C to Musee d'Orsay",
                    meal_suggestion="Museum cafe brunch",
                    leisure_suggestion="Stroll along the Left Bank",
                ),
                afternoon=TimeSlotActivity(
                    activity="Latin Quarter Walking Tour",
                    location="Sorbonne / Pantheon",
                    description="Explore medieval alleys, bookstores, and historic squares.",
                    estimated_duration_hours=3.0,
                    estimated_cost=40.0,
                    transport_suggestion="Walking",
                    meal_suggestion="Creperie snack",
                    leisure_suggestion="Sit in Luxembourg Gardens",
                ),
                evening=TimeSlotActivity(
                    activity="Eiffel Tower Night Illumination",
                    location="Champ de Mars",
                    description="Watch the golden hour sparkler display at the Eiffel Tower.",
                    estimated_duration_hours=2.5,
                    estimated_cost=160.0,
                    transport_suggestion="Metro Line 6 to Bir-Hakeim",
                    meal_suggestion="Picnic dinner or local brasserie",
                    leisure_suggestion="Evening stroll along the Seine",
                ),
                daily_estimated_cost=300.0,
                notes="Pre-book summit tickets to skip line.",
            ),
            ItineraryDay(
                day_number=3,
                date="2025-07-03",
                morning=TimeSlotActivity(
                    activity="Palace of Versailles Half-Day Trip",
                    location="Versailles",
                    description="Tour the Hall of Mirrors and magnificent palace gardens.",
                    estimated_duration_hours=4.0,
                    estimated_cost=200.0,
                    transport_suggestion="RER C train from central Paris",
                    meal_suggestion="Lunch in Versailles town",
                    leisure_suggestion="Rent a bicycle in the gardens",
                ),
                afternoon=TimeSlotActivity(
                    activity="Shopping at Le Marais",
                    location="4th Arrondissement",
                    description="Browse boutique shops, courtyards, and art galleries.",
                    estimated_duration_hours=2.5,
                    estimated_cost=50.0,
                    transport_suggestion="Metro Line 1 to Saint-Paul",
                    meal_suggestion="Falafel at L'As du Fallafel",
                    leisure_suggestion="People watch at Place des Vosges",
                ),
                evening=TimeSlotActivity(
                    activity="Farewell Wine Tasting & Dinner",
                    location="Bastille",
                    description="Guided sommelier tasting paired with artisan cheese and charcuterie.",
                    estimated_duration_hours=3.0,
                    estimated_cost=250.0,
                    transport_suggestion="Metro Line 5",
                    meal_suggestion="Multi-course wine pairing menu",
                    leisure_suggestion="Nightcap at rooftop bar",
                ),
                daily_estimated_cost=500.0,
                notes="Reserve wine tasting 2 weeks in advance.",
            ),
        ],
        accommodation_suggestions=[
            AccommodationSuggestion(
                type="Boutique Hotel",
                description="Charming hotel located in central Saint-Germain-des-Pres.",
                estimated_nightly_cost=300.0,
                notes="Near major transit hubs and restaurants.",
            )
        ],
        budget_summary=BudgetSummary(
            total_estimated_cost=2100.0,
            per_person_cost=525.0,
            accommodation_total=600.0,
            transport_total=225.0,
            food_total=525.0,
            activity_total=600.0,
            miscellaneous_total=150.0,
            budget_status="within_budget",
            budget_difference=2900.0,
        ),
        planning_notes=["Buy Paris Museum Pass to save queuing time."],
        assumptions=["4 travelers sharing 2 hotel rooms"],
        disclaimer="Itinerary schedule and costs are subject to change based on seasonal events and availability.",
        generated_at="2026-11-29T22:00:00Z",
    )


def build_mock_conflict_response() -> ConflictResolutionResponse:
    """Construct a complete, valid ConflictResolutionResponse object."""
    return ConflictResolutionResponse(
        request_id="test-req-004",
        trip_id="trip-001",
        resolutions=[
            ConflictResolution(
                conflict_id="conflict-1",
                category="destination",
                analysis="Members disagree on mountain adventure vs beach relaxation environments.",
                underlying_reason="User 1 seeks physical activity while User 2 desires low-stress downtime.",
                alternatives=[
                    AlternativeSolution(
                        option_number=1,
                        title="Hybrid Coastal & Mountain Region (Mallorca / Nice)",
                        description="Stay in a destination offering Mediterranean beaches alongside coastal mountain hiking trails.",
                        advantages=["Satisfies both hiking and coastal preferences within 45 minutes travel"],
                        disadvantages=["Requires rental car for flexible transit between coast and mountains"],
                        satisfied_preferences=["Beach relaxation for User 2", "Mountain hiking for User 1"],
                        trade_offs=["Splits daytime focus between coast and peaks"],
                        affected_members=["user-1", "user-2"],
                    ),
                    AlternativeSolution(
                        option_number=2,
                        title="Split Trip: 2 Days Mountains + 3 Days Beach",
                        description="Divide the duration between an alpine retreat and a nearby seaside resort.",
                        advantages=["Full immersion in each member's preferred environment"],
                        disadvantages=["Mid-trip hotel change and transit time"],
                        satisfied_preferences=["Full mountain experience", "Full beach experience"],
                        trade_offs=["One afternoon spent changing locations"],
                        affected_members=["user-1", "user-2"],
                    ),
                ],
                suggested_fair_solution="Mallorca or French Riviera hybrid destination",
                reasoning="Provides both high-elevation nature trails and Mediterranean beaches without relocating hotels.",
            )
        ],
        general_recommendations=[
            "Establish independent half-days where members pursue individual interests.",
            "Schedule shared group dinners to reconnect each evening.",
        ],
        disclaimer=(
            "AI-suggested conflict resolutions are advisory recommendations designed to foster group "
            "consensus. Conflicts are NOT auto-resolved; final decisions remain subject to group "
            "discussion, member consent, and democratic voting."
        ),
        generated_at="2026-11-29T22:00:00Z",
    )


def build_mock_budget_response() -> BudgetOptimizationResponse:
    """Construct a complete, valid BudgetOptimizationResponse object."""
    return BudgetOptimizationResponse(
        request_id="test-req-005",
        trip_id="trip-001",
        optimization=OptimizedBudget(
            original_total=8000.0,
            optimized_total=6500.0,
            total_savings=1500.0,
            per_person_original=2000.0,
            per_person_optimized=1625.0,
            per_person_savings=375.0,
            budget_status="within_budget",
            suggestions=[
                OptimizationSuggestion(
                    category="accommodation",
                    current_cost=3000.0,
                    suggested_cost=2200.0,
                    savings=800.0,
                    suggestion="Opt for a luxury villa rental rather than separate hotel rooms",
                    description="A shared private villa with pool saves significantly per traveler while boosting privacy.",
                    trade_off="Self-catering breakfast instead of hotel breakfast buffet",
                    impact="low",
                ),
                OptimizationSuggestion(
                    category="transportation",
                    current_cost=2000.0,
                    suggested_cost=1300.0,
                    savings=700.0,
                    suggestion="Book private group van charter instead of individual taxis",
                    description="Coordinated private transfers for the entire group reduce airport and day-trip transit costs.",
                    trade_off="Fixed departure times for group transit",
                    impact="low",
                ),
            ],
            expense_breakdown=[
                ExpenseCategory(category="accommodation", estimated_cost=2200.0, notes="Shared 4-bedroom villa"),
                ExpenseCategory(category="transportation", estimated_cost=1300.0, notes="Private van charter"),
                ExpenseCategory(category="food", estimated_cost=1500.0, notes="Local dining and markets"),
                ExpenseCategory(category="activities", estimated_cost=1000.0, notes="Tours and passes"),
                ExpenseCategory(category="miscellaneous", estimated_cost=500.0, notes="Contingency funds"),
            ],
        ),
        member_budget_analysis=[
            MemberBudgetAnalysis(
                member_id="user-1",
                min_budget=1000.0,
                max_budget=2500.0,
                per_person_cost=1625.0,
                status="within_budget",
                difference=875.0,
            ),
            MemberBudgetAnalysis(
                member_id="user-2",
                min_budget=1500.0,
                max_budget=3000.0,
                per_person_cost=1625.0,
                status="within_budget",
                difference=1375.0,
            ),
            MemberBudgetAnalysis(
                member_id="user-3",
                min_budget=800.0,
                max_budget=2000.0,
                per_person_cost=1625.0,
                status="within_budget",
                difference=375.0,
            ),
            MemberBudgetAnalysis(
                member_id="user-4",
                min_budget=1200.0,
                max_budget=2500.0,
                per_person_cost=1625.0,
                status="within_budget",
                difference=875.0,
            ),
        ],
        recommendations=[
            "Book villa accommodation at least 6 weeks in advance for prime rates.",
            "Use split-wise or centralized group card for dining to track shared food costs.",
        ],
        disclaimer="Budget estimates are illustrative and actual market prices may vary.",
        assumptions=["Exchange rate fixed at current spot rate", "Group size remains 4 persons"],
        generated_at="2026-11-29T22:00:00Z",
    )


def build_mock_modification_response() -> ItineraryModificationResponse:
    """Construct a complete, valid ItineraryModificationResponse object."""
    base_itinerary = build_mock_itinerary_response()
    return ItineraryModificationResponse(
        request_id="test-req-006",
        trip_id="trip-001",
        modified_itinerary=base_itinerary.days,
        changes_made=[
            ModificationChange(
                day_number=2,
                time_slot="afternoon",
                original_activity="Latin Quarter Walking Tour",
                new_activity="Cooking Class in Montparnasse",
                reason="Requested cooking activity to match culinary preference while keeping morning schedule intact.",
            )
        ],
        budget_summary=base_itinerary.budget_summary,
        new_conflicts=[],
        preserved_locked_activities=["Louvre Museum Tour", "Palace of Versailles Half-Day Trip"],
        disclaimer="Modifications applied based on specified constraints. Locked activities were preserved.",
        assumptions=["All new activity bookings confirmed subject to vendor availability."],
        generated_at="2026-11-29T22:00:00Z",
    )


# ============================================================================
# Service Mock Fixtures with Dependency Overrides
# ============================================================================

@pytest.fixture
def mock_preference_service() -> MagicMock:
    """Mock PreferenceService fixture returning a valid response."""
    mock = MagicMock()
    mock.analyze.return_value = build_mock_preference_response()
    app.dependency_overrides[get_preference_service] = lambda: mock
    return mock


@pytest.fixture
def mock_recommendation_service() -> MagicMock:
    """Mock RecommendationService fixture returning a valid response."""
    mock = MagicMock()
    mock.recommend.return_value = build_mock_recommendation_response()
    app.dependency_overrides[get_recommendation_service] = lambda: mock
    return mock


@pytest.fixture
def mock_itinerary_service() -> MagicMock:
    """Mock ItineraryService fixture returning a valid response."""
    mock = MagicMock()
    mock.generate.return_value = build_mock_itinerary_response()
    app.dependency_overrides[get_itinerary_service] = lambda: mock
    return mock


@pytest.fixture
def mock_conflict_service() -> MagicMock:
    """Mock ConflictService fixture returning a valid response."""
    mock = MagicMock()
    mock.resolve.return_value = build_mock_conflict_response()
    app.dependency_overrides[get_conflict_service] = lambda: mock
    return mock


@pytest.fixture
def mock_budget_service() -> MagicMock:
    """Mock BudgetService fixture returning a valid response."""
    mock = MagicMock()
    mock.optimize.return_value = build_mock_budget_response()
    app.dependency_overrides[get_budget_service] = lambda: mock
    return mock


@pytest.fixture
def mock_modification_service() -> MagicMock:
    """Mock ModificationService fixture returning a valid response."""
    mock = MagicMock()
    mock.modify.return_value = build_mock_modification_response()
    app.dependency_overrides[get_modification_service] = lambda: mock
    return mock
