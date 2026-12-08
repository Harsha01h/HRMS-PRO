package com.hrmspro.modules.helpdesk.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record TicketFeedbackResponse(
    UUID id,
    UUID ticketId,
    String ticketNumber,
    UUID submittedByUserId,
    String submittedByName,
    int rating,
    String comments,
    OffsetDateTime submittedAt
) {
}
