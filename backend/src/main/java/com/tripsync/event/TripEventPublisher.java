package com.tripsync.event;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;

@Component
public class TripEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;
    private final SimpMessagingTemplate messagingTemplate;

    public TripEventPublisher(ApplicationEventPublisher applicationEventPublisher,
                              SimpMessagingTemplate messagingTemplate) {
        this.applicationEventPublisher = applicationEventPublisher;
        this.messagingTemplate = messagingTemplate;
    }

    public void publish(Long tripId, TripEventType eventType, Long entityId) {
        applicationEventPublisher.publishEvent(
                new TripSyncEvent(tripId, eventType, entityId, Instant.now()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void broadcast(TripSyncEvent event) {
        messagingTemplate.convertAndSend(
                "/topic/trip/" + event.tripId() + "/events", event);
    }
}
