package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.employee.domain.EmploymentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record JobOfferRequest(
    @NotNull UUID applicationId,
    @NotBlank @Size(max = 120) String designation,
    @NotNull UUID departmentId,
    @NotNull EmploymentType employmentType,
    @NotNull @DecimalMin("1.00") BigDecimal offeredAnnualCtc,
    @NotNull @DecimalMin("1.00") BigDecimal offeredMonthlyGross,
    @Size(max = 8) String currency,
    @NotNull LocalDate proposedJoiningDate,
    @NotNull LocalDate offerExpiryDate,
    String terms
) {
}
