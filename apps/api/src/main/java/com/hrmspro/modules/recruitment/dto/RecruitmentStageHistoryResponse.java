package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import java.time.OffsetDateTime;
import java.util.UUID;

public record RecruitmentStageHistoryResponse(
    UUID id,
    RecruitmentStage previousStage,
    RecruitmentStage newStage,
    String changedByEmail,
    String changedByName,
    String reason,
    OffsetDateTime changedAt
) {
}
