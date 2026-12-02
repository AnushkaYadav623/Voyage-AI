import api, {
  requestData,
  type ApiResponse,
} from "./api";
import type {
  ConflictAnalysis,
  Destination,
  Itinerary,
  ItineraryModifyRequest,
} from "../types";

export const getRecommendations = (tripId: number) =>
  requestData(api.get<ApiResponse<Destination[]>>(`/trips/${tripId}/recommendations`));

export const generateRecommendations = (tripId: number) =>
  requestData(api.post<ApiResponse<Destination[]>>(`/trips/${tripId}/recommendations/generate`));

export const selectDestination = (tripId: number, destinationId: number) =>
  requestData(api.put<ApiResponse<Destination>>(
    `/trips/${tripId}/recommendations/${destinationId}/select`
  ));

export const getItineraries = (tripId: number) =>
  requestData(api.get<ApiResponse<Itinerary[]>>(`/trips/${tripId}/itineraries`));

export const getItinerary = (tripId: number, itineraryId: number) =>
  requestData(api.get<ApiResponse<Itinerary>>(`/trips/${tripId}/itineraries/${itineraryId}`));

export const generateItinerary = (tripId: number, destination?: string) =>
  requestData(api.post<ApiResponse<Itinerary>>(
    `/trips/${tripId}/itineraries/generate`,
    destination?.trim() ? { destination: destination.trim() } : undefined
  ));

export const modifyItinerary = (
  tripId: number,
  itineraryId: number,
  request: ItineraryModifyRequest
) =>
  requestData(api.post<ApiResponse<Itinerary>>(
    `/trips/${tripId}/itineraries/${itineraryId}/modify`,
    request
  ));

export const compareItineraryVersions = (
  tripId: number,
  version1: number,
  version2: number
) =>
  requestData(api.get<ApiResponse<Record<string, unknown>>>(
    `/trips/${tripId}/itineraries/compare`,
    { params: { v1: version1, v2: version2 } }
  ));

export const analyzeConflicts = (tripId: number) =>
  requestData(api.post<ApiResponse<ConflictAnalysis>>(`/trips/${tripId}/conflicts/analyze`));
