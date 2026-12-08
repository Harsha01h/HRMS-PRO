package com.hrmspro.modules.helpdesk.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record TicketHistoryResponse(
    UUID id,
    String action,
    String previousValue,
    String newValue,
    UUID performedByUserId,
    String performedByName,
    String reason,
    OffsetDateTime performedAt
) {
}
