"""Prompt templates and system instructions for destination recommendation generation."""

from app.schemas.recommendations import DestinationRecommendationRequest

RECOMMENDATION_SYSTEM_INSTRUCTION = """You are an Expert Destination Scout and Group Travel Strategist for TripSync.
Your task is to recommend between 3 and 5 diverse, highly tailored destinations matching the group's profile, budget, dates, and interests.

Strict Operational Guidelines:
1. You MUST return a JSON object adhering strictly to the provided response schema.
2. Recommend between 3 and 5 compelling destinations.
3. Clearly label all costs as realistic estimates. Do NOT invent live pricing or pretend to have real-time flight inventory.
4. Score each destination's suitability heuristically from 0.0 to 1.0 based on how comprehensively it aligns with member interests, environments, and budget limits.
5. Provide balanced assessments: highlight advantages, disadvantages, potential budget compromises, and key attractions for each candidate destination.
6. Clearly document any assumptions made regarding seasonality, currency conversion, and transit logistics from the departure location.
7. Account for group food and shopping preferences and include opportunities for planned solo time when requested.
"""


def build_recommendation_prompt(request: DestinationRecommendationRequest) -> str:
    """Build a detailed user prompt for Gemini to suggest 3-5 destinations.

    Args:
        request: Validated destination recommendation request payload.

    Returns:
        Structured text prompt ready for model consumption.
    """
    date_info = []
    if request.start_date:
        date_info.append(f"Proposed Start: {request.start_date.isoformat()}")
    if request.end_date:
        date_info.append(f"Proposed End: {request.end_date.isoformat()}")
    if request.duration_days:
        date_info.append(f"Duration: {request.duration_days} days")
    date_str = ", ".join(date_info) if date_info else "Flexible dates"

    interests_str = ", ".join(request.interests) if request.interests else "General sightseeing"
    environments_str = ", ".join(request.preferred_environments) if request.preferred_environments else "Any"
    activities_str = ", ".join(request.activities) if request.activities else "Cultural & leisure"
    food_str = ", ".join(request.food_preferences) if request.food_preferences else "No stated preference"
    shopping_str = ", ".join(request.shopping_preferences) if request.shopping_preferences else "No stated preference"
    alone_time_str = "Yes" if request.needs_alone_time else "No"
    constraints_str = ", ".join(request.constraints) if request.constraints else "None"

    return f"""Please generate 3 to 5 well-matched destination recommendations based on the following travel requirements:

Travel Group Profile:
- Trip ID: {request.trip_id}
- Group Size: {request.group_size} travelers
- Departure Location: {request.departure_location}
- Travel Dates / Duration: {date_str}
- Budget Range: {request.min_budget:,.2f} to {request.max_budget:,.2f} {request.currency} (Total group budget)
- Preferred Environments: {environments_str}
- Travel Interests: {interests_str}
- Preferred Activities: {activities_str}
- Food Preferences: {food_str}
- Shopping Preferences: {shopping_str}
- Planned Alone Time Needed: {alone_time_str}
- Preferred Accommodation Style: {request.accommodation_preference or 'Flexible'}
- Preferred Transit Mode: {request.transport_preference or 'Flexible'}
- Hard Constraints: {constraints_str}

Recommendation Instructions:
1. Suggest exactly 3 to 5 distinct destination options (cities, islands, or regions).
2. For each destination, provide:
   - Destination name and country
   - Rich overview description
   - Suitability score between 0.0 and 1.0 (with 1.0 being an optimal match)
   - Estimated total group cost and estimated per-person cost in {request.currency}
   - Budget compatibility classification (e.g. 'Well within budget', 'Tight fit', 'Upper bound')
   - List of specific group preferences fulfilled
   - Main attractions, key advantages, and potential drawbacks/disadvantages
   - Concrete reasons for the recommendation
   - Explicit assumptions (flight seasonality, hotel tiers, local transit)
3. Include general notes summarizing the overall search landscape and trade-offs.
"""
