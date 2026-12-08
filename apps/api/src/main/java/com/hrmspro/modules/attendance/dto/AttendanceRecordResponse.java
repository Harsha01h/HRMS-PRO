package com.hrmspro.modules.attendance.dto;

import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record AttendanceRecordResponse(
    UUID id,
    UUID employeeId,
    String employeeCode,
    String employeeName,
    UUID departmentId,
    String departmentName,
    LocalDate attendanceDate,
    OffsetDateTime checkInTime,
    OffsetDateTime checkOutTime,
    Integer totalWorkingMinutes,
    Integer lateMinutes,
    Integer earlyDepartureMinutes,
    AttendanceStatus status,
    String remarks,
    boolean manuallyCorrected,
    String correctionReason,
    UUID correctedByUserId,
    String correctedByName,
    OffsetDateTime correctedAt,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {}
