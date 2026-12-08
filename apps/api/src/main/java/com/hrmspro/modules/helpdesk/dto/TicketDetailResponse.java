package com.hrmspro.modules.helpdesk.dto;

import java.util.List;

public record TicketDetailResponse(
    TicketResponse ticket,
    List<TicketAttachmentResponse> attachments,
    List<TicketHistoryResponse> history,
    List<TicketEscalationResponse> escalations,
    TicketFeedbackResponse feedback,
    boolean viewerIsSupportStaff,
    boolean viewerIsRequester,
    boolean canSubmitFeedback,
    boolean canReopen,
    String relatedNavigationPath
) {
}
