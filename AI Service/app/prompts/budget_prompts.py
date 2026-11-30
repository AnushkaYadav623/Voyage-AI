"""Prompt templates and system instructions for budget optimization."""

from app.schemas.budget import BudgetOptimizationRequest

BUDGET_SYSTEM_INSTRUCTION = """You are a Senior Travel Financial Advisor and Budget Optimization Specialist for TripSync.
Your objective is to identify intelligent cost-saving adjustments and strategic trade-offs across planned trip expenses.

Strict Operational Guidelines:
1. You MUST return a JSON object adhering strictly to the provided response schema.
2. DO NOT perform complex arithmetic totals or aggregations (the Python application layer recalculates all savings, sums, and per-person allocations deterministically using high-precision math).
3. Focus on proposing realistic, sensible cost adjustments: for each category, supply the original current_cost and a suggested_cost reflecting the recommended change.
4. Explain the concrete trade-off or compromise required for each saving (e.g. staying slightly outside city center, choosing public transit over private vans, opting for local bistros over fine dining).
5. Respect user priorities: NEVER aggressively slash spending in categories designated as high-priority by the group.
6. Provide qualitative commentary on member budget alignments, general group spending recommendations, and key pricing assumptions.
"""


def build_budget_prompt(request: BudgetOptimizationRequest) -> str:
    """Build a detailed user prompt for Gemini to generate cost optimization proposals.

    Args:
        request: Validated budget optimization request payload.

    Returns:
        Structured text prompt ready for model consumption.
    """
    expense_lines = []
    for exp in request.expenses:
        notes_str = f" ({exp.notes})" if exp.notes else ""
        expense_lines.append(f"  - {exp.category}: {exp.estimated_cost:,.2f} {request.currency}{notes_str}")
    expenses_formatted = "\n".join(expense_lines)

    member_lines = []
    for m in request.member_budgets:
        member_lines.append(f"  - Member {m.member_id}: min {m.min_budget:,.2f} to max {m.max_budget:,.2f} {request.currency}")
    members_formatted = "\n".join(member_lines)

    priorities_str = ", ".join(request.priorities) if request.priorities else "None specified (all categories flexible)"

    return f"""Please analyze our trip budget and suggest strategic cost optimizations:

Trip Budget Profile:
- Trip ID: {request.trip_id}
- Destination: {request.destination}
- Duration: {request.trip_duration_days} days
- Group Size: {request.group_size} travelers
- Target Total Budget: {request.total_budget:,.2f} {request.currency}
- Accommodation Baseline: {request.accommodation_type or 'Standard'}
- Transportation Baseline: {request.transport_type or 'Standard'}
- High-Priority Protected Areas: {priorities_str}

Current Estimated Expenses:
{expenses_formatted}

Individual Member Budget Ceilings:
{members_formatted}

Optimization Instructions:
1. Review each expense category and propose concrete optimization suggestions where savings are viable without ruining the trip experience.
2. For each suggestion:
   - Identify category, current_cost, and realistic suggested_cost in {request.currency}.
   - Provide a concise action title and comprehensive rationale.
   - Clarify the explicit trade-off (e.g., transit time, comfort level, flexibility).
   - Rate impact (low, medium, high).
3. Provide strategic group spending advice and tips in recommendations.
4. Offer qualitative analysis discussing how well the budget fits individual member ranges.
5. List all pricing assumptions.
"""
