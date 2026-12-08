package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.JobStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record JobOpeningStatusRequest(
    @NotNull JobStatus status,
    @Size(max = 500) String reason
) {
}
