package com.hrmspro.shared.events;

import java.time.LocalDate;
import java.util.UUID;

public record LeaveLifecycleEvent(
    UUID leaveRequestId,
    UUID employeeId,
    UUID employeeUserId,
    String employeeCode,
    String employeeName,
    UUID reportingManagerUserId,
    UUID departmentHeadUserId,
    String leaveTypeName,
    LocalDate startDate,
    LocalDate endDate,
    Action action,
    UUID actorUserId,
    String actorName,
    String idempotencyKey
) {
    public enum Action {
        REQUESTED,
        APPROVED,
        REJECTED,
        CANCELLED
    }
}
