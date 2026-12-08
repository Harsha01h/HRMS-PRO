package com.hrmspro.modules.recruitment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateApplicationRequest(
    @NotNull UUID candidateId,
    @NotNull UUID jobOpeningId,
    UUID assignedRecruiterId,
    @Size(max = 1000) String screeningNotes
) {
}
