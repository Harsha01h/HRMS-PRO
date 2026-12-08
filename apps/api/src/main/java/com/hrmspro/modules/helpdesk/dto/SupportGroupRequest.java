package com.hrmspro.modules.helpdesk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record SupportGroupRequest(
    @NotBlank @Size(max = 120) String name,
    @NotBlank @Size(max = 64) String code,
    @Size(max = 500) String description,
    UUID departmentId,
    UUID groupLeadEmployeeId,
    List<UUID> memberEmployeeIds,
    boolean active
) {
}
