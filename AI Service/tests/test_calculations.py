"""Unit tests for budget, cost, overlap, and financial calculations."""

from datetime import date
import pytest

from app.utils.calculations import (
    aggregate_daily_costs,
    build_budget_summary,
    calculate_budget_difference,
    calculate_budget_overlap,
    calculate_budget_status,
    calculate_date_overlap,
    calculate_per_person_cost,
    calculate_savings,
    calculate_suitability_label,
    calculate_total_cost,
    recalculate_daily_cost,
)


def test_calculate_total_cost() -> None:
    """Verify total cost calculation with floating point values."""
    costs = [100.5, 200.3, 50.2]
    result = calculate_total_cost(costs)
    assert result == 351.0


def test_calculate_total_cost_empty() -> None:
    """Verify total cost of empty list returns 0.0."""
    result = calculate_total_cost([])
    assert result == 0.0


def test_calculate_per_person_cost() -> None:
    """Verify clean integer division for per-person cost."""
    result = calculate_per_person_cost(1000.0, 4)
    assert result == 250.0


def test_calculate_per_person_cost_uneven() -> None:
    """Verify proper rounding for uneven per-person cost division."""
    result = calculate_per_person_cost(1000.0, 3)
    assert result == 333.33


def test_calculate_per_person_cost_zero_group() -> None:
    """Verify ValueError is raised when group_size is zero or negative."""
    with pytest.raises(ValueError, match="group_size must be greater than zero"):
        calculate_per_person_cost(1000.0, 0)

    with pytest.raises(ValueError, match="group_size must be greater than zero"):
        calculate_per_person_cost(1000.0, -2)


def test_calculate_budget_status_within() -> None:
    """Verify 'within_budget' status when total is between min and max."""
    result = calculate_budget_status(2500.0, 2000.0, 3000.0)
    assert result == "within_budget"


def test_calculate_budget_status_over() -> None:
    """Verify 'over_budget' status when total exceeds max_budget."""
    result = calculate_budget_status(3500.0, 2000.0, 3000.0)
    assert result == "over_budget"


def test_calculate_budget_status_under() -> None:
    """Verify 'under_budget' status when total is below min_budget."""
    result = calculate_budget_status(1500.0, 2000.0, 3000.0)
    assert result == "under_budget"


def test_calculate_budget_difference() -> None:
    """Verify budget variance: positive surplus when under ceiling, negative when over."""
    surplus = calculate_budget_difference(2400.0, 3000.0)
    assert surplus == 600.0

    deficit = calculate_budget_difference(3400.0, 3000.0)
    assert deficit == -400.0


def test_calculate_savings() -> None:
    """Verify savings calculation between original and optimized costs."""
    result = calculate_savings(5000.0, 3500.0)
    assert result == 1500.0


def test_calculate_savings_negative() -> None:
    """Verify negative savings when optimized cost exceeds original."""
    result = calculate_savings(3000.0, 5000.0)
    assert result == -2000.0


def test_budget_overlap_with_overlap() -> None:
    """Verify overlapping budget range computation when overlap exists."""
    budgets = [(500.0, 2000.0), (800.0, 1500.0)]
    overlap_min, overlap_max, has_overlap = calculate_budget_overlap(budgets)
    assert overlap_min == 800.0
    assert overlap_max == 1500.0
    assert has_overlap is True


def test_budget_overlap_no_overlap() -> None:
    """Verify has_overlap is False when budgets do not intersect."""
    budgets = [(500.0, 700.0), (800.0, 1500.0)]
    overlap_min, overlap_max, has_overlap = calculate_budget_overlap(budgets)
    assert overlap_min == 800.0
    assert overlap_max == 700.0
    assert has_overlap is False


def test_budget_overlap_empty() -> None:
    """Verify budget overlap with empty list."""
    overlap_min, overlap_max, has_overlap = calculate_budget_overlap([])
    assert overlap_min is None
    assert overlap_max is None
    assert has_overlap is True


