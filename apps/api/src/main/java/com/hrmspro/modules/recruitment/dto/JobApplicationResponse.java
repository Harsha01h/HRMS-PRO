package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record JobApplicationResponse(
    UUID id,
    UUID candidateId,
    String candidateCode,
    String candidateName,
    String candidateEmail,
    BigDecimal relevantExperience,
    String skills,
    boolean hasResume,
    UUID jobOpeningId,
    String jobCode,
    String jobTitle,
    UUID departmentId,
    String departmentName,
    LocalDate applicationDate,
    RecruitmentStage currentStage,
    UUID assignedRecruiterId,
    String assignedRecruiterName,
    String screeningNotes,
    String rejectionReason,
    UUID hiredEmployeeId,
    String hiredEmployeeCode,
    OffsetDateTime hiredAt,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
