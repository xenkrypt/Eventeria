package com.eventeria.notifications.dto;

import com.eventeria.notifications.entity.Notification;
import com.eventeria.notifications.entity.NotificationType;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id, NotificationType type, String message, boolean read, Instant createdAt, UUID bookingId) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getMessage(),
                notification.isRead(),
                notification.getCreatedAt(),
                notification.getBookingId());
    }
}
