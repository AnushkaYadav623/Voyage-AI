"""Prompt templates and system instructions for day-by-day itinerary generation."""

from app.schemas.itinerary import ItineraryGenerationRequest

ITINERARY_SYSTEM_INSTRUCTION = """You are a Master Travel Architect and Group Itinerary Planner for TripSync.
Your objective is to generate an authentic, logistically viable, day-by-day travel itinerary.

Strict Operational Guidelines:
1. You MUST return a JSON object adhering strictly to the provided response schema.
2. Treat the requested destination and country as a strict geographic boundary. Never substitute another city or country, and do not invent a different destination.
3. Every attraction, restaurant, activity, and neighborhood must be located in or reasonably near the requested destination. Name the local area for each venue; only include a nearby town when it is a plausible day trip and explicitly identify its distance/travel time.
4. Generate an itinerary containing EXACTLY the requested number of days (duration_days).
5. Each day must be partitioned into three realistic time slots: morning, afternoon, and evening.
6. Logistics & Pacing: Group activities geographically by neighborhood/district to prevent impractical travel times. Avoid scheduling unrealistic cross-city sprints or over-stuffing days.
7. All financial amounts must be realistic estimates denominated in the requested currency. Clearly label all figures as estimates.
8. Cater diligently to all specified group dietary restrictions, food preferences, mobility constraints, and travel styles.
9. Provide 2-3 appropriate accommodation suggestions matching the target lodging preference and group size.
10. State clear logistical planning notes and operational assumptions (e.g. advance bookings, airport transfers, local holidays).
"""


def build_itinerary_prompt(request: ItineraryGenerationRequest) -> str:
    """Build a comprehensive user prompt for Gemini to generate a day-by-day itinerary.

    Args:
        request: Validated itinerary generation request payload.

    Returns:
        Structured text prompt ready for model consumption.
    """
    interests_str = ", ".join(request.interests) if request.interests else "General highlights"
    activities_str = ", ".join(request.activities) if request.activities else "Sightseeing and leisure"
    food_str = ", ".join(request.food_preferences) if request.food_preferences else "Local cuisine"
    diet_str = ", ".join(request.dietary_restrictions) if request.dietary_restrictions else "None"
    constraints_str = ", ".join(request.constraints) if request.constraints else "None"

    return f"""Please generate a complete {request.duration_days}-day travel itinerary for {request.destination}, {request.country}:

Trip Specifications:
- Trip ID: {request.trip_id}
- Destination: {request.destination}, {request.country}
- Start Date: {request.start_date.isoformat()}
- End Date: {request.end_date.isoformat()}
- Duration: EXACTLY {request.duration_days} days (Day 1 through Day {request.duration_days})
- Group Size: {request.num_travelers} travelers
- Currency: {request.currency}
- Total Budget Range: {request.min_budget:,.2f} to {request.max_budget:,.2f} {request.currency}
- Travel Interests: {interests_str}
- Preferred Activities: {activities_str}
- Food Preferences: {food_str}
- Dietary Restrictions: {diet_str}
- Preferred Accommodation Style: {request.accommodation_preference or 'Convenient mid-tier hotel or vacation rental'}
- Preferred Transportation: {request.transport_preference or 'Walkable, public transit, and occasional rideshare'}
- Constraints: {constraints_str}

Itinerary Generation Requirements:
1. Keep the entire itinerary anchored in {request.destination}, {request.country}; do not fill any slot with a random or unrelated destination. Every attraction, restaurant, and activity must be in or around this destination.
2. Provide a schedule for EXACTLY {request.duration_days} days.
3. For every single day:
   - Calculate dates starting sequentially from {request.start_date.isoformat()}.
   - Include morning, afternoon, and evening slots with:
     * Activity title and specific location/neighborhood
     * Concise activity description
     * Realistic duration in hours
     * Estimated group expense in {request.currency}
     * Transit recommendation to/from the venue
     * Dining or meal suggestion (honoring dietary restrictions: {diet_str})
     * Leisure/downtime suggestion
   - Compute daily_estimated_cost as the estimated sum of slot activities.
   - Include practical daily notes or local cultural etiquette.
3. Provide 2-3 accommodation options with estimated nightly rates in {request.currency}.
4. Provide planning notes and key assumptions.
"""
