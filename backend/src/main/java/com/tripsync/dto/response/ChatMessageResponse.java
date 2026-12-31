package com.tripsync.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ChatMessageResponse {
    private Long id;
    private Long tripId;
    private Long senderUserId;
    private String senderName;
    private String content;
    private LocalDateTime sentAt;
}
