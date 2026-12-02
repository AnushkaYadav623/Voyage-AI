import api, {
  getApiErrorMessage,
  isNotFoundError,
  requestData,
  type ApiResponse,
} from "./api";
import type {
  Member,
  Preference,
  PreferenceRequest,
  Trip,
  TripMetadata,
} from "../types";

export interface CreateTripRequest {
  name: string;
  description: string;
  startDate: string;
  endDate: string;
}

export function describeTripMetadata(metadata: TripMetadata): string {
  return [
    `Destination: ${metadata.destination}`,
    `Group budget: ${metadata.budget ?? ""}`,
    `Travelers: ${metadata.travelers ?? ""}`,
    `Interests: ${metadata.interests.join(", ")}`,
  ].join("\n");
}

export function getTripMetadata(description: string): TripMetadata {
  const fields = new Map<string, string>();
  for (const line of description.split(/\r?\n/)) {
    const separator = line.indexOf(":");
    if (separator > 0) {
      fields.set(line.slice(0, separator).trim().toLowerCase(), line.slice(separator + 1).trim());
    }
  }

  const budget = Number(fields.get("group budget"));
  const travelers = Number(fields.get("travelers"));
  return {
    destination: fields.get("destination") || "",
    budget: Number.isFinite(budget) && budget > 0 ? budget : null,
    travelers: Number.isFinite(travelers) && travelers > 0 ? travelers : null,
    interests: (fields.get("interests") || "")
      .split(",")
      .map((interest) => interest.trim())
      .filter(Boolean),
  };
}

export const getTrips = () =>
  requestData(api.get<ApiResponse<Trip[]>>("/trips"));

export const getTrip = (tripId: number) =>
  requestData(api.get<ApiResponse<Trip>>(`/trips/${tripId}`));

export const createTrip = (request: CreateTripRequest) =>
  requestData(api.post<ApiResponse<Trip>>("/trips", request));

export const updateTrip = (tripId: number, request: Partial<CreateTripRequest>) =>
  requestData(api.put<ApiResponse<Trip>>(`/trips/${tripId}`, request));

export async function deleteTrip(tripId: number): Promise<void> {
  try {
    const response = await api.delete<ApiResponse<void>>(`/trips/${tripId}`);
    if (!response.data.success) {
      throw new Error(response.data.message || "Unable to delete trip.");
    }
  } catch (error) {
    throw new Error(getApiErrorMessage(error), { cause: error });
  }
}

export const joinTrip = (invitationCode: string) =>
  requestData(api.post<ApiResponse<Trip>>("/trips/join", { invitationCode }));

export const getTripMembers = (tripId: number) =>
  requestData(api.get<ApiResponse<Member[]>>(`/trips/${tripId}/members`));

export const generateInvitation = (tripId: number) =>
  requestData(api.post<ApiResponse<{ invitationCode: string }>>(`/trips/${tripId}/invite`));

export async function removeTripMember(tripId: number, userId: number): Promise<void> {
  try {
    const response = await api.delete<ApiResponse<void>>(`/trips/${tripId}/members/${userId}`);
    if (!response.data.success) {
      throw new Error(response.data.message || "Unable to remove trip member.");
    }
  } catch (error) {
    throw new Error(getApiErrorMessage(error), { cause: error });
  }
}

export const getGroupPreferences = (tripId: number) =>
  requestData(api.get<ApiResponse<Preference[]>>(`/trips/${tripId}/preferences`));

export async function getMyPreferences(tripId: number): Promise<Preference | null> {
  try {
    return await requestData(
      api.get<ApiResponse<Preference>>(`/trips/${tripId}/preferences/me`)
    );
  } catch (error) {
    if (isNotFoundError(error)) return null;
    throw error;
  }
}

export const submitPreferences = (tripId: number, request: PreferenceRequest) =>
  requestData(api.post<ApiResponse<Preference>>(`/trips/${tripId}/preferences`, request));

export const updatePreferences = (tripId: number, request: PreferenceRequest) =>
  requestData(api.put<ApiResponse<Preference>>(`/trips/${tripId}/preferences`, request));
