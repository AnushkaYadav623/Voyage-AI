"""Financial and mathematical calculation utilities for travel budgets and constraints."""

from datetime import date
from decimal import Decimal, ROUND_HALF_UP
from typing import Any


def _to_decimal(val: float | int | str | None) -> Decimal:
    """Safely convert numerical value to Decimal."""
    if val is None:
        return Decimal("0.00")
    return Decimal(str(val))


def _round_currency(val: Decimal) -> float:
    """Round Decimal to 2 places using ROUND_HALF_UP and return float."""
    return float(val.quantize(Decimal("0.01"), rounding=ROUND_HALF_UP))


def calculate_total_cost(costs: list[float]) -> float:
    """Sum a list of costs using Decimal precision.

    Args:
        costs: List of numerical cost amounts.

    Returns:
        Total summed cost rounded to 2 decimal places.
    """
    total = sum((_to_decimal(c) for c in costs), Decimal("0"))
    return _round_currency(total)


def calculate_per_person_cost(total: float, group_size: int) -> float:
    """Compute per-traveler cost from group total.

    Args:
        total: Total cost amount.
        group_size: Number of travelers.

    Returns:
        Cost per person rounded to 2 decimal places.

    Raises:
        ValueError: If group_size is less than or equal to 0.
    """
    if group_size <= 0:
        raise ValueError("group_size must be greater than zero")
    per_person = _to_decimal(total) / Decimal(str(group_size))
    return _round_currency(per_person)


def calculate_budget_status(total: float, min_budget: float, max_budget: float) -> str:
    """Determine whether a cost total falls below, within, or above target budget bounds.

    Args:
        total: Total estimated cost.
        min_budget: Target minimum budget.
        max_budget: Target maximum budget.

    Returns:
        One of 'under_budget', 'within_budget', or 'over_budget'.
    """
    dec_total = _to_decimal(total)
    dec_min = _to_decimal(min_budget)
    dec_max = _to_decimal(max_budget)

    if dec_total < dec_min:
        return "under_budget"
    if dec_total > dec_max:
        return "over_budget"
    return "within_budget"


def calculate_budget_difference(total: float, max_budget: float) -> float:
    """Calculate budget variance (max_budget - total).

    Args:
        total: Total cost incurred or projected.
        max_budget: Maximum budget ceiling.

    Returns:
        Positive float if under budget (surplus), negative float if over budget (deficit).
    """
    diff = _to_decimal(max_budget) - _to_decimal(total)
    return _round_currency(diff)


def calculate_savings(original: float, optimized: float) -> float:
    """Compute monetary savings achieved by optimization.

    Args:
        original: Initial total cost.
        optimized: Reduced or optimized cost.

    Returns:
        Savings amount (original - optimized).
    """
    savings = _to_decimal(original) - _to_decimal(optimized)
    return _round_currency(savings)


def aggregate_daily_costs(daily_costs: list[float]) -> float:
    """Aggregate a sequence of daily expenses into a single total.

    Args:
        daily_costs: List of individual daily expenditure amounts.

    Returns:
        Summed total expenditure.
    """
    total = sum((_to_decimal(c) for c in daily_costs), Decimal("0"))
    return _round_currency(total)


def calculate_budget_overlap(
    budgets: list[tuple[float | None, float | None]]
) -> tuple[float | None, float | None, bool]:
    """Calculate the mutually acceptable budget intersection across members.

    Args:
        budgets: List of (min_budget, max_budget) tuples per member.

    Returns:
        Tuple of (overlap_min, overlap_max, has_overlap).
    """
    if not budgets:
        return (None, None, True)

    mins = [b[0] for b in budgets if b[0] is not None]
    maxs = [b[1] for b in budgets if b[1] is not None]

    overlap_min = max(mins) if mins else None
    overlap_max = min(maxs) if maxs else None

    if overlap_min is not None and overlap_max is not None:
        has_overlap = overlap_min <= overlap_max
    else:
        has_overlap = True

    return (overlap_min, overlap_max, has_overlap)


def calculate_date_overlap(
    date_ranges: list[tuple[date | None, date | None]]
) -> tuple[date | None, date | None, bool]:
    """Calculate the common date window where all members are available.

    Args:
        date_ranges: List of (available_from, available_to) tuples per member.

    Returns:
        Tuple of (overlap_start, overlap_end, has_overlap).
    """
    if not date_ranges:
        return (None, None, True)

    starts = [d[0] for d in date_ranges if d[0] is not None]
    ends = [d[1] for d in date_ranges if d[1] is not None]

    overlap_start = max(starts) if starts else None
    overlap_end = min(ends) if ends else None

    if overlap_start is not None and overlap_end is not None:
        has_overlap = overlap_start <= overlap_end
    else:
        has_overlap = True

    return (overlap_start, overlap_end, has_overlap)


