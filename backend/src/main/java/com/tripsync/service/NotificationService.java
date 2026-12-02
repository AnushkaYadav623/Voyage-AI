package com.tripsync.service;

import com.tripsync.dto.response.NotificationResponse;
import com.tripsync.entity.Notification;
import com.tripsync.entity.Trip;
import com.tripsync.entity.TripMember;
import com.tripsync.exception.ResourceNotFoundException;
import com.tripsync.repository.NotificationRepository;
import com.tripsync.repository.TripMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final TripMemberRepository tripMemberRepository;
    private final UserService userService;

    public NotificationService(
            NotificationRepository notificationRepository,
            TripMemberRepository tripMemberRepository,
            UserService userService) {
        this.notificationRepository = notificationRepository;
        this.tripMemberRepository = tripMemberRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(boolean unreadOnly) {
        Long userId = userService.getCurrentUserId();
        List<Notification> notifications = unreadOnly
                ? notificationRepository.findByUserIdAndIsReadOrderByCreatedAtDesc(userId, false)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return notifications.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long getUnreadCount() {
        return notificationRepository.countByUserIdAndIsRead(userService.getCurrentUserId(), false);
    }

    @Transactional
    public NotificationResponse markAsRead(Long notificationId) {
        Long userId = userService.getCurrentUserId();
        Notification notification = notificationRepository.findById(notificationId)
                .filter(item -> Objects.equals(item.getUser().getId(), userId))
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", notificationId));
        notification.setIsRead(true);
        return mapToResponse(notificationRepository.save(notification));
    }

    @Transactional
    public long markAllAsRead() {
        Long userId = userService.getCurrentUserId();
        List<Notification> unread = notificationRepository
                .findByUserIdAndIsReadOrderByCreatedAtDesc(userId, false);
        unread.forEach(notification -> notification.setIsRead(true));
        notificationRepository.saveAll(unread);
        return unread.size();
    }

    @Transactional
    public void notifyTripMembers(
            Trip trip,
            Long excludedUserId,
            Notification.NotificationType type,
            String message,
            String actionUrl) {
        List<Notification> notifications = tripMemberRepository.findByTripId(trip.getId()).stream()
                .map(TripMember::getUser)
                .filter(user -> !Objects.equals(user.getId(), excludedUserId))
                .map(user -> Notification.builder()
                        .user(user)
                        .trip(trip)
                        .message(message)
                        .notificationType(type)
                        .isRead(false)
                        .actionUrl(actionUrl)
                        .build())
                .collect(Collectors.toList());
        notificationRepository.saveAll(notifications);
    }

    private NotificationResponse mapToResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .tripId(notification.getTrip() == null ? null : notification.getTrip().getId())
                .message(notification.getMessage())
                .notificationType(notification.getNotificationType())
                .isRead(notification.getIsRead())
                .actionUrl(notification.getActionUrl())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
