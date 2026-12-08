package com.hrmspro.modules.helpdesk.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record SupportGroupResponse(
    UUID id,
    String name,
    String code,
    String description,
    UUID departmentId,
    String departmentName,
    UUID groupLeadEmployeeId,
    String groupLeadName,
    List<GroupMemberSummary> members,
    boolean active,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    public record GroupMemberSummary(
        UUID employeeId,
        String employeeCode,
        String fullName,
        String departmentName
    ) {
    }
}
