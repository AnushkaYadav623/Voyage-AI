package com.tripsync.service;

import com.tripsync.dto.request.CreateChatMessageRequest;
import com.tripsync.dto.response.ChatMessageResponse;
import com.tripsync.entity.ChatMessage;
import com.tripsync.entity.Trip;
import com.tripsync.repository.ChatMessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChatMessageService {

    private final ChatMessageRepository chatMessageRepository;
    private final TripService tripService;
    private final UserService userService;

    public ChatMessageService(ChatMessageRepository chatMessageRepository,
                              TripService tripService,
                              UserService userService) {
        this.chatMessageRepository = chatMessageRepository;
        this.tripService = tripService;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getMessages(Long tripId) {
        tripService.findTripOrThrow(tripId);
        tripService.validateMembership(tripId);
        return chatMessageRepository.findByTripIdOrderByCreatedAtAsc(tripId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public ChatMessageResponse createMessage(Long tripId, CreateChatMessageRequest request) {
        tripService.validateMembership(tripId);
        Trip trip = tripService.findTripOrThrow(tripId);
        ChatMessage message = ChatMessage.builder()
                .trip(trip)
                .sender(userService.getCurrentUser())
                .content(request.getContent().trim())
                .build();
        return mapToResponse(chatMessageRepository.save(message));
    }

    private ChatMessageResponse mapToResponse(ChatMessage message) {
        return ChatMessageResponse.builder()
                .id(message.getId())
                .tripId(message.getTrip().getId())
                .senderUserId(message.getSender().getId())
                .senderName(message.getSender().getName())
                .content(message.getContent())
                .sentAt(message.getCreatedAt())
                .build();
    }
}
