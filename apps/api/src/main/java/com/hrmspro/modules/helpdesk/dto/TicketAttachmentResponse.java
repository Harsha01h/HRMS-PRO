package com.hrmspro.modules.helpdesk.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record TicketAttachmentResponse(
    UUID id,
    UUID ticketId,
    UUID messageId,
    UUID uploadedByUserId,
    String uploadedByName,
    String originalFileName,
    String contentType,
    long fileSize,
    String checksum,
    String scanNote,
    OffsetDateTime createdAt
) {
}
