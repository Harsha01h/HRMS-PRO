package com.hrmspro.modules.recruitment.dto;

import java.util.List;

public record HiringReportResponse(
    long totalInterviews,
    long completedInterviews,
    double interviewCompletionRatePercent,
    long releasedOrDecidedOffers,
    long acceptedOffers,
    double offerAcceptanceRatePercent,
    long totalVacancies,
    long filledVacancies,
    double vacancyFulfillmentRatePercent,
    Double averageTimeToHireDays,
    Double averageTimeToFillDays,
    String timeToHireDefinition,
    String timeToFillDefinition,
    List<MonthlyHire> monthlyHires
) {
    public record MonthlyHire(
        String month,
        long hiresCount
    ) {
    }
}
