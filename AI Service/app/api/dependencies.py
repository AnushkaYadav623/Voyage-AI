"""FastAPI dependency injection providers for TripSync AI services."""

from functools import lru_cache
from app.core.config import get_settings
from app.services.budget_service import BudgetService
from app.services.conflict_service import ConflictService
from app.services.gemini_service import GeminiService
from app.services.itinerary_service import ItineraryService
from app.services.modification_service import ModificationService
from app.services.preference_service import PreferenceService
from app.services.recommendation_service import RecommendationService
from app.services.travel_comparison_service import TravelComparisonService


@lru_cache
def get_gemini_service() -> GeminiService:
    """Return a cached singleton instance of the Gemini AI service.

    Returns:
        Configured GeminiService instance.
    """
    return GeminiService(get_settings())


def get_preference_service() -> PreferenceService:
    """Provide a PreferenceService instance.

    Returns:
        PreferenceService instance.
    """
    return PreferenceService(get_gemini_service())


def get_recommendation_service() -> RecommendationService:
    """Provide a RecommendationService instance.

    Returns:
        RecommendationService instance.
    """
    return RecommendationService(get_gemini_service())


def get_itinerary_service() -> ItineraryService:
    """Provide an ItineraryService instance.

    Returns:
        ItineraryService instance.
    """
    return ItineraryService(get_gemini_service())


def get_conflict_service() -> ConflictService:
    """Provide a ConflictService instance.

    Returns:
        ConflictService instance.
    """
    return ConflictService(get_gemini_service())


def get_budget_service() -> BudgetService:
    """Provide a BudgetService instance.

    Returns:
        BudgetService instance.
    """
    return BudgetService(get_gemini_service())


def get_travel_comparison_service() -> TravelComparisonService:
    """Provide a TravelComparisonService instance."""
    return TravelComparisonService(get_gemini_service())


def get_modification_service() -> ModificationService:
    """Provide a ModificationService instance.

    Returns:
        ModificationService instance.
    """
    return ModificationService(get_gemini_service())
