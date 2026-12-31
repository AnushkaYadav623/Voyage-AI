"""Domain validation helpers and sanity checks for TripSync AI entities."""

import re
from datetime import date
from typing import Any
from app.core.exceptions import ServiceValidationError
from app.schemas.itinerary import ItineraryDay, TimeSlotActivity


def validate_date_range(start: date, end: date) -> None:
    """Validate that start date is on or before end date.

    Args:
        start: Chronological start date.
        end: Chronological end date.

    Raises:
        ServiceValidationError: If start date occurs after end date.
    """
    if start > end:
        raise ServiceValidationError(
            f"Invalid date range: start_date ({start}) cannot be after end_date ({end})."
        )


def validate_budget_range(min_budget: float, max_budget: float) -> None:
    """Validate that budget numbers are non-negative and min_budget <= max_budget.

    Args:
        min_budget: Lower budget threshold.
        max_budget: Upper budget threshold.

    Raises:
        ServiceValidationError: If budgets are negative or minimum exceeds maximum.
    """
    if min_budget < 0 or max_budget < 0:
        raise ServiceValidationError("Budget amounts cannot be negative.")
    if min_budget > max_budget:
        raise ServiceValidationError(
            f"min_budget ({min_budget}) cannot exceed max_budget ({max_budget})."
        )


def validate_itinerary_day_count(days: list[Any], expected: int) -> None:
    """Ensure the count of days in an itinerary matches expected trip duration.

    Args:
        days: Collection of itinerary days.
        expected: Expected number of days.

    Raises:
        ServiceValidationError: If actual day count differs from expected.
    """
    if len(days) != expected:
        raise ServiceValidationError(
            f"Itinerary day count mismatch: expected {expected} days, but received {len(days)}."
        )


def validate_currency_code(code: str) -> None:
    """Validate that currency is a standard 3-character uppercase ISO code.

    Args:
        code: 3-character currency string.

    Raises:
        ServiceValidationError: If currency format is invalid.
    """
    if not isinstance(code, str) or not re.match(r"^[A-Z]{3}$", code):
        raise ServiceValidationError(
            f"Invalid currency code '{code}'. Must be a 3-letter uppercase ISO code (e.g. USD, EUR, GBP)."
        )


def validate_group_size(size: int, minimum: int = 1) -> None:
    """Validate traveler group size within acceptable application limits.

    Args:
        size: Proposed group size.
        minimum: Minimum allowable traveler count.

    Raises:
        ServiceValidationError: If group size is below minimum or exceeds 50.
    """
    if size < minimum or size > 50:
        raise ServiceValidationError(
            f"Group size {size} is out of valid range (minimum {minimum}, maximum 50)."
        )


def _get_slot_activity(day: ItineraryDay, slot_name: str) -> TimeSlotActivity | None:
    """Safely extract slot activity from ItineraryDay."""
    normalized = slot_name.lower().strip()
    if normalized in ("morning", "afternoon", "evening"):
        return getattr(day, normalized, None)
    return None


def validate_locked_activities(
    original_days: list[ItineraryDay],
    modified_days: list[ItineraryDay],
    locked_ids: list[str],
) -> list[str]:
    """Verify that all locked activities remain preserved and unchanged in the modified itinerary.

    Locked activity IDs can follow standard patterns:
    - Slot coordinate format: 'day_{day_number}_{time_slot}' or '{day_number}_{time_slot}'
      (e.g., 'day_1_morning', '2_evening')
    - Matching by exact activity name or activity text

    Args:
        original_days: Original schedule before modification.
        modified_days: Newly generated schedule after modification.
        locked_ids: List of locked activity identifiers.

    Returns:
        List of confirmed preserved activity IDs.

    Raises:
        ServiceValidationError: If any locked activity was altered or removed.
    """
    if not locked_ids:
        return []

    orig_map: dict[int, ItineraryDay] = {d.day_number: d for d in original_days}
    mod_map: dict[int, ItineraryDay] = {d.day_number: d for d in modified_days}

    preserved_ids: list[str] = []

    for locked_id in locked_ids:
        target_day_num: int | None = None
        target_slot: str | None = None
        orig_slot_act: TimeSlotActivity | None = None

        # Pattern 1: 'day_1_morning' or '1_morning'
        pattern_match = re.match(
            r"^(?:day_)?(\d+)_(morning|afternoon|evening)$", locked_id, re.IGNORECASE
        )
        if pattern_match:
            target_day_num = int(pattern_match.group(1))
            target_slot = pattern_match.group(2).lower()
            orig_day = orig_map.get(target_day_num)
            if not orig_day:
                raise ServiceValidationError(
                    f"Locked activity ID '{locked_id}' specifies day {target_day_num}, "
                    f"which does not exist in the original itinerary."
                )
            orig_slot_act = _get_slot_activity(orig_day, target_slot)
        else:
            # Pattern 2: Search across all days and slots by activity name
            for day in original_days:
                for slot in ("morning", "afternoon", "evening"):
                    act = _get_slot_activity(day, slot)
                    if act and (act.activity.lower() == locked_id.lower() or locked_id.lower() in act.activity.lower()):
                        target_day_num = day.day_number
                        target_slot = slot
                        orig_slot_act = act
                        break
                if target_day_num is not None:
                    break

        if target_day_num is None or target_slot is None or orig_slot_act is None:
            raise ServiceValidationError(
                f"Locked activity '{locked_id}' could not be identified in the original itinerary."
            )

        # Check modified days
        mod_day = mod_map.get(target_day_num)
        if not mod_day:
            raise ServiceValidationError(
                f"Locked activity '{locked_id}' was removed: day {target_day_num} is missing in modified itinerary."
            )

        mod_slot_act = _get_slot_activity(mod_day, target_slot)
        if not mod_slot_act:
            raise ServiceValidationError(
                f"Locked activity '{locked_id}' was removed: {target_slot} slot on day {target_day_num} is missing."
            )

        # Compare activity name and location
        if (
            mod_slot_act.activity.strip().lower() != orig_slot_act.activity.strip().lower()
            or mod_slot_act.location.strip().lower() != orig_slot_act.location.strip().lower()
        ):
            raise ServiceValidationError(
                f"Locked activity '{locked_id}' was illegally modified. "
                f"Expected '{orig_slot_act.activity}' at '{orig_slot_act.location}', "
                f"but found '{mod_slot_act.activity}' at '{mod_slot_act.location}'."
            )

        preserved_ids.append(locked_id)

    return preserved_ids
