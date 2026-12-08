package com.hrmspro.shared.events;

import java.util.UUID;

public record EmployeeCreatedEvent(
    UUID employeeId,
    String employeeCode,
    String employeeName,
    String departmentName,
    UUID employeeUserId,
    UUID actorUserId,
    String actorName,
    String idempotencyKey
) {}
