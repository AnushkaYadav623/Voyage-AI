package com.tripsync.controller;

import com.tripsync.dto.request.CreateChatMessageRequest;
import com.tripsync.dto.response.ApiResponse;
import com.tripsync.dto.response.ChatMessageResponse;
import com.tripsync.service.ChatMessageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/chat")
public class ChatMessageController {

    private final ChatMessageService chatMessageService;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatMessageController(ChatMessageService chatMessageService,
                                 SimpMessagingTemplate messagingTemplate) {
        this.chatMessageService = chatMessageService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ChatMessageResponse>>> getMessages(
            @PathVariable Long tripId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Trip chat retrieved", chatMessageService.getMessages(tripId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ChatMessageResponse>> createMessage(
            @PathVariable Long tripId,
            @Valid @RequestBody CreateChatMessageRequest request) {
        ChatMessageResponse message = chatMessageService.createMessage(tripId, request);
        messagingTemplate.convertAndSend("/topic/trip/" + tripId + "/chat", message);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Chat message sent", message));
    }
}
