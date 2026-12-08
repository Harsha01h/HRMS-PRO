package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.CandidateSource;

public record SourcePerformanceItem(
    CandidateSource source,
    long candidateCount,
    long applicationCount,
    long shortlistedOrBeyondCount,
    long hiredCount
) {
}
