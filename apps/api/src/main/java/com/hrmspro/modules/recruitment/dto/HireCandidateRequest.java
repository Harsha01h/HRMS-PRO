package com.hrmspro.modules.recruitment.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

public record HireCandidateRequest(
    @Size(min = 2, max = 32)
    @Pattern(regexp = "^[A-Za-z0-9_-]+$")
    String employeeCode,
    UUID reportingManagerId,
    LocalDate dateOfJoining,
    @Size(max = 120) String workLocation,
    boolean createSalaryAssignment,
    UUID salaryStructureId,
    @Size(max = 500) String overrideVacancyLimitReason
) {
}
