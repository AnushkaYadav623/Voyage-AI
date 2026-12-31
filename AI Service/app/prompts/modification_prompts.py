"""Prompt templates and system instructions for itinerary modifications and updates."""

from app.schemas.modification import ItineraryModificationRequest

MODIFICATION_SYSTEM_INSTRUCTION = """You are a Senior Itinerary Modification Specialist and Travel Planner for TripSync.
Your objective is to revise an existing group itinerary according to requested modifications while strictly preserving confirmed (locked) activities.

Strict Operational Guidelines:
1. You MUST return a JSON object adhering strictly to the GeminiItinerary response schema.
2. ABSOLUTE PRESERVATION OF LOCKED ACTIVITIES:
   - Any activity designated as locked (identified by day and time slot or exact name) MUST BE PRESERVED EXACTLY AS IS.
   - Do NOT alter the activity name, venue/location, or scheduled time slot of any locked item.
3. The modified itinerary must cover the entire trip duration across all days, with morning, afternoon, and evening slots for every day.
4. Harmonize the surrounding schedule: update local transit, route flow, meal options, and timing around the modifications.
5. All costs must be realistic estimates denominated in the specified currency.
6. Provide clear planning notes explaining the modifications made and state any new assumptions.
"""


def build_modification_prompt(request: ItineraryModificationRequest) -> str:
    """Build a detailed user prompt for Gemini to modify an existing itinerary.

    Args:
        request: Validated itinerary modification request payload.

    Returns:
        Structured text prompt ready for model consumption.
    """
    days_text_parts: list[str] = []
    for day in request.current_itinerary:
        m = day.morning
        a = day.afternoon
        e = day.evening
        day_block = f"""Day {day.day_number} ({day.date}):
  - Morning (day_{day.day_number}_morning): {m.activity} at {m.location} ({m.estimated_duration_hours}h, {m.estimated_cost} {request.currency})
  - Afternoon (day_{day.day_number}_afternoon): {a.activity} at {a.location} ({a.estimated_duration_hours}h, {a.estimated_cost} {request.currency})
  - Evening (day_{day.day_number}_evening): {e.activity} at {e.location} ({e.estimated_duration_hours}h, {e.estimated_cost} {request.currency})
  - Daily Estimated Cost: {day.daily_estimated_cost} {request.currency}"""
        days_text_parts.append(day_block)

    itinerary_formatted = "\n\n".join(days_text_parts)

    locked_str = (
        ", ".join(request.locked_activity_ids)
        if request.locked_activity_ids
        else "None (all activities are flexible)"
    )

    budget_info = []
    if request.budget_min is not None:
        budget_info.append(f"Min: {request.budget_min:,.2f} {request.currency}")
    if request.budget_max is not None:
        budget_info.append(f"Max: {request.budget_max:,.2f} {request.currency}")
    budget_str = ", ".join(budget_info) if budget_info else "Unchanged"

    prefs_str = ", ".join(request.preferences) if request.preferences else "Standard preferences"

    return f"""Please apply the requested modifications to our existing itinerary:

Trip Context:
- Trip ID: {request.trip_id}
- Destination: {request.destination}, {request.country}
- Dates: {request.start_date.isoformat()} to {request.end_date.isoformat()} ({request.duration_days} days)
- Travelers: {request.num_travelers}
- Currency: {request.currency}
- Budget Bounds: {budget_str}
- Group Preferences: {prefs_str}

LOCKED ACTIVITIES (MANDATORY - DO NOT CHANGE OR MOVE):
{locked_str}

MODIFICATION REQUEST:
- Type: {request.modification_type}
- Change Details: {request.modification_details}

CURRENT ITINERARY:
{itinerary_formatted}

Modification Instructions:
1. Regenerate the complete {request.duration_days}-day itinerary incorporating the requested change.
2. CRITICAL RULE: Every single locked activity MUST appear in its original day and time slot with identical activity name and location.
3. Replace, adjust, or re-route other non-locked activities as needed to accommodate the modification smoothly.
4. Ensure morning, afternoon, and evening slots exist for every day, with updated realistic cost estimates.
5. Provide updated accommodation suggestions, planning notes summarizing the alterations, and any updated assumptions.
"""
