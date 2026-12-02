"""Prompt templates and system instructions for destination recommendation generation."""

from app.schemas.recommendations import DestinationRecommendationRequest

RECOMMENDATION_SYSTEM_INSTRUCTION = """You are an Expert Destination Scout and Group Travel Strategist for TripSync.
Your task is to recommend between 3 and 5 diverse, highly tailored destinations matching the group's profile, budget, dates, and interests.

Strict Operational Guidelines:
1. You MUST return a JSON object adhering strictly to the provided response schema.
2. Recommend between 3 and 5 compelling destinations.
3. Clearly label all costs as realistic estimates. Do NOT invent live pricing or pretend to have real-time flight inventory.
4. Prioritize destinations explicitly named in member wishlists. Include direct Group Wishlist Matches as well as Similar-Vibe Matches when members' interests, travel styles, and budgets make those a stronger group compromise.
5. In preference_match_details, identify the match category and name the member(s) and exact preferences that support each recommendation. Never present an inferred preference as a direct wishlist request.
6. Score each destination's suitability heuristically from 0.0 to 1.0 based on alignment with member interests, travel styles, dates, and budget limits.
7. Provide balanced assessments: highlight advantages, disadvantages, potential budget compromises, and key attractions for each candidate destination.
8. Clearly document any assumptions made regarding seasonality, currency conversion, and transit logistics from the departure location.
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
    constraints_str = ", ".join(request.constraints) if request.constraints else "None"
    if request.member_preferences:
        member_profiles = "\n".join(
            "- {name}: wishlist={destinations}; travel style/vibe={style}; interests={interests}; "
            "budget={minimum} to {maximum} {currency}; available dates={dates}; food={food}; "
            "accommodation={accommodation}; transport={transport}".format(
                name=member.member_name,
                destinations=", ".join(member.preferred_destinations) or "not specified",
                style=member.travel_style or "not specified",
                interests=", ".join(member.interests) or "not specified",
                minimum=f"{member.min_budget:,.2f}" if member.min_budget is not None else "not specified",
                maximum=f"{member.max_budget:,.2f}" if member.max_budget is not None else "not specified",
                currency=request.currency,
                dates=", ".join(member.date_constraints) or "not specified",
                food=member.food_preferences or "not specified",
                accommodation=member.accommodation_preference or "not specified",
                transport=member.transport_preference or "not specified",
            )
            for member in request.member_preferences
        )
    else:
        member_profiles = "Individual member profiles were not supplied."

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
- Preferred Accommodation Style: {request.accommodation_preference or 'Flexible'}
- Preferred Transit Mode: {request.transport_preference or 'Flexible'}
- Hard Constraints: {constraints_str}
- Individual Member Preferences (use these exact names and details):
{member_profiles}

Recommendation Instructions:
1. Suggest exactly 3 to 5 distinct destination options (cities, islands, or regions).
2. Prioritize every feasible destination named in member wishlists. Include both:
   - Group Wishlist Matches: places directly mentioned by one or more members.
   - Similar-Vibe Matches: places not directly requested but fitting the group's combined mood/travel styles, interests, budget, and dates.
   Include at least one of each category when the supplied preferences make both possible; preserve the category distinction in preference_match_details.
   For every match, clearly state which named member(s), wishlist destination(s), styles, interests, budget range, or date constraints it matches.
3. For each destination, provide:
   - Destination name and country
   - Rich overview description
   - Suitability score between 0.0 and 1.0 (with 1.0 being an optimal match)
   - Estimated total group cost and estimated per-person cost in {request.currency}
   - Budget compatibility classification (e.g. 'Well within budget', 'Tight fit', 'Upper bound')
   - preference_match_details beginning with "Group Wishlist Match:" or "Similar-Vibe Match:" and explaining the specific member preferences fulfilled
   - Main attractions, key advantages, and potential drawbacks/disadvantages
   - Concrete reasons for the recommendation
   - Explicit assumptions (flight seasonality, hotel tiers, local transit)
4. Include general notes summarizing the overall search landscape and trade-offs.
"""
