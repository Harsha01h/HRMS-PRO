package com.hrmspro.modules.documents.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentAuditLogResponse(
    UUID id,
    String action,
    UUID performedByUserId,
    String performedByName,
    OffsetDateTime performedAt,
    String reason,
    String relevantMetadata
) {
}
