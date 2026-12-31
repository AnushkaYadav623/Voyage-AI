"""Schemas for itinerary generation, time slots, days, accommodation, and Gemini representations."""

from datetime import date
from pydantic import BaseModel, Field, model_validator


# ============================================================================
# Core Domain Models (Shared with Modification)
# ============================================================================

class TimeSlotActivity(BaseModel):
    """Activity details for a single time period (morning, afternoon, evening)."""

    activity: str = Field(..., description="Title or name of the scheduled activity")
    location: str = Field(..., description="Location, venue, or address")
    description: str = Field(..., description="Detailed activity description")
    estimated_duration_hours: float = Field(
        ..., ge=0, description="Estimated duration in hours"
    )
    estimated_cost: float = Field(
        ..., ge=0, description="Estimated total cost for the group in requested currency"
    )
    transport_suggestion: str | None = Field(
        default=None, description="Suggested transportation method to/from activity"
    )
    meal_suggestion: str | None = Field(
        default=None, description="Recommended dining options or meal notes"
    )
    leisure_suggestion: str | None = Field(
        default=None, description="Optional leisure or downtime suggestion"
    )


class ItineraryDay(BaseModel):
    """Structured itinerary for an individual day of travel."""

    day_number: int = Field(..., ge=1, description="Day index in sequence (1-indexed)")
    date: str = Field(..., description="Calendar date for this day (YYYY-MM-DD)")
    morning: TimeSlotActivity = Field(..., description="Morning slot activity")
    afternoon: TimeSlotActivity = Field(..., description="Afternoon slot activity")
    evening: TimeSlotActivity = Field(..., description="Evening slot activity")
    daily_estimated_cost: float = Field(
        ..., ge=0, description="Total estimated expenses for this day"
    )
    notes: str | None = Field(
        default=None, description="Daily tips, local custom notices, or logistics"
    )


class AccommodationSuggestion(BaseModel):
    """Suggested lodging option matching preferences and budget."""

    type: str = Field(..., description="Type of lodging (e.g. boutique hotel, vacation rental, hostel)")
    description: str = Field(..., description="Description and neighborhood information")
    estimated_nightly_cost: float = Field(
        ..., ge=0, description="Estimated cost per night in requested currency"
    )
    notes: str | None = Field(
        default=None, description="Booking tips, check-in policies, or location notes"
    )


class BudgetSummary(BaseModel):
    """Categorized financial summary calculated for the complete itinerary."""

    total_estimated_cost: float = Field(..., description="Sum of all estimated expenses")
    per_person_cost: float = Field(..., description="Estimated cost per traveler")
    accommodation_total: float = Field(..., description="Estimated total lodging cost")
    transport_total: float = Field(..., description="Estimated total local transportation cost")
    food_total: float = Field(..., description="Estimated total dining and food cost")
    activity_total: float = Field(..., description="Estimated total activities and admission fees")
    miscellaneous_total: float = Field(..., description="Estimated contingency/miscellaneous budget")
    budget_status: str = Field(
        ..., description="Budget status: 'under_budget', 'within_budget', or 'over_budget'"
    )
    budget_difference: float = Field(
        ..., description="Difference between maximum budget and total cost (positive = surplus, negative = deficit)"
    )


# ============================================================================
# Request Models
# ============================================================================

