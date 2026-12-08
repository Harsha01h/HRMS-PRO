package com.hrmspro.modules.helpdesk.dto;

import com.hrmspro.modules.helpdesk.domain.EscalationStatus;
import java.time.OffsetDateTime;
import java.util.UUID;

public record TicketEscalationResponse(
    UUID id,
    int escalationLevel,
    String escalationKind,
    String escalationReason,
    UUID escalatedToUserId,
    String escalatedToName,
    OffsetDateTime escalatedAt,
    OffsetDateTime acknowledgedAt,
    EscalationStatus status
) {
}
