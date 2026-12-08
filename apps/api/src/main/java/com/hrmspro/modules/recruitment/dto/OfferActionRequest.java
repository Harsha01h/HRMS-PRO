package com.hrmspro.modules.recruitment.dto;

import jakarta.validation.constraints.Size;

public record OfferActionRequest(
    @Size(max = 500) String notes
) {
}
