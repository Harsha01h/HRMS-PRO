package com.hrmspro.modules.leave.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record AdjustLeaveBalanceRequest(
    @NotNull(message = "Allocated days are required.")
    @DecimalMin(value = "0.0", message = "Allocated days cannot be negative.")
    @DecimalMax(value = "365.0", message = "Allocated days cannot exceed 365.")
    BigDecimal allocatedDays,
    @NotNull(message = "Used days are required.")
    @DecimalMin(value = "0.0", message = "Used days cannot be negative.")
    @DecimalMax(value = "365.0", message = "Used days cannot exceed 365.")
    BigDecimal usedDays,
    @NotBlank(message = "Adjustment reason is required.")
    @Size(min = 3, max = 500, message = "Adjustment reason must be between 3 and 500 characters.")
    String reason
) {}
