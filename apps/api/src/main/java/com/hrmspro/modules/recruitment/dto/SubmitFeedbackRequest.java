package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.HiringRecommendation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmitFeedbackRequest(
    @Min(1) @Max(5) int technicalRating,
    @Min(1) @Max(5) int communicationRating,
    @Min(1) @Max(5) int relevantExperienceRating,
    @Min(1) @Max(5) int roleSuitabilityRating,
    @Min(1) @Max(5) int overallRating,
    @Size(max = 1000) String strengths,
    @Size(max = 1000) String improvementAreas,
    @Size(max = 2000) String comments,
    @NotNull HiringRecommendation recommendation
) {
}
