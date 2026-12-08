package com.hrmspro.modules.documents.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentVersionResponse(
    UUID id,
    int versionNumber,
    String originalFileName,
    String contentType,
    long fileSize,
    String checksum,
    String scanNote,
    UUID uploadedByUserId,
    String uploadedByName,
    OffsetDateTime uploadDate,
    String changeReason
) {
}
