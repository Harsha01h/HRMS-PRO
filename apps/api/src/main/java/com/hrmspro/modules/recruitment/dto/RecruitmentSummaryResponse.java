package com.hrmspro.modules.recruitment.dto;

public record RecruitmentSummaryResponse(
    long openJobsCount,
    long totalVacancies,
    long filledVacancies,
    long totalApplications,
    long shortlistedCount,
    long upcomingInterviewsCount,
    long pendingOffersCount,
    long acceptedOffersCount,
    long hiredCount
) {
}
