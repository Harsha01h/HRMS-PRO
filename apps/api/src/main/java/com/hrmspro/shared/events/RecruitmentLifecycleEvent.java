package com.hrmspro.shared.events;

import java.util.List;
import java.util.UUID;

public record RecruitmentLifecycleEvent(
    Kind kind,
    UUID entityId,
    String entityType,
    String titleContext,
    UUID actorUserId,
    String actorEmail,
    List<UUID> recipientUserIds
) {
    public enum Kind {
        INTERVIEW_SCHEDULED,
        INTERVIEW_RESCHEDULED,
        INTERVIEW_CANCELLED,
        INTERVIEW_FEEDBACK_PENDING,
        OFFER_APPROVAL_REQUESTED,
        OFFER_APPROVED,
        OFFER_ACCEPTED,
        CANDIDATE_HIRED
    }
}
