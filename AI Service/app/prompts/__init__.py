"""Prompt templates and system instructions for TripSync AI."""

from app.prompts.budget_prompts import (
    BUDGET_SYSTEM_INSTRUCTION,
    build_budget_prompt,
)
from app.prompts.conflict_prompts import (
    CONFLICT_SYSTEM_INSTRUCTION,
    build_conflict_prompt,
)
from app.prompts.itinerary_prompts import (
    ITINERARY_SYSTEM_INSTRUCTION,
    build_itinerary_prompt,
)
from app.prompts.modification_prompts import (
    MODIFICATION_SYSTEM_INSTRUCTION,
    build_modification_prompt,
)
from app.prompts.preference_prompts import (
    PREFERENCE_SYSTEM_INSTRUCTION,
    build_preference_prompt,
)
from app.prompts.recommendation_prompts import (
    RECOMMENDATION_SYSTEM_INSTRUCTION,
    build_recommendation_prompt,
)

__all__ = [
    "PREFERENCE_SYSTEM_INSTRUCTION",
    "build_preference_prompt",
    "RECOMMENDATION_SYSTEM_INSTRUCTION",
    "build_recommendation_prompt",
    "ITINERARY_SYSTEM_INSTRUCTION",
    "build_itinerary_prompt",
    "CONFLICT_SYSTEM_INSTRUCTION",
    "build_conflict_prompt",
    "BUDGET_SYSTEM_INSTRUCTION",
    "build_budget_prompt",
    "MODIFICATION_SYSTEM_INSTRUCTION",
    "build_modification_prompt",
]
