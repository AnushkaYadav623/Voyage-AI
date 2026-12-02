import type { TripNotification } from "../types";

export function getNotificationNavigationPath(notification: TripNotification): string | null {
  const actionPath = notification.actionUrl?.match(/^\/trips\/(\d+)(?:\/(polls|expenses|itineraries))?/);
  const tripId = notification.tripId ?? (actionPath ? Number(actionPath[1]) : null);

  if (tripId == null) {
    return notification.actionUrl?.startsWith("/") ? notification.actionUrl : null;
  }

  const type = notification.notificationType;
  if (type.includes("POLL") || actionPath?.[2] === "polls") return `/voting/${tripId}`;
  if (type.includes("EXPENSE") || actionPath?.[2] === "expenses") return `/expenses/${tripId}`;
  if (type.includes("ITINERARY") || actionPath?.[2] === "itineraries") return `/itinerary/${tripId}`;
  if (type.includes("RECOMMENDATION")) return `/recommendations/${tripId}`;
  if (type.includes("PREFERENCE")) return `/preferences/${tripId}`;
  return `/trips/${tripId}`;
}
