package com.hrmspro.modules.notification.dto;

import com.hrmspro.modules.notification.domain.NotificationType;
import java.time.OffsetDateTime;
import java.util.UUID;

public record NotificationResponse(
    UUID id,
    String title,
    String message,
    NotificationType notificationType,
    boolean read,
    OffsetDateTime readAt,
    String relatedEntityType,
    UUID relatedEntityId,
    String actionUrl,
    OffsetDateTime createdAt
) {}
