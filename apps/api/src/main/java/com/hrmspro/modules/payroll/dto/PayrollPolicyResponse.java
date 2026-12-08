package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.ProrationBasis;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PayrollPolicyResponse(
    UUID id,
    String code,
    String currencyCode,
    ProrationBasis prorationBasis,
    boolean treatMissingAttendanceAsAbsent,
    boolean autoPublishPayslipsOnFinalize,
    boolean enableLateDeduction,
    int lateThresholdDays,
    BigDecimal latePenaltyFractionPerUnit,
    boolean enableOvertimePay,
    BigDecimal overtimeMultiplier,
    String companyDisplayName,
    OffsetDateTime updatedAt
) {
}
