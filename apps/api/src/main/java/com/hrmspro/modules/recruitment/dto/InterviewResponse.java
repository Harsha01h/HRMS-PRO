package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.InterviewStatus;
import com.hrmspro.modules.recruitment.domain.InterviewType;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record InterviewResponse(
    UUID id,
    UUID applicationId,
    UUID candidateId,
    String candidateCode,
    String candidateName,
    UUID jobOpeningId,
    String jobCode,
    String jobTitle,
    int interviewRound,
    InterviewType interviewType,
    OffsetDateTime scheduledStart,
    OffsetDateTime scheduledEnd,
    List<InterviewerSummary> interviewers,
    String meetingLink,
    String location,
    String instructions,
    InterviewStatus status,
    String cancellationReason,
    String rescheduleReason,
    int feedbackCount,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    public record InterviewerSummary(
        UUID employeeId,
        String employeeCode,
        String name,
        String designation
    ) {
    }
}
