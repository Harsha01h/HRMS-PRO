package com.hrmspro.modules.recruitment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelInterviewRequest(
    @NotBlank @Size(max = 500) String reason
) {
}
