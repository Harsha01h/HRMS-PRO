package com.hrmspro.modules.documents.dto;

import jakarta.validation.constraints.Size;

public record DocumentActionRequest(
    @Size(max = 600) String reason,
    Boolean requireNewAcknowledgment
) {
}
