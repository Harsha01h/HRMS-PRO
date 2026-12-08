package com.hrmspro.shared.events;

import java.time.LocalDate;
import java.util.UUID;

public record AttendanceCorrectedEvent(
    UUID recordId,
    UUID employeeId,
    UUID employeeUserId,
    String employeeCode,
    String employeeName,
    LocalDate attendanceDate,
    String status,
    UUID actorUserId,
    String actorName,
    String idempotencyKey
) {}
