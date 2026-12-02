"""Schemas for destination recommendation requests, responses, and Gemini structures."""

from datetime import date
from pydantic import BaseModel, Field, model_validator


# ============================================================================
# Request Models
# ============================================================================

class MemberRecommendationPreference(BaseModel):
    """Individual member criteria retained for personalized group recommendations."""

    member_name: str = Field(..., description="Name of the member whose preferences these are")
    preferred_destinations: list[str] = Field(default_factory=list)
    travel_style: str | None = Field(default=None, description="Travel pace or style")
    interests: list[str] = Field(default_factory=list)
    min_budget: float | None = Field(default=None, ge=0)
    max_budget: float | None = Field(default=None, ge=0)
    date_constraints: list[str] = Field(default_factory=list)
    food_preferences: str | None = None
    accommodation_preference: str | None = None
    transport_preference: str | None = None


class DestinationRecommendationRequest(BaseModel):
    """Input payload for generating destination recommendations."""

    trip_id: str = Field(..., description="Unique trip identifier")
    group_size: int = Field(default=1, ge=1, le=50, description="Number of travelers")
    currency: str = Field(
        default="USD", min_length=3, max_length=3, description="3-letter ISO currency code"
    )
    departure_location: str = Field(
        ..., min_length=1, description="Departure location or origin city"
    )
    start_date: date | None = Field(default=None, description="Proposed trip start date")
    end_date: date | None = Field(default=None, description="Proposed trip end date")
    duration_days: int | None = Field(
        default=None, ge=1, le=30, description="Estimated duration in days"
    )
    min_budget: float = Field(ge=0, description="Minimum total trip budget")
    max_budget: float = Field(ge=0, description="Maximum total trip budget")
    interests: list[str] = Field(
        default_factory=list, description="Travel interests (e.g. culture, food, beaches)"
    )
    preferred_environments: list[str] = Field(
        default_factory=list, description="Desired environments (e.g. coastal, mountainous, urban)"
    )
    member_preferences: list[MemberRecommendationPreference] = Field(
        default_factory=list, description="Individual group member destinations, styles, interests, budgets, and dates"
    )
    activities: list[str] = Field(
        default_factory=list, description="Preferred activities (e.g. hiking, museum tours, scuba diving)"
    )
    accommodation_preference: str | None = Field(
        default=None, description="Preferred style of accommodation"
    )
    transport_preference: str | None = Field(
        default=None, description="Preferred transportation mode"
    )
    constraints: list[str] = Field(
        default_factory=list, description="Specific group constraints or requirements"
    )

    @model_validator(mode="after")
    def validate_budget_and_dates(self) -> "DestinationRecommendationRequest":
        """Validate budget ranges and dates consistency."""
        if self.min_budget > self.max_budget:
            raise ValueError(
                f"min_budget ({self.min_budget}) cannot exceed max_budget ({self.max_budget})"
            )
        if self.start_date is not None and self.end_date is not None:
            if self.start_date > self.end_date:
                raise ValueError(
                    f"start_date ({self.start_date}) cannot be after end_date ({self.end_date})"
                )
        return self


# ============================================================================
# Gemini Structured Output Schemas
# ============================================================================

class GeminiDestination(BaseModel):
    """Individual destination recommendation schema from Gemini."""

    name: str = Field(..., description="Destination city or region name")
    country: str = Field(..., description="Country name")
    description: str = Field(..., description="Overview description of the destination")
    suitability_score: float = Field(
        ..., ge=0.0, le=1.0, description="Suitability score between 0.0 and 1.0"
    )
    estimated_total_cost: float = Field(
        ..., ge=0.0, description="Estimated total group cost in requested currency"
    )
    estimated_per_person_cost: float = Field(
        ..., ge=0.0, description="Estimated cost per traveler in requested currency"
    )
    budget_compatibility: str = Field(
        ..., description="Budget compatibility summary (e.g. well within budget, tight budget, luxury fit)"
    )
    preference_match_details: list[str] = Field(
        ..., description="Specific preferences matched by this destination"
    )
    main_attractions: list[str] = Field(
        ..., description="Top attractions or points of interest"
    )
    advantages: list[str] = Field(
        ..., description="Key advantages for this group"
    )
    disadvantages: list[str] = Field(
        ..., description="Potential drawbacks or compromises"
    )
    reasons: list[str] = Field(
        ..., description="Reasons why this destination was recommended"
    )
    assumptions: list[str] = Field(
        ..., description="Assumptions made regarding pricing, seasonality, or logistics"
    )


class GeminiDestinationRecommendation(BaseModel):
    """Root structured response schema returned by Gemini for destination recommendations."""

    recommendations: list[GeminiDestination] = Field(
        ..., description="List of recommended destinations"
    )
    general_notes: str = Field(
        ..., description="General observations regarding the group's search criteria"
    )


# ============================================================================
# API Response Models
# ============================================================================

class DestinationRecommendation(BaseModel):
    """Destination recommendation presented to API clients."""

    name: str
    country: str
    description: str
    suitability_score: float
    suitability_label: str  # Low, Moderate, Suitable, Highly Suitable
    estimated_total_cost: float
    estimated_per_person_cost: float
    budget_compatibility: str
    preference_match_details: list[str]
    main_attractions: list[str]
    advantages: list[str]
    disadvantages: list[str]
    reasons: list[str]
    assumptions: list[str]


class DestinationRecommendationResponse(BaseModel):
    """Top-level destination recommendation API response."""

    request_id: str
    trip_id: str
    recommendations: list[DestinationRecommendation]
    group_size: int
    currency: str
    disclaimer: str
    generated_at: str
