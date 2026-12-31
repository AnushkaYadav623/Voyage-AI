import { Client } from "@stomp/stompjs";
import { useCallback, useEffect, useRef, useState } from "react";
import api from "../services/api";
import type { ChatMessage, TripSyncEvent } from "../types";

interface ApiResponse<T> {
  data: T;
}

export const TRIP_SYNC_EVENT = "trip-sync-event";
const CHAT_TOPIC = (tripId: string) => `/topic/trip/${tripId}/chat`;
const EVENTS_TOPIC = (tripId: string) => `/topic/trip/${tripId}/events`;

export function useTripSocket(tripId: string | undefined) {
  const token = localStorage.getItem("token");
  const hasToken = Boolean(token && token !== "undefined");
  const [messageState, setMessageState] = useState<{ tripId: string; messages: ChatMessage[] }>({
    tripId: "",
    messages: [],
  });
  const [connectionStatus, setConnectionStatus] = useState<"connecting" | "connected" | "disconnected">(
    hasToken ? "connecting" : "disconnected",
  );
  const [error, setError] = useState("");
  const messages = messageState.tripId === tripId ? messageState.messages : [];

  useEffect(() => {
    if (!tripId) return;
    let active = true;

    api.get<ApiResponse<ChatMessage[]>>(`/trips/${tripId}/chat`)
      .then((response) => {
        if (!active) return;
        setMessageState((current) => {
          const currentMessages = current.tripId === tripId ? current.messages : [];
          const mergedMessages = response.data.data.reduce(mergeMessage, currentMessages);
          return { tripId, messages: mergedMessages };
        });
        setError("");
      })
      .catch(() => {
        if (active) setError("Unable to load group chat history.");
      });

    if (!hasToken || !token) {
      return () => {
        active = false;
      };
    }

    const brokerUrl = new URL("/ws", import.meta.env.VITE_API_BASE_URL || window.location.origin);
    brokerUrl.protocol = brokerUrl.protocol === "https:" ? "wss:" : "ws:";

    const client = new Client({
      brokerURL: brokerUrl.toString(),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 5000,
      onWebSocketClose: () => setConnectionStatus("disconnected"),
      onWebSocketError: () => setError("Group chat connection failed. Reconnecting…"),
      onStompError: (frame) => {
        setError(frame.headers.message || "Group chat connection was rejected.");
      },
    });

    client.onConnect = () => {
      setConnectionStatus("connected");
      setError("");
      client.subscribe(CHAT_TOPIC(tripId), (frame) => {
        try {
          const message = JSON.parse(frame.body) as ChatMessage;
          if (active) {
            setMessageState((current) => ({
              tripId,
              messages: mergeMessage(current.tripId === tripId ? current.messages : [], message),
            }));
          }
        } catch {
          if (active) setError("Received an invalid group chat message.");
        }
      });
      client.subscribe(EVENTS_TOPIC(tripId), (frame) => {
        try {
          const event = JSON.parse(frame.body) as TripSyncEvent;
          if (active) {
            window.dispatchEvent(new CustomEvent<TripSyncEvent>(TRIP_SYNC_EVENT, { detail: event }));
          }
        } catch {
          if (active) setError("Received an invalid trip update event.");
        }
      });
    };
    client.activate();

    return () => {
      active = false;
      void client.deactivate();
    };
  }, [hasToken, token, tripId]);

  const sendMessage = useCallback(async (content: string) => {
    if (!tripId) throw new Error("Trip ID is missing.");
    const response = await api.post<ApiResponse<ChatMessage>>(
      `/trips/${tripId}/chat`,
      { content },
    );
    const message = response.data.data;
    setMessageState((current) => ({
      tripId,
      messages: mergeMessage(current.tripId === tripId ? current.messages : [], message),
    }));
    return message;
  }, [tripId]);

  return {
    messages,
    connectionStatus,
    error: error || (hasToken ? "" : "Sign in again to connect to group chat."),
    sendMessage,
  };
}

export function useTripSyncListener(
  tripId: string | undefined,
  listener: (event: TripSyncEvent) => void,
) {
  const listenerRef = useRef(listener);

  useEffect(() => {
    listenerRef.current = listener;
  }, [listener]);

  useEffect(() => {
    if (!tripId) return;
    const onTripEvent = (event: Event) => {
      const detail = (event as CustomEvent<TripSyncEvent>).detail;
      if (detail?.tripId === Number(tripId)) listenerRef.current(detail);
    };
    window.addEventListener(TRIP_SYNC_EVENT, onTripEvent);
    return () => window.removeEventListener(TRIP_SYNC_EVENT, onTripEvent);
  }, [tripId]);
}

function mergeMessage(messages: ChatMessage[], next: ChatMessage): ChatMessage[] {
  if (messages.some((message) => message.id === next.id)) return messages;
  return [...messages, next].sort((left, right) => left.sentAt.localeCompare(right.sentAt));
}
