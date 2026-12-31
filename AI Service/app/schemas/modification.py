"""Schemas for itinerary modification requests, incremental edits, and preservation of locked items."""

from datetime import date
from pydantic import BaseModel, Field, model_validator
from app.schemas.itinerary import (
    BudgetSummary,
    GeminiItinerary,
    GeminiItineraryDay,
    ItineraryDay,
    TimeSlotActivity,
)

VALID_MODIFICATION_TYPES: frozenset[str] = frozenset(
    {
        "budget_change",
        "date_change",
        "add_activity",
        "remove_activity",
        "change_accommodation",
        "change_transport",
        "replace_activity",
        "destination_change",
        "duration_change",
    }
)


# ============================================================================
# Request Models
# ============================================================================

class ItineraryModificationRequest(BaseModel):
    """Payload requesting targeted modifications to an existing itinerary."""

    trip_id: str = Field(..., description="Unique trip identifier")
    destination: str = Field(..., min_length=1, description="Destination city or region")
    country: str = Field(..., min_length=1, description="Destination country")
    duration_days: int = Field(..., ge=1, le=30, description="Duration in days")
    start_date: date = Field(..., description="Trip start date")
    end_date: date = Field(..., description="Trip end date")
    num_travelers: int = Field(..., ge=1, le=50, description="Number of travelers")
    currency: str = Field(default="USD", description="3-letter currency code")
    current_itinerary: list[ItineraryDay] = Field(
        ..., min_length=1, description="Existing daily schedule to modify"
    )
    locked_activity_ids: list[str] = Field(
        default_factory=list,
        description="IDs of activities confirmed by the group that must remain intact",
    )
    modification_type: str = Field(
        ...,
        description=(
            "Type of modification: budget_change, date_change, add_activity, remove_activity, "
            "change_accommodation, change_transport, replace_activity, destination_change, duration_change"
        ),
    )
    modification_details: str = Field(
        ..., min_length=1, description="Detailed instructions specifying what to alter"
    )
    budget_min: float | None = Field(
        default=None, ge=0, description="Updated minimum budget ceiling if applicable"
    )
    budget_max: float | None = Field(
        default=None, ge=0, description="Updated maximum budget ceiling if applicable"
    )
    preferences: list[str] = Field(
        default_factory=list, description="Additional user preferences or constraints"
    )

    @model_validator(mode="after")
    def validate_modification_request(self) -> "ItineraryModificationRequest":
        """Validate date ordering, non-empty itinerary, modification type, and budget limits."""
        if self.start_date > self.end_date:
            raise ValueError(
                f"start_date ({self.start_date}) cannot be after end_date ({self.end_date})"
            )
        if not self.current_itinerary:
            raise ValueError("current_itinerary must not be empty")
        if self.modification_type not in VALID_MODIFICATION_TYPES:
            raise ValueError(
                f"Invalid modification_type '{self.modification_type}'. "
                f"Must be one of: {sorted(VALID_MODIFICATION_TYPES)}"
            )
        if self.budget_min is not None and self.budget_max is not None:
            if self.budget_min > self.budget_max:
                raise ValueError(
                    f"budget_min ({self.budget_min}) cannot exceed budget_max ({self.budget_max})"
                )
        return self


# ============================================================================
# API Response Models
# ============================================================================

class ModificationChange(BaseModel):
    """Specific line item diff indicating what activity changed and why."""

    day_number: int = Field(..., description="Day number where change took place")
    time_slot: str = Field(..., description="Slot altered: morning, afternoon, or evening")
    original_activity: str | None = Field(
        default=None, description="Previous activity title before modification"
    )
    new_activity: str = Field(..., description="New activity scheduled")
    reason: str = Field(..., description="Explanation of why this modification was applied")


class ItineraryModificationResponse(BaseModel):
    """Result payload after applying modifications while honoring locked activities."""

    request_id: str
    trip_id: str
    modified_itinerary: list[ItineraryDay]
    changes_made: list[ModificationChange]
    budget_summary: BudgetSummary
    new_conflicts: list[str]
    preserved_locked_activities: list[str]
    disclaimer: str
    assumptions: list[str]
    generated_at: str


__all__ = [
    "ItineraryModificationRequest",
    "ModificationChange",
    "ItineraryModificationResponse",
    "VALID_MODIFICATION_TYPES",
    "GeminiItinerary",
    "GeminiItineraryDay",
]
