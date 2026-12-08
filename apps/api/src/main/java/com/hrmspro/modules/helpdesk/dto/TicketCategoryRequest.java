package com.hrmspro.modules.helpdesk.dto;

import com.hrmspro.modules.helpdesk.domain.ConfidentialityLevel;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record TicketCategoryRequest(
    @NotBlank @Size(max = 120) String name,
    @NotBlank @Size(max = 64) String code,
    @Size(max = 500) String description,
    @NotNull TicketPriority defaultPriority,
    UUID assignedDepartmentId,
    UUID defaultSupportGroupId,
    UUID slaPolicyId,
    @NotNull ConfidentialityLevel confidentialityLevel,
    boolean active
) {
}
