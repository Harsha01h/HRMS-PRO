package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeStageRequest(
    @NotNull RecruitmentStage targetStage,
    @Size(max = 500) String reason,
    @Size(max = 1000) String screeningNotes
) {
}
