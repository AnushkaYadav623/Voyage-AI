"""Prompt for estimated transport, hotel, and food comparisons."""

from app.schemas.travel_comparison import TravelComparisonRequest

TRAVEL_COMPARISON_SYSTEM_INSTRUCTION = """You are an AI travel research assistant.
Return only data matching the requested structured schema. Prices are estimates, not live quotes.
Never claim to have checked current availability, fares, or hotel inventory.
Use realistic ranges for the requested route, dates, traveler count, and currency.
Recommend identifiable food spots with location, cuisine, and an estimated per-person price.
"""


def build_travel_comparison_prompt(request: TravelComparisonRequest) -> str:
    dates = (
        f"{request.departure_date or 'flexible'} to {request.return_date or 'flexible'}"
    )
    return f"""Compare travel options for this group trip.

Trip: {request.trip_id}
Route: {request.origin} to {request.destination}
Dates: {dates}
Travelers: {request.travelers}
Currency: {request.currency}

Provide:
1. Flight and intercity bus estimated minimum/maximum prices per traveler.
2. Budget, mid-range, and premium hotel tiers with nightly price ranges per room.
3. Five well-known food spots in or near the destination, including cuisine, area, estimated cost per person, and why each suits travelers.
4. Explicit assumptions about seasonality, inclusions, and the fact these are not live prices.
"""
