package com.hrmspro.shared.events;

import java.util.UUID;

public record DepartmentUpdatedEvent(
    UUID departmentId,
    String departmentName,
    String departmentCode,
    boolean created,
    boolean headChanged,
    UUID newHeadUserId,
    UUID previousHeadUserId,
    UUID actorUserId,
    String actorName,
    String idempotencyKey
) {}
