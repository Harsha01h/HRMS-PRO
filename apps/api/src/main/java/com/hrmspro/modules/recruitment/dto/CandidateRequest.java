package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.CandidateSource;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CandidateRequest(
    @Size(max = 32) String candidateCode,
    @NotBlank @Size(max = 80) String firstName,
    @NotBlank @Size(max = 80) String lastName,
    @NotBlank @Email @Size(max = 160) String email,
    @NotBlank @Size(min = 6, max = 32) String phone,
    @Size(max = 120) String currentLocation,
    @Size(max = 140) String currentCompany,
    @Size(max = 120) String currentDesignation,
    @NotNull @DecimalMin("0.0") BigDecimal totalExperience,
    @NotNull @DecimalMin("0.0") BigDecimal relevantExperience,
    @NotBlank @Size(max = 1000) String skills,
    @Size(max = 500) String qualifications,
    @Min(0) Integer noticePeriodDays,
    @DecimalMin("0.00") BigDecimal expectedSalary,
    @Size(max = 8) String currency,
    @NotNull CandidateSource source
) {
}
