package com.hrmspro.modules.helpdesk.dto;

public record HelpdeskSummaryResponse(
    long totalAuthorizedTickets,
    long openTickets,
    long assignedTickets,
    long inProgressTickets,
    long waitingForEmployeeTickets,
    long resolvedTickets,
    long closedTickets,
    long overdueTickets,
    double averageResolutionMinutes,
    long resolvedEvaluatedCount,
    double slaCompliancePercentage,
    Double averageSatisfactionRating,
    long feedbackCount
) {
}
