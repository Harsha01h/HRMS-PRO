package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.recruitment.domain.WorkMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record JobOpeningRequest(
    @NotBlank @Size(max = 32) String jobCode,
    @NotBlank @Size(max = 160) String jobTitle,
    @NotNull UUID departmentId,
    @NotBlank @Size(max = 120) String designation,
    @NotNull EmploymentType employmentType,
    @NotBlank @Size(max = 120) String workLocation,
    @NotNull WorkMode workMode,
    @Min(1) int numberOfVacancies,
    @NotNull @DecimalMin("0.0") BigDecimal minimumExperience,
    @NotNull @DecimalMin("0.0") BigDecimal maximumExperience,
    @NotBlank @Size(max = 1000) String requiredSkills,
    @Size(max = 1000) String qualifications,
    @NotBlank String jobDescription,
    String responsibilities,
    @DecimalMin("0.00") BigDecimal salaryRangeMinimum,
    @DecimalMin("0.00") BigDecimal salaryRangeMaximum,
    @Size(max = 8) String currency,
    UUID hiringManagerId,
    UUID recruiterId,
    LocalDate applicationDeadline
) {
}
