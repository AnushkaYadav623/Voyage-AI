"""Schemas for member preference aggregation and group analysis."""

from datetime import date
from pydantic import BaseModel, Field, model_validator


# ============================================================================
# Request Models
# ============================================================================

class MemberPreference(BaseModel):
    """Preferences and constraints specified by an individual trip member."""

    member_id: str = Field(..., description="Unique member identifier")
    min_budget: float | None = Field(
        default=None, ge=0, description="Minimum preferred budget in specified currency"
    )
    max_budget: float | None = Field(
        default=None, ge=0, description="Maximum preferred budget in specified currency"
    )
    available_from: date | None = Field(
        default=None, description="Earliest availability start date"
    )
    available_to: date | None = Field(
        default=None, description="Latest availability end date"
    )
    preferred_destinations: list[str] = Field(
        default_factory=list, description="List of preferred destinations"
    )
    interests: list[str] = Field(
        default_factory=list, description="Travel interests (e.g. nature, nightlife, history)"
    )
    food_preferences: list[str] = Field(
        default_factory=list, description="Culinary preferences and cuisines liked"
    )
    shopping_preferences: list[str] = Field(
        default_factory=list, description="Shopping interests and preferred shopping experiences"
    )
    needs_alone_time: bool = Field(
        default=False, description="Whether the member needs planned solo time during the trip"
    )
    dietary_restrictions: list[str] = Field(
        default_factory=list, description="Dietary restrictions and allergies"
    )
    accommodation_preference: str | None = Field(
        default=None, description="Preferred accommodation type (e.g. hotel, hostel, villa)"
    )
    transport_preference: str | None = Field(
        default=None, description="Preferred transportation mode (e.g. flight, train, rental car)"
    )
    activities_liked: list[str] = Field(
        default_factory=list, description="Specific activities the member enjoys"
    )
    activities_to_avoid: list[str] = Field(
        default_factory=list, description="Activities the member prefers to avoid"
    )

    @model_validator(mode="after")
    def validate_budget_and_dates(self) -> "MemberPreference":
        """Ensure min_budget <= max_budget and available_from <= available_to."""
        if self.min_budget is not None and self.max_budget is not None:
            if self.min_budget > self.max_budget:
                raise ValueError(
                    f"min_budget ({self.min_budget}) cannot exceed max_budget ({self.max_budget})"
                )
        if self.available_from is not None and self.available_to is not None:
            if self.available_from > self.available_to:
                raise ValueError(
                    f"available_from ({self.available_from}) cannot be after available_to ({self.available_to})"
                )
        return self


class PreferenceAnalysisRequest(BaseModel):
    """Payload for group preference analysis and feasibility assessment."""

    trip_id: str = Field(..., description="Unique trip identifier")
    group_size: int = Field(..., ge=2, le=50, description="Total number of travelers")
    currency: str = Field(
        default="USD", min_length=3, max_length=3, description="3-letter ISO currency code"
    )
    departure_location: str = Field(
        ..., min_length=1, description="Primary origin / departure city"
    )
    start_date: date | None = Field(default=None, description="Target trip start date")
    end_date: date | None = Field(default=None, description="Target trip end date")
    duration_days: int | None = Field(
        default=None, ge=1, le=30, description="Trip duration in days"
    )
    members: list[MemberPreference] = Field(
        ..., min_length=2, description="List of preferences for each member in the group"
    )

    @model_validator(mode="after")
    def validate_request_consistency(self) -> "PreferenceAnalysisRequest":
        """Validate trip dates and group size constraints."""
        if self.start_date is not None and self.end_date is not None:
            if self.start_date > self.end_date:
                raise ValueError(
                    f"start_date ({self.start_date}) cannot be after end_date ({self.end_date})"
                )
        if len(self.members) > self.group_size:
            raise ValueError(
                f"Number of member preferences ({len(self.members)}) cannot exceed group_size ({self.group_size})"
            )
        return self


# ============================================================================
# Gemini Structured Output Schemas
# ============================================================================

class GeminiCommonPreference(BaseModel):
    """Common preference identified across group members."""

    category: str = Field(..., description="Preference category (e.g. food, activity, accommodation)")
    items: list[str] = Field(..., description="Specific preference items shared by the group")


class GeminiConflict(BaseModel):
    """Conflict identified between group preferences."""

    category: str = Field(..., description="Conflict category (e.g. budget, dates, activities)")
    description: str = Field(..., description="Description of the conflicting preferences")
    affected_member_ids: list[str] = Field(..., description="IDs of members involved in the conflict")
    severity: str = Field(..., description="Severity level: low, medium, or high")


class GeminiFeasibility(BaseModel):
    """Feasibility assessment generated by Gemini."""

    is_feasible: bool = Field(..., description="Whether the group trip is practically feasible")
    confidence: str = Field(..., description="Confidence rating: low, medium, or high")
    details: str = Field(..., description="Detailed explanation of the feasibility assessment")
    challenges: list[str] = Field(..., description="Key challenges or obstacles identified")


class GeminiPreferenceAnalysis(BaseModel):
    """Root structured response schema returned by Gemini for preference analysis."""

    group_summary: str = Field(..., description="Executive summary of the group's dynamics and preferences")
    overall_travel_style: str = Field(..., description="Overall style of travel (e.g. adventure, relaxation, budget)")
    common_interests: list[str] = Field(..., description="Interests shared across members")
    common_preferences: list[GeminiCommonPreference] = Field(..., description="Group-wide common preferences")
    common_constraints: list[str] = Field(..., description="Shared constraints (e.g. dietary, mobility, timeline)")
    conflicting_preferences: list[GeminiConflict] = Field(..., description="Identified preference conflicts")
    feasibility: GeminiFeasibility = Field(..., description="Overall feasibility evaluation")
    suggested_next_steps: list[str] = Field(..., description="Recommended actions for the group")
    assumptions: list[str] = Field(..., description="Key assumptions made during analysis")


# ============================================================================
# API Response Models
# ============================================================================

class CommonPreference(BaseModel):
    """Enriched common preference including member participation counts."""

    category: str
    items: list[str]
    member_count: int
    total_members: int


class ConflictingPreference(BaseModel):
    """Preference conflict details with severity classification."""

    category: str
    description: str
    affected_member_ids: list[str]
    severity: str  # low, medium, high


class FeasibilityAssessment(BaseModel):
    """Assessment of trip feasibility based on aggregate preferences and constraints."""

    is_feasible: bool
    confidence: str
    details: str
    challenges: list[str]


class BudgetOverlap(BaseModel):
    """Calculated overlapping budget range among members."""

    min_budget: float | None
    max_budget: float | None
    has_overlap: bool
    details: str


class DateOverlap(BaseModel):
    """Calculated overlapping availability date window among members."""

    start_date: date | None
    end_date: date | None
    has_overlap: bool
    details: str


class PreferenceAnalysisResponse(BaseModel):
    """Comprehensive API response for group preference analysis."""

    request_id: str
    trip_id: str
    group_summary: str
    overall_travel_style: str
    common_interests: list[str]
    common_preferences: list[CommonPreference]
    common_constraints: list[str]
    budget_overlap: BudgetOverlap
    date_overlap: DateOverlap
    conflicting_preferences: list[ConflictingPreference]
    feasibility: FeasibilityAssessment
    suggested_next_steps: list[str]
    assumptions: list[str]
    generated_at: str
