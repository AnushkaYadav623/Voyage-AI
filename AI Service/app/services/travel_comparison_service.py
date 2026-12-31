"""AI-assisted travel option price comparison service."""

from datetime import datetime, timezone
from urllib.parse import urlencode

from app.prompts.travel_comparison_prompts import (
    TRAVEL_COMPARISON_SYSTEM_INSTRUCTION,
    build_travel_comparison_prompt,
)
from app.schemas.travel_comparison import (
    GeminiTravelComparison,
    HotelComparisonTier,
    SearchUrls,
    TravelComparisonRequest,
    TravelComparisonResponse,
    FlightBusComparison,
)
from app.services.gemini_service import GeminiService


PRICE_DISCLAIMER = (
    "AI-generated planning estimates only, not live prices, availability, or booking offers. "
    "Use the linked providers to confirm current fares and rates."
)


class TravelComparisonService:
    def __init__(self, gemini_service: GeminiService) -> None:
        self.gemini_service = gemini_service

    def compare(
        self, request: TravelComparisonRequest, request_id: str
    ) -> TravelComparisonResponse:
        result = self.gemini_service.generate_structured(
            prompt=build_travel_comparison_prompt(request),
            response_schema=GeminiTravelComparison,
            system_instruction=TRAVEL_COMPARISON_SYSTEM_INSTRUCTION,
        )
        dates = {
            "depart": request.departure_date.isoformat() if request.departure_date else "",
            "return": request.return_date.isoformat() if request.return_date else "",
            "adults": request.travelers,
        }
        destination_params = {**dates, "ss": request.destination}
        route_params = {
            **dates,
            "fromCityName": request.origin,
            "toCityName": request.destination,
        }
        search_urls = SearchUrls(
            google_flights=(
                "https://www.google.com/travel/flights?"
                + urlencode({"q": f"Flights from {request.origin} to {request.destination}"})
            ),
            skyscanner=(
                "https://www.skyscanner.net/transport/flights?"
                + urlencode({"from": request.origin, "to": request.destination, **dates})
            ),
            redbus="https://www.redbus.in/bus-tickets?" + urlencode(route_params),
        )
        hotels = [
            HotelComparisonTier(
                **hotel.model_dump(),
                booking_url="https://www.booking.com/searchresults.html?"
                + urlencode(destination_params),
                agoda_url="https://www.agoda.com/search?"
                + urlencode({**dates, "city": request.destination}),
            )
            for hotel in result.hotel_tiers
        ]
        return TravelComparisonResponse(
            request_id=request_id,
            trip_id=request.trip_id,
            origin=request.origin,
            destination=request.destination,
            currency=request.currency,
            transport=FlightBusComparison(
                flight_estimate=result.flight_estimate,
                bus_estimate=result.bus_estimate,
                search_urls=search_urls,
            ),
            hotel_tiers=hotels,
            top_food_spots=result.top_food_spots,
            assumptions=result.assumptions,
            disclaimer=PRICE_DISCLAIMER,
            generated_at=datetime.now(timezone.utc).isoformat(),
        )
