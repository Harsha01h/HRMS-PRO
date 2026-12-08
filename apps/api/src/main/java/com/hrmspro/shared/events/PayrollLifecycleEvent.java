package com.hrmspro.shared.events;

import java.util.List;
import java.util.UUID;

public record PayrollLifecycleEvent(
    Kind kind,
    UUID payrollRunId,
    int payrollMonth,
    int payrollYear,
    UUID actorUserId,
    String actorEmail,
    List<UUID> recipientUserIds
) {
    public enum Kind {
        CALCULATED,
        APPROVED,
        FINALIZED,
        PAYSLIPS_PUBLISHED,
        FAILED
    }
}
