package com.hrmspro.modules.helpdesk.dto;

import com.hrmspro.modules.helpdesk.domain.MessageType;
import com.hrmspro.modules.helpdesk.domain.MessageVisibility;
import java.time.OffsetDateTime;
import java.util.UUID;

public record TicketMessageResponse(
    UUID id,
    UUID ticketId,
    UUID authorUserId,
    String authorName,
    String authorRoleLabel,
    String message,
    MessageType messageType,
    MessageVisibility visibility,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