def calculate_suitability_label(score: float) -> str:
    """Map a numerical suitability score to a qualitative descriptive label.

    Args:
        score: Floating point score between 0.0 and 1.0.

    Returns:
        Descriptive label: 'Low', 'Moderate', 'Suitable', or 'Highly Suitable'.
    """
    if score < 0.4:
        return "Low"
    if score < 0.6:
        return "Moderate"
    if score < 0.8:
        return "Suitable"
    return "Highly Suitable"


def recalculate_daily_cost(
    morning_cost: float, afternoon_cost: float, evening_cost: float
) -> float:
    """Recalculate total daily cost by summing slot costs with Decimal precision.

    Args:
        morning_cost: Morning slot expenditure.
        afternoon_cost: Afternoon slot expenditure.
        evening_cost: Evening slot expenditure.

    Returns:
        Sum of all three slots rounded to 2 decimal places.
    """
    total = _to_decimal(morning_cost) + _to_decimal(afternoon_cost) + _to_decimal(evening_cost)
    return _round_currency(total)


def build_budget_summary(
    days: list[Any],
    accommodation_suggestions: list[Any],
    num_travelers: int,
    min_budget: float,
    max_budget: float,
) -> dict[str, Any]:
    """Compile comprehensive budget summary fields from itinerary items.

    Args:
        days: List of itinerary day models or dicts.
        accommodation_suggestions: List of accommodation models or dicts.
        num_travelers: Total traveler count.
        min_budget: Minimum group budget.
        max_budget: Maximum group budget.

    Returns:
        Dictionary matching the BudgetSummary schema specification.
    """
    # Sum daily activity and slot costs
    slot_costs: list[Decimal] = []
    daily_totals: list[Decimal] = []

    for day in days:
        if isinstance(day, dict):
            daily_cost = _to_decimal(day.get("daily_estimated_cost", 0.0))
            m_cost = _to_decimal(day.get("morning", {}).get("estimated_cost", 0.0))
            a_cost = _to_decimal(day.get("afternoon", {}).get("estimated_cost", 0.0))
            e_cost = _to_decimal(day.get("evening", {}).get("estimated_cost", 0.0))
        else:
            daily_cost = _to_decimal(getattr(day, "daily_estimated_cost", 0.0))
            m = getattr(day, "morning", None)
            a = getattr(day, "afternoon", None)
            e = getattr(day, "evening", None)
            m_cost = _to_decimal(getattr(m, "estimated_cost", 0.0) if m else 0.0)
            a_cost = _to_decimal(getattr(a, "estimated_cost", 0.0) if a else 0.0)
            e_cost = _to_decimal(getattr(e, "estimated_cost", 0.0) if e else 0.0)

        daily_totals.append(daily_cost)
        slot_costs.extend([m_cost, a_cost, e_cost])

    num_days = max(1, len(days))

    # Accommodation estimate
    accommodation_nightly = Decimal("0.00")
    if accommodation_suggestions:
        first_acc = accommodation_suggestions[0]
        if isinstance(first_acc, dict):
            accommodation_nightly = _to_decimal(first_acc.get("estimated_nightly_cost", 0.0))
        else:
            accommodation_nightly = _to_decimal(
                getattr(first_acc, "estimated_nightly_cost", 0.0)
            )

    nights = max(1, num_days - 1) if num_days > 1 else 1
    accommodation_total_dec = accommodation_nightly * Decimal(str(nights))

    # Categorize expenditures:
    # Slot activities cover activities, dining, and transit
    activity_total_dec = sum(slot_costs, Decimal("0.00"))
    transport_total_dec = activity_total_dec * Decimal("0.15")
    food_total_dec = activity_total_dec * Decimal("0.35")
    activity_pure_dec = activity_total_dec * Decimal("0.40")
    misc_total_dec = activity_total_dec * Decimal("0.10")

    total_cost_dec = (
        accommodation_total_dec
        + transport_total_dec
        + food_total_dec
        + activity_pure_dec
        + misc_total_dec
    )

    total_cost = _round_currency(total_cost_dec)
    per_person = calculate_per_person_cost(total_cost, num_travelers)
    status_label = calculate_budget_status(total_cost, min_budget, max_budget)
    diff = calculate_budget_difference(total_cost, max_budget)

    return {
        "total_estimated_cost": total_cost,
        "per_person_cost": per_person,
        "accommodation_total": _round_currency(accommodation_total_dec),
        "transport_total": _round_currency(transport_total_dec),
        "food_total": _round_currency(food_total_dec),
        "activity_total": _round_currency(activity_pure_dec),
        "miscellaneous_total": _round_currency(misc_total_dec),
        "budget_status": status_label,
        "budget_difference": diff,
    }
