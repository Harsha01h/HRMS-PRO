package com.hrmspro.modules.helpdesk.dto;

import java.util.List;

public final class HelpdeskReportResponses {

    private HelpdeskReportResponses() {}

    public record StatusReportResponse(
        long totalTickets,
        List<StatusBucket> byStatus,
        List<PriorityBucket> byPriority,
        List<DailyVolumeBucket> dailyVolume
    ) {
        public record StatusBucket(String status, long count) {}
        public record PriorityBucket(String priority, long count) {}
        public record DailyVolumeBucket(String date, long createdCount, long resolvedCount) {}
    }

    public record CategoryReportItem(
        String categoryCode,
        String categoryName,
        long totalTickets,
        long openOrActiveCount,
        long resolvedOrClosedCount,
        long breachedCount
    ) {}

    public record SlaReportResponse(
        String metricDefinition,
        long totalTickets,
        long activeUnresolvedTickets,
        long activeOverdueTickets,
        long resolvedOrClosedTickets,
        long firstResponseEvaluatedCount,
        long firstResponseExcludedMissingCount,
        double averageFirstResponseMinutes,
        long firstResponseSlaMetCount,
        double firstResponseCompliancePercentage,
        long resolutionEvaluatedCount,
        long resolutionExcludedMissingCount,
        double averageResolutionMinutes,
        long resolutionSlaMetCount,
        double resolutionCompliancePercentage,
        long reopenedCount,
        double reopenedPercentage
    ) {}

    public record AgentPerformanceItem(
        String agentCode,
        String agentName,
        String groupNames,
        long totalAssignedTickets,
        long activeAssignedTickets,
        long resolvedOrClosedTickets,
        long breachedTickets,
        double averageResolutionMinutes,
        Double averageSatisfactionRating
    ) {}

    public record SatisfactionReportResponse(
        long totalFeedbackCount,
        double averageRating,
        long rating5Count,
        long rating4Count,
        long rating3Count,
        long rating2Count,
        long rating1Count,
        List<TicketFeedbackResponse> authorizedFeedbackItems
    ) {}
}
