package com.hrmspro.modules.dashboard.dto;

import com.hrmspro.modules.dashboard.domain.ActivityEventType;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ActivityFeedItemResponse(
    UUID id,
    ActivityEventType eventType,
    String title,
    String description,
    String actorName,
    String relatedEntityType,
    UUID relatedEntityId,
    String actionUrl,
    OffsetDateTime occurredAt
) {}
