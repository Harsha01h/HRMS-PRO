package com.hrmspro.shared.events;

import java.util.UUID;

public record EmployeeStatusChangedEvent(
    UUID employeeId,
    String employeeCode,
    String employeeName,
    UUID employeeUserId,
    String previousStatus,
    String newStatus,
    UUID actorUserId,
    String actorName,
    String idempotencyKey
) {}
