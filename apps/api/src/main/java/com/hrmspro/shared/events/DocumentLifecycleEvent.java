package com.hrmspro.shared.events;

import java.util.List;
import java.util.UUID;

public record DocumentLifecycleEvent(
    Kind kind,
    UUID entityId,
    String entityType,
    String titleContext,
    String detailNote,
    UUID actorUserId,
    String actorEmail,
    List<UUID> recipientUserIds,
    String dedupSuffix
) {
    public enum Kind {
        DOCUMENT_UPLOADED_FOR_VERIFICATION,
        DOCUMENT_VERIFIED,
        DOCUMENT_REJECTED,
        DOCUMENT_ARCHIVED,
        DOCUMENT_REQUESTED,
        DOCUMENT_REQUEST_DUE_SOON,
        DOCUMENT_REQUEST_OVERDUE,
        DOCUMENT_EXPIRING_SOON,
        DOCUMENT_EXPIRED,
        POLICY_PUBLISHED,
        POLICY_ACKNOWLEDGMENT_REQUIRED,
        POLICY_ACKNOWLEDGED
    }
}