def test_date_overlap_with_overlap() -> None:
    """Verify overlapping date range computation when dates intersect."""
    ranges = [
        (date(2025, 6, 1), date(2025, 6, 20)),
        (date(2025, 6, 5), date(2025, 6, 15)),
        (date(2025, 6, 10), date(2025, 6, 25)),
    ]
    overlap_start, overlap_end, has_overlap = calculate_date_overlap(ranges)
    assert overlap_start == date(2025, 6, 10)
    assert overlap_end == date(2025, 6, 15)
    assert has_overlap is True


def test_date_overlap_no_overlap() -> None:
    """Verify has_overlap is False when date ranges do not intersect."""
    ranges = [
        (date(2025, 6, 1), date(2025, 6, 10)),
        (date(2025, 6, 15), date(2025, 6, 25)),
    ]
    overlap_start, overlap_end, has_overlap = calculate_date_overlap(ranges)
    assert overlap_start == date(2025, 6, 15)
    assert overlap_end == date(2025, 6, 10)
    assert has_overlap is False


def test_date_overlap_empty() -> None:
    """Verify date overlap with empty list."""
    overlap_start, overlap_end, has_overlap = calculate_date_overlap([])
    assert overlap_start is None
    assert overlap_end is None
    assert has_overlap is True


def test_suitability_label() -> None:
    """Verify mapping of numerical scores to qualitative suitability labels."""
    assert calculate_suitability_label(0.9) == "Highly Suitable"
    assert calculate_suitability_label(0.8) == "Highly Suitable"
    assert calculate_suitability_label(0.7) == "Suitable"
    assert calculate_suitability_label(0.6) == "Suitable"
    assert calculate_suitability_label(0.5) == "Moderate"
    assert calculate_suitability_label(0.4) == "Moderate"
    assert calculate_suitability_label(0.3) == "Low"
    assert calculate_suitability_label(0.1) == "Low"


def test_aggregate_daily_costs() -> None:
    """Verify aggregate daily expenses summation."""
    daily_costs = [120.0, 180.5, 95.25]
    result = aggregate_daily_costs(daily_costs)
    assert result == 395.75


def test_recalculate_daily_cost() -> None:
    """Verify slot recalculation into single daily cost."""
    result = recalculate_daily_cost(45.5, 60.25, 80.0)
    assert result == 185.75


def test_build_budget_summary() -> None:
    """Verify construction of complete budget summary from days and accommodation."""
    days = [
        {
            "daily_estimated_cost": 200.0,
            "morning": {"estimated_cost": 50.0},
            "afternoon": {"estimated_cost": 80.0},
            "evening": {"estimated_cost": 70.0},
        },
        {
            "daily_estimated_cost": 250.0,
            "morning": {"estimated_cost": 60.0},
            "afternoon": {"estimated_cost": 90.0},
            "evening": {"estimated_cost": 100.0},
        },
    ]
    accommodation_suggestions = [{"estimated_nightly_cost": 150.0}]

    summary = build_budget_summary(
        days=days,
        accommodation_suggestions=accommodation_suggestions,
        num_travelers=2,
        min_budget=500.0,
        max_budget=1500.0,
    )

    assert "total_estimated_cost" in summary
    assert "per_person_cost" in summary
    assert "accommodation_total" in summary
    assert "transport_total" in summary
    assert "food_total" in summary
    assert "activity_total" in summary
    assert "miscellaneous_total" in summary
    assert "budget_status" in summary
    assert "budget_difference" in summary

    # 1 night * 150 = 150 accommodation
    assert summary["accommodation_total"] == 150.0
    # activity total sum = 50+80+70 + 60+90+100 = 450
    # transport = 450 * 0.15 = 67.50
    # food = 450 * 0.35 = 157.50
    # activity_pure = 450 * 0.40 = 180.00
    # misc = 450 * 0.10 = 45.00
    # total = 150 + 67.50 + 157.50 + 180.00 + 45.00 = 600.00
    assert summary["total_estimated_cost"] == 600.00
    assert summary["per_person_cost"] == 300.00
    assert summary["budget_status"] == "within_budget"
    assert summary["budget_difference"] == 900.00
