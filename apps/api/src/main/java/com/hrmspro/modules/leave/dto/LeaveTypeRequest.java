package com.hrmspro.modules.leave.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record LeaveTypeRequest(
    @NotBlank(message = "Leave type name is required.")
    @Size(min = 2, max = 80, message = "Leave type name must be between 2 and 80 characters.")
    String name,
    @NotBlank(message = "Leave type code is required.")
    @Size(min = 2, max = 32, message = "Leave type code must be between 2 and 32 characters.")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Use only letters, numbers, hyphens, and underscores for code.")
    String code,
    @Size(max = 500, message = "Description must not exceed 500 characters.")
    String description,
    @NotNull(message = "Default annual allowance is required.")
    @DecimalMin(value = "0.0", message = "Default annual allowance cannot be negative.")
    @DecimalMax(value = "365.0", message = "Default annual allowance cannot exceed 365 days.")
    BigDecimal defaultAnnualAllowance,
    @Min(value = 1, message = "Maximum consecutive days must be at least 1.")
    @Max(value = 365, message = "Maximum consecutive days cannot exceed 365.")
    Integer maximumConsecutiveDays,
    boolean paid,
    boolean halfDayAllowed,
    boolean active
) {}
