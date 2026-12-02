package com.tripsync.dto.response;

import com.tripsync.entity.Notification;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationResponse {
    private Long id;
    private Long tripId;
    private String message;
    private Notification.NotificationType notificationType;
    private Boolean isRead;
    private String actionUrl;
    private LocalDateTime createdAt;
}
