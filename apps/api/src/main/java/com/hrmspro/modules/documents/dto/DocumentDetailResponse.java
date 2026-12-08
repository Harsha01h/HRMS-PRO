package com.hrmspro.modules.documents.dto;

import java.util.List;

public record DocumentDetailResponse(
    DocumentResponse document,
    List<DocumentVersionResponse> versions,
    List<DocumentAuditLogResponse> auditLogs,
    List<DocumentAcknowledgmentResponse> acknowledgments
) {
}
