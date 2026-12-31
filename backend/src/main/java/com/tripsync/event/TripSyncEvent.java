package com.tripsync.event;

import java.time.Instant;

public record TripSyncEvent(
        Long tripId,
        TripEventType eventType,
        Long entityId,
        Instant occurredAt) {
}
