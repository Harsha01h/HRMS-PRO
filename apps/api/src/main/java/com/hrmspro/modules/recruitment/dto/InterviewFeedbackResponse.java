package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.HiringRecommendation;
import java.time.OffsetDateTime;
import java.util.UUID;

public record InterviewFeedbackResponse(
    UUID id,
    UUID interviewId,
    UUID interviewerEmployeeId,
    String interviewerCode,
    String interviewerName,
    int technicalRating,
    int communicationRating,
    int relevantExperienceRating,
    int roleSuitabilityRating,
    int overallRating,
    String strengths,
    String improvementAreas,
    String comments,
    HiringRecommendation recommendation,
    OffsetDateTime submittedAt
) {
}
