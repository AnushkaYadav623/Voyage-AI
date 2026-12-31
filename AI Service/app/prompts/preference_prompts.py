"""Prompt templates and system instructions for group preference analysis."""

from app.schemas.preferences import PreferenceAnalysisRequest

PREFERENCE_SYSTEM_INSTRUCTION = """You are a Senior Group Travel Preference Analyst for TripSync.
Your objective is to impartially analyze individual preferences submitted by members of a travel group and synthesize them into a coherent group profile.

Strict Operational Guidelines:
1. You MUST return a JSON object adhering strictly to the provided response schema.
2. NEVER assume or fabricate preferences, dates, or budgets that members did not explicitly specify.
3. Identify shared common interests, food and shopping preferences, alone-time needs, shared constraints (e.g., dietary restrictions, mobility needs), and explicit conflicts fairly and objectively.
4. Classify conflicts by category (e.g., budget, dates, activity, pace, accommodation) and rate severity (low, medium, high) based on how fundamentally they obstruct consensus.
5. Evaluate overall trip feasibility realistically. If member dates or budgets do not overlap or strongly clash, mark is_feasible=false or indicate low confidence with explicit challenges.
6. Formulate practical, democratic next steps to assist the group in reaching consensus.
"""


def build_preference_prompt(request: PreferenceAnalysisRequest) -> str:
    """Build a detailed user prompt for Gemini to analyze group member preferences.

    Args:
        request: Validated group preference request payload.

    Returns:
        Structured text prompt ready for model consumption.
    """
    date_info = []
    if request.start_date:
        date_info.append(f"Target Start Date: {request.start_date.isoformat()}")
    if request.end_date:
        date_info.append(f"Target End Date: {request.end_date.isoformat()}")
    if request.duration_days:
        date_info.append(f"Target Duration: {request.duration_days} days")
    date_str = ", ".join(date_info) if date_info else "Flexible / Not specified"

    members_text_parts: list[str] = []
    for idx, member in enumerate(request.members, 1):
        budget_str = f"Min: {member.min_budget if member.min_budget is not None else 'None'}, Max: {member.max_budget if member.max_budget is not None else 'None'} {request.currency}"
        avail_str = f"From: {member.available_from.isoformat() if member.available_from else 'Any'} to {member.available_to.isoformat() if member.available_to else 'Any'}"
        dest_str = ", ".join(member.preferred_destinations) if member.preferred_destinations else "None"
        interests_str = ", ".join(member.interests) if member.interests else "None"
        food_str = ", ".join(member.food_preferences) if member.food_preferences else "None"
        shopping_str = ", ".join(member.shopping_preferences) if member.shopping_preferences else "None"
        diet_str = ", ".join(member.dietary_restrictions) if member.dietary_restrictions else "None"
        liked_str = ", ".join(member.activities_liked) if member.activities_liked else "None"
        avoid_str = ", ".join(member.activities_to_avoid) if member.activities_to_avoid else "None"

        member_block = f"""Member #{idx} (ID: {member.member_id}):
  - Budget: {budget_str}
  - Availability: {avail_str}
  - Preferred Destinations: {dest_str}
  - Interests: {interests_str}
  - Food Preferences: {food_str}
  - Shopping Preferences: {shopping_str}
  - Needs Alone Time: {"Yes" if member.needs_alone_time else "No"}
  - Dietary Restrictions: {diet_str}
  - Preferred Accommodation: {member.accommodation_preference or 'None'}
  - Preferred Transportation: {member.transport_preference or 'None'}
  - Activities Liked: {liked_str}
  - Activities to Avoid: {avoid_str}"""
        members_text_parts.append(member_block)

    members_formatted = "\n\n".join(members_text_parts)

    return f"""Please perform an in-depth preference aggregation and feasibility analysis for the following group trip:

Trip Overview:
- Trip ID: {request.trip_id}
- Group Size: {request.group_size} travelers ({len(request.members)} submitted preferences)
- Departure City/Origin: {request.departure_location}
- Currency: {request.currency}
- Timeline / Dates: {date_str}

Individual Member Preferences:
{members_formatted}

Analysis Requirements:
1. Group Summary: Provide a thorough overview of the group's travel identity and dynamics.
2. Overall Travel Style: Characterize the shared travel vibe (e.g. cultural immersion, relaxed beach, fast-paced adventure, budget backpacker).
3. Common Interests: Extract all interests supported by multiple members.
4. Common Preferences: Group preferences into categories (e.g. food, activity, accommodation) with specific items.
5. Common Constraints: Highlight dietary restrictions, scheduling limitations, or physical mobility constraints.
6. Conflicting Preferences: Detail every divergence in budget, dates, activities, or accommodation, noting affected member IDs and severity.
7. Feasibility Assessment: Formulate an honest evaluation of whether this group trip can proceed smoothly, highlighting core challenges.
8. Suggested Next Steps & Assumptions: Concrete actionable recommendations for the group leader to resolve gaps.
"""
