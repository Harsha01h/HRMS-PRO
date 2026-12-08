package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.InterviewStatus;
import com.hrmspro.modules.recruitment.domain.InterviewType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record UpdateInterviewRequest(
    @Min(1) int interviewRound,
    @NotNull InterviewType interviewType,
    @NotNull OffsetDateTime scheduledStart,
    @NotNull OffsetDateTime scheduledEnd,
    @NotEmpty List<UUID> interviewerIds,
    @Size(max = 500) String meetingLink,
    @Size(max = 255) String location,
    @Size(max = 1000) String instructions,
    InterviewStatus status,
    @Size(max = 500) String rescheduleReason
) {
}
