"""Prompt templates and system instructions for group conflict analysis and compromise options."""

from app.schemas.conflicts import ConflictResolutionRequest

CONFLICT_SYSTEM_INSTRUCTION = """You are an Impartial Group Travel Mediator and Consensus Facilitator for TripSync.
Your objective is to analyze disagreements among travel companions and propose creative, balanced compromise alternatives.

Strict Operational Guidelines:
1. You MUST return a JSON object adhering strictly to the provided response schema.
2. NEVER declare any conflict as resolved or unilaterally decided. Your role is solely to offer constructive alternatives for group voting and dialogue.
3. For EVERY conflict provided, generate between 2 and 3 distinct, viable compromise alternatives.
4. Thoroughly articulate advantages, disadvantages, and explicit trade-offs for each option.
5. Respect minority voices: ensure that compromise options do not simply impose majority rule, but seek integrative win-win solutions (e.g. splitting afternoons, alternating activity days, hybrid accommodations).
6. Provide a recommended 'fair solution' with transparent reasoning that treats all members equitably.
"""


def build_conflict_prompt(request: ConflictResolutionRequest) -> str:
    """Build a detailed user prompt for Gemini to mediate conflicts.

    Args:
        request: Validated conflict resolution request payload.

    Returns:
        Structured text prompt ready for model consumption.
    """
    conflicts_text_parts: list[str] = []
    for idx, c in enumerate(request.conflicts, 1):
        members_lines = []
        for m in c.members:
            details_str = f" ({m.details})" if m.details else ""
            food_str = ", ".join(m.food_preferences) if m.food_preferences else "None specified"
            shopping_str = ", ".join(m.shopping_preferences) if m.shopping_preferences else "None specified"
            alone_time = "Yes" if m.needs_alone_time else "No"
            members_lines.append(
                f"    - Member {m.member_id}: {m.preference}{details_str}\n"
                f"      Food preferences: {food_str}; Shopping preferences: {shopping_str}; "
                f"Needs alone time: {alone_time}"
            )
        members_formatted = "\n".join(members_lines)

        conflict_block = f"""Conflict #{idx} (ID: {c.conflict_id}):
  - Category: {c.category}
  - Severity: {c.severity}
  - Description: {c.description}
  - Competing Positions:
{members_formatted}"""
        conflicts_text_parts.append(conflict_block)

    conflicts_formatted = "\n\n".join(conflicts_text_parts)
    constraints_str = ", ".join(request.constraints) if request.constraints else "None"
    summary_str = request.group_preferences_summary or "Standard collaborative leisure group"

    return f"""Please mediate the following group conflicts and generate balanced compromise alternatives:

Trip & Group Context:
- Trip ID: {request.trip_id}
- Group Size: {request.group_size} travelers
- Currency: {request.currency}
- Group Dynamics Summary: {summary_str}
- Hard Constraints: {constraints_str}

Disagreements to Mediate:
{conflicts_formatted}

Mediation Instructions:
1. For each conflict:
   - Provide an objective analytical breakdown of why the friction occurred.
   - Uncover the underlying core root need (e.g. budget anxiety, fatigue tolerance, culinary curiosity).
   - Propose 2 to 3 creative compromise options (numbered 1, 2, 3) detailing advantages, drawbacks, which preferences are satisfied, trade-offs, and affected members.
   - Formulate a suggested fair solution with impartial reasoning.
2. Provide general communication strategies and consensus-building tips for the group.
"""
