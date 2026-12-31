"""Request and response schemas for AI travel price comparisons."""

from datetime import date

from pydantic import BaseModel, Field, model_validator


class TravelComparisonRequest(BaseModel):
    trip_id: str = Field(..., min_length=1)
    origin: str = Field(..., min_length=1)
    destination: str = Field(..., min_length=1)
    departure_date: date | None = None
    return_date: date | None = None
    travelers: int = Field(default=1, ge=1, le=50)
    currency: str = Field(default="INR", min_length=3, max_length=3)

    @model_validator(mode="after")
    def validate_dates(self) -> "TravelComparisonRequest":
        if self.departure_date and self.return_date and self.return_date < self.departure_date:
            raise ValueError("return_date cannot be before departure_date")
        return self


class PriceRange(BaseModel):
    minimum: float = Field(..., ge=0)
    maximum: float = Field(..., ge=0)
    basis: str = Field(..., description="Per traveler or group estimate basis")
    notes: str

    @model_validator(mode="after")
    def validate_price_range(self) -> "PriceRange":
        if self.maximum < self.minimum:
            raise ValueError("maximum price cannot be below minimum price")
        return self


class HotelTier(BaseModel):
    tier: str
    minimum_per_night: float = Field(..., ge=0)
    maximum_per_night: float = Field(..., ge=0)
    description: str


class FoodSpot(BaseModel):
    name: str
    cuisine: str
    location: str
    estimated_price_per_person: float = Field(..., ge=0)
    why_recommended: str


class GeminiTravelComparison(BaseModel):
    flight_estimate: PriceRange
    bus_estimate: PriceRange
    hotel_tiers: list[HotelTier] = Field(..., min_length=1)
    top_food_spots: list[FoodSpot] = Field(..., min_length=1, max_length=10)
    assumptions: list[str] = Field(default_factory=list)


class SearchUrls(BaseModel):
    google_flights: str
    skyscanner: str
    redbus: str


class FlightBusComparison(BaseModel):
    flight_estimate: PriceRange
    bus_estimate: PriceRange
    search_urls: SearchUrls


class HotelComparisonTier(HotelTier):
    booking_url: str
    agoda_url: str


class TravelComparisonResponse(BaseModel):
    request_id: str
    trip_id: str
    origin: str
    destination: str
    currency: str
    transport: FlightBusComparison
    hotel_tiers: list[HotelComparisonTier]
    top_food_spots: list[FoodSpot]
    assumptions: list[str]
    disclaimer: str
    generated_at: str
