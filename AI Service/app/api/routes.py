"""API route definitions for TripSync AI planning, optimization, and mediation endpoints."""

from datetime import datetime, timezone
import uuid
from fastapi import APIRouter, Depends, Request

from app.api.dependencies import (
    get_budget_service,
    get_conflict_service,
    get_itinerary_service,
    get_modification_service,
    get_preference_service,
    get_recommendation_service,
    get_travel_comparison_service,
)
from app.core.config import get_settings
from app.core.security import verify_api_key
from app.schemas.budget import (
    BudgetOptimizationRequest,
    BudgetOptimizationResponse,
)
from app.schemas.common import HealthResponse
from app.schemas.conflicts import (
    ConflictResolutionRequest,
    ConflictResolutionResponse,
)
from app.schemas.itinerary import (
    ItineraryGenerationRequest,
    ItineraryGenerationResponse,
)
from app.schemas.modification import (
    ItineraryModificationRequest,
    ItineraryModificationResponse,
)
from app.schemas.preferences import (
    PreferenceAnalysisRequest,
    PreferenceAnalysisResponse,
)
from app.schemas.recommendations import (
    DestinationRecommendationRequest,
    DestinationRecommendationResponse,
)
from app.schemas.travel_comparison import (
    TravelComparisonRequest,
    TravelComparisonResponse,
)
from app.services.budget_service import BudgetService
from app.services.conflict_service import ConflictService
from app.services.itinerary_service import ItineraryService
from app.services.modification_service import ModificationService
from app.services.preference_service import PreferenceService
from app.services.recommendation_service import RecommendationService
from app.services.travel_comparison_service import TravelComparisonService

router = APIRouter()


def _extract_request_id(request: Request) -> str:
    """Extract correlation request ID from request state or generate a fallback."""
    return getattr(request.state, "request_id", None) or str(uuid.uuid4())


@router.get("/health", response_model=HealthResponse, tags=["System"])
async def health_check() -> HealthResponse:
    """Service health check endpoint returning operational status."""
    settings = get_settings()
    now_iso = datetime.now(timezone.utc).isoformat()
    return HealthResponse(
        status="healthy",
        service=settings.SERVICE_NAME,
        version=settings.SERVICE_VERSION,
        timestamp=now_iso,
    )


@router.post(
    "/ai/analyze-preferences",
    response_model=PreferenceAnalysisResponse,
    tags=["Preferences"],
)
async def analyze_preferences(
    request_body: PreferenceAnalysisRequest,
    request: Request,
    _: None = Depends(verify_api_key),
    service: PreferenceService = Depends(get_preference_service),
) -> PreferenceAnalysisResponse:
    """Aggregate individual member preferences, evaluate conflicts, and assess feasibility."""
    request_id = _extract_request_id(request)
    return service.analyze(request=request_body, request_id=request_id)


@router.post(
    "/ai/recommend-destinations",
    response_model=DestinationRecommendationResponse,
    tags=["Recommendations"],
)
async def recommend_destinations(
    request_body: DestinationRecommendationRequest,
    request: Request,
    _: None = Depends(verify_api_key),
    service: RecommendationService = Depends(get_recommendation_service),
) -> DestinationRecommendationResponse:
    """Generate tailored destination recommendations with suitability scores and cost estimates."""
    request_id = _extract_request_id(request)
    return service.recommend(request=request_body, request_id=request_id)


@router.post(
    "/ai/compare-travel-options",
    response_model=TravelComparisonResponse,
    tags=["Travel Comparison"],
)
async def compare_travel_options(
    request_body: TravelComparisonRequest,
    request: Request,
    _: None = Depends(verify_api_key),
    service: TravelComparisonService = Depends(get_travel_comparison_service),
) -> TravelComparisonResponse:
    """Estimate transportation, hotel, and food options with provider search links."""
    return service.compare(request=request_body, request_id=_extract_request_id(request))


@router.post(
    "/ai/generate-itinerary",
    response_model=ItineraryGenerationResponse,
    tags=["Itinerary"],
)
async def generate_itinerary(
    request_body: ItineraryGenerationRequest,
    request: Request,
    _: None = Depends(verify_api_key),
    service: ItineraryService = Depends(get_itinerary_service),
) -> ItineraryGenerationResponse:
    """Generate day-by-day travel itinerary with morning/afternoon/evening slots and budget summary."""
    request_id = _extract_request_id(request)
    return service.generate(request=request_body, request_id=request_id)


@router.post(
    "/ai/resolve-conflicts",
    response_model=ConflictResolutionResponse,
    tags=["Conflicts"],
)
async def resolve_conflicts(
    request_body: ConflictResolutionRequest,
    request: Request,
    _: None = Depends(verify_api_key),
    service: ConflictService = Depends(get_conflict_service),
) -> ConflictResolutionResponse:
    """Mediate group disagreements and generate compromise options for member voting."""
    request_id = _extract_request_id(request)
    return service.resolve(request=request_body, request_id=request_id)


@router.post(
    "/ai/optimize-budget",
    response_model=BudgetOptimizationResponse,
    tags=["Budget"],
)
async def optimize_budget(
    request_body: BudgetOptimizationRequest,
    request: Request,
    _: None = Depends(verify_api_key),
    service: BudgetService = Depends(get_budget_service),
) -> BudgetOptimizationResponse:
    """Optimize trip expenses against group budget limits and evaluate per-member affordability."""
    request_id = _extract_request_id(request)
    return service.optimize(request=request_body, request_id=request_id)


@router.post(
    "/ai/modify-itinerary",
    response_model=ItineraryModificationResponse,
    tags=["Itinerary"],
)
async def modify_itinerary(
    request_body: ItineraryModificationRequest,
    request: Request,
    _: None = Depends(verify_api_key),
    service: ModificationService = Depends(get_modification_service),
) -> ItineraryModificationResponse:
    """Apply targeted modifications to an existing itinerary while preserving locked activities."""
    request_id = _extract_request_id(request)
    return service.modify(request=request_body, request_id=request_id)
