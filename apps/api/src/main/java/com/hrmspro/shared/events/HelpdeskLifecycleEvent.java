package com.hrmspro.shared.events;

import java.util.List;
import java.util.UUID;

public record HelpdeskLifecycleEvent(
    Kind kind,
    UUID ticketId,
    String ticketNumber,
    String subjectContext,
    String detailNote,
    boolean confidential,
    UUID actorUserId,
    String actorEmail,
    List<UUID> recipientUserIds,
    String dedupSuffix
) {
    public enum Kind {
        TICKET_CREATED,
        TICKET_ASSIGNED,
        TICKET_REASSIGNED,
        SUPPORT_REPLY_RECEIVED,
        EMPLOYEE_REPLY_RECEIVED,
        INFO_REQUESTED,
        PRIORITY_CHANGED,
        SLA_APPROACHING,
        SLA_BREACHED,
        TICKET_ESCALATED,
        TICKET_RESOLVED,
        TICKET_CLOSED,
        TICKET_REOPENED,
        FEEDBACK_REQUESTED
    }
}
