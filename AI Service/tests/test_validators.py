"""Unit tests for domain validation functions in app/utils/validators.py."""

from datetime import date
import pytest

from app.core.exceptions import ServiceValidationError
from app.schemas.itinerary import ItineraryDay, TimeSlotActivity
from app.utils.validators import (
    validate_budget_range,
    validate_currency_code,
    validate_date_range,
    validate_group_size,
    validate_itinerary_day_count,
    validate_locked_activities,
)


def test_validate_date_range_valid():
    """Verify valid date ranges pass without error."""
    validate_date_range(date(2025, 6, 1), date(2025, 6, 10))
    validate_date_range(date(2025, 6, 1), date(2025, 6, 1))


def test_validate_date_range_invalid():
    """Verify invalid date ranges raise ServiceValidationError."""
    with pytest.raises(ServiceValidationError, match="cannot be after"):
        validate_date_range(date(2025, 6, 10), date(2025, 6, 1))


def test_validate_budget_range_valid():
    """Verify valid budgets pass without error."""
    validate_budget_range(100.0, 500.0)
    validate_budget_range(200.0, 200.0)
    validate_budget_range(0.0, 0.0)


def test_validate_budget_range_negative():
    """Verify negative budgets raise ServiceValidationError."""
    with pytest.raises(ServiceValidationError, match="cannot be negative"):
        validate_budget_range(-10.0, 500.0)
    with pytest.raises(ServiceValidationError, match="cannot be negative"):
        validate_budget_range(10.0, -500.0)


def test_validate_budget_range_min_greater_than_max():
    """Verify min_budget > max_budget raises ServiceValidationError."""
    with pytest.raises(ServiceValidationError, match="cannot exceed max_budget"):
        validate_budget_range(1000.0, 500.0)


def test_validate_itinerary_day_count_valid():
    """Verify correct day count passes."""
    validate_itinerary_day_count([1, 2, 3], 3)


def test_validate_itinerary_day_count_mismatch():
    """Verify mismatched day count raises ServiceValidationError."""
    with pytest.raises(ServiceValidationError, match="day count mismatch"):
        validate_itinerary_day_count([1, 2], 3)


def test_validate_currency_code_valid():
    """Verify valid 3-letter currency codes pass."""
    validate_currency_code("USD")
    validate_currency_code("EUR")
    validate_currency_code("JPY")
    validate_currency_code("GBP")


def test_validate_currency_code_invalid():
    """Verify invalid currency formats raise ServiceValidationError."""
    with pytest.raises(ServiceValidationError, match="Invalid currency code"):
        validate_currency_code("usd")
    with pytest.raises(ServiceValidationError, match="Invalid currency code"):
        validate_currency_code("US")
    with pytest.raises(ServiceValidationError, match="Invalid currency code"):
        validate_currency_code("USDD")
    with pytest.raises(ServiceValidationError, match="Invalid currency code"):
        validate_currency_code(123)  # type: ignore


def test_validate_group_size_valid():
    """Verify valid group size passes."""
    validate_group_size(1)
    validate_group_size(10)
    validate_group_size(50)


def test_validate_group_size_invalid():
    """Verify invalid group size raises ServiceValidationError."""
    with pytest.raises(ServiceValidationError, match="out of valid range"):
        validate_group_size(0)
    with pytest.raises(ServiceValidationError, match="out of valid range"):
        validate_group_size(51)
    with pytest.raises(ServiceValidationError, match="out of valid range"):
        validate_group_size(1, minimum=2)


def _make_sample_day(day_num: int, morning_act: str, afternoon_act: str, evening_act: str) -> ItineraryDay:
    """Helper to build ItineraryDay."""
    return ItineraryDay(
        day_number=day_num,
        date=f"2025-06-0{day_num}",
        morning=TimeSlotActivity(
            activity=morning_act,
            location="Paris",
            description="Morning event",
            estimated_duration_hours=3.0,
            estimated_cost=25.0,
        ),
        afternoon=TimeSlotActivity(
            activity=afternoon_act,
            location="Paris",
            description="Afternoon event",
            estimated_duration_hours=3.0,
            estimated_cost=40.0,
        ),
        evening=TimeSlotActivity(
            activity=evening_act,
            location="Paris",
            description="Evening event",
            estimated_duration_hours=2.5,
            estimated_cost=50.0,
        ),
        daily_estimated_cost=115.0,
    )


def test_validate_locked_activities_empty():
    """Verify empty locked_ids list returns empty list immediately."""
    assert validate_locked_activities([], [], []) == []


def test_validate_locked_activities_by_coordinate_preserved():
    """Verify locked activity identified by coordinate is successfully verified."""
    orig = [_make_sample_day(1, "Eiffel Tower", "Louvre Museum", "Seine Cruise")]
    mod = [_make_sample_day(1, "Eiffel Tower", "Orsay Museum", "Latin Quarter Walk")]

    preserved = validate_locked_activities(orig, mod, ["day_1_morning"])
    assert preserved == ["day_1_morning"]


def test_validate_locked_activities_by_name_preserved():
    """Verify locked activity identified by name is successfully verified."""
    orig = [_make_sample_day(1, "Eiffel Tower", "Louvre Museum", "Seine Cruise")]
    mod = [_make_day := _make_sample_day(1, "Eiffel Tower", "Orsay Museum", "Latin Quarter Walk")]

    preserved = validate_locked_activities(orig, mod, ["Eiffel Tower"])
    assert preserved == ["Eiffel Tower"]


def test_validate_locked_activities_not_found_in_original():
    """Verify error when locked activity was never in original itinerary."""
    orig = [_make_sample_day(1, "Eiffel Tower", "Louvre Museum", "Seine Cruise")]
    mod = [_make_sample_day(1, "Eiffel Tower", "Louvre Museum", "Seine Cruise")]

    with pytest.raises(ServiceValidationError, match="could not be identified in the original"):
        validate_locked_activities(orig, mod, ["Colosseum Tour"])

    with pytest.raises(ServiceValidationError, match="does not exist in the original"):
        validate_locked_activities(orig, mod, ["day_5_morning"])


def test_validate_locked_activities_modified_day_missing():
    """Verify error when modified itinerary drops the day containing the locked activity."""
    orig = [
        _make_sample_day(1, "Eiffel Tower", "Louvre", "Seine"),
        _make_sample_day(2, "Versailles", "Gardens", "Dinner"),
    ]
    mod = [_make_sample_day(1, "Eiffel Tower", "Louvre", "Seine")]

    with pytest.raises(ServiceValidationError, match="day 2 is missing in modified itinerary"):
        validate_locked_activities(orig, mod, ["day_2_morning"])


def test_validate_locked_activities_illegally_changed():
    """Verify error when locked activity details were changed in modified itinerary."""
    orig = [_make_sample_day(1, "Eiffel Tower", "Louvre Museum", "Seine Cruise")]
    mod = [_make_sample_day(1, "Montmartre", "Louvre Museum", "Seine Cruise")]

    with pytest.raises(ServiceValidationError, match="illegally modified"):
        validate_locked_activities(orig, mod, ["day_1_morning"])
