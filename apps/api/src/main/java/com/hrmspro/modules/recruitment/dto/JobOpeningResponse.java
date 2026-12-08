package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.domain.WorkMode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record JobOpeningResponse(
    UUID id,
    String jobCode,
    String jobTitle,
    UUID departmentId,
    String departmentName,
    String designation,
    EmploymentType employmentType,
    String workLocation,
    WorkMode workMode,
    int numberOfVacancies,
    int filledVacancies,
    int remainingVacancies,
    BigDecimal minimumExperience,
    BigDecimal maximumExperience,
    String requiredSkills,
    String qualifications,
    String jobDescription,
    String responsibilities,
    BigDecimal salaryRangeMinimum,
    BigDecimal salaryRangeMaximum,
    String currency,
    UUID hiringManagerId,
    String hiringManagerName,
    UUID recruiterId,
    String recruiterName,
    LocalDate applicationDeadline,
    JobStatus status,
    OffsetDateTime publishedAt,
    OffsetDateTime closedAt,
    String statusReason,
    long applicationCount,
    String createdByEmail,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
