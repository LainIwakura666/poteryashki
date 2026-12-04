package org.yasha.notification.dto;

import org.yasha.notification.entity.Notification;

import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificationResponse(
        UUID id, String type, String title, String body,
        OffsetDateTime readAt, OffsetDateTime createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(),
                n.getBody(), n.getReadAt(), n.getCreatedAt());
    }
}