class ItineraryGenerationRequest(BaseModel):
    """Request payload to generate a full day-by-day travel itinerary."""

    trip_id: str = Field(..., description="Unique trip identifier")
    destination: str = Field(..., min_length=1, description="Destination city or region")
    country: str = Field(..., min_length=1, description="Destination country")
    start_date: date = Field(..., description="Trip start date")
    end_date: date = Field(..., description="Trip end date")
    duration_days: int = Field(..., ge=1, le=30, description="Total trip duration in days")
    num_travelers: int = Field(..., ge=1, le=50, description="Number of travelers")
    currency: str = Field(
        default="USD", min_length=3, max_length=3, description="3-letter ISO currency code"
    )
    min_budget: float = Field(ge=0, description="Minimum total trip budget")
    max_budget: float = Field(ge=0, description="Maximum total trip budget")
    interests: list[str] = Field(
        default_factory=list, description="Group travel interests"
    )
    activities: list[str] = Field(
        default_factory=list, description="Specific activities requested"
    )
    food_preferences: list[str] = Field(
        default_factory=list, description="Cuisines and dining preferences"
    )
    shopping_preferences: list[str] = Field(
        default_factory=list, description="Shopping interests and preferred experiences"
    )
    needs_alone_time: bool = Field(
        default=False, description="Whether members request planned time alone during the trip"
    )
    dietary_restrictions: list[str] = Field(
        default_factory=list, description="Dietary restrictions or allergies"
    )
    accommodation_preference: str | None = Field(
        default=None, description="Preferred style of accommodation"
    )
    transport_preference: str | None = Field(
        default=None, description="Preferred local transit mode"
    )
    constraints: list[str] = Field(
        default_factory=list, description="Physical or scheduling constraints"
    )

    @model_validator(mode="after")
    def validate_request_parameters(self) -> "ItineraryGenerationRequest":
        """Validate date chronology and budget consistency."""
        if self.start_date > self.end_date:
            raise ValueError(
                f"start_date ({self.start_date}) cannot be after end_date ({self.end_date})"
            )
        if self.min_budget > self.max_budget:
            raise ValueError(
                f"min_budget ({self.min_budget}) cannot exceed max_budget ({self.max_budget})"
            )
        return self


# ============================================================================
# Gemini Structured Output Schemas
# ============================================================================

class GeminiTimeSlot(BaseModel):
    """Gemini output schema for an individual time slot activity."""

    activity: str = Field(..., description="Title or name of the scheduled activity")
    location: str = Field(..., description="Location or venue")
    description: str = Field(..., description="Detailed description")
    estimated_duration_hours: float = Field(..., ge=0, description="Duration in hours")
    estimated_cost: float = Field(..., ge=0, description="Estimated total cost")
    transport_suggestion: str | None = Field(default=None, description="Transit suggestion")
    meal_suggestion: str | None = Field(default=None, description="Meal suggestion")
    leisure_suggestion: str | None = Field(default=None, description="Leisure suggestion")


class GeminiItineraryDay(BaseModel):
    """Gemini output schema for a single day of travel."""

    day_number: int = Field(..., ge=1, description="Day number")
    date: str = Field(..., description="Date (YYYY-MM-DD)")
    morning: GeminiTimeSlot = Field(..., description="Morning activity")
    afternoon: GeminiTimeSlot = Field(..., description="Afternoon activity")
    evening: GeminiTimeSlot = Field(..., description="Evening activity")
    daily_estimated_cost: float = Field(..., ge=0, description="Daily estimated cost")
    notes: str | None = Field(default=None, description="Daily notes or tips")


class GeminiAccommodation(BaseModel):
    """Gemini output schema for lodging suggestions."""

    type: str = Field(..., description="Lodging type")
    description: str = Field(..., description="Lodging description")
    estimated_nightly_cost: float = Field(..., ge=0, description="Nightly rate")
    notes: str | None = Field(default=None, description="Lodging notes")


class GeminiItinerary(BaseModel):
    """Root Gemini structured output schema for generated itinerary."""

    days: list[GeminiItineraryDay] = Field(..., description="Day-by-day itinerary plans")
    accommodation_suggestions: list[GeminiAccommodation] = Field(
        ..., description="Recommended accommodation options"
    )
    planning_notes: list[str] = Field(..., description="Logistical and seasonal planning notes")
    assumptions: list[str] = Field(..., description="Key pricing and availability assumptions")


# ============================================================================
# API Response Models
# ============================================================================

class ItineraryGenerationResponse(BaseModel):
    """Complete API response for generated itinerary with calculated budget summary."""

    request_id: str
    trip_id: str
    destination: str
    country: str
    duration_days: int
    days: list[ItineraryDay]
    accommodation_suggestions: list[AccommodationSuggestion]
    budget_summary: BudgetSummary
    planning_notes: list[str]
    assumptions: list[str]
    disclaimer: str
    generated_at: str
