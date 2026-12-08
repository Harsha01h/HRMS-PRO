package com.hrmspro.modules.user.dto;

import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import java.time.OffsetDateTime;
import java.util.UUID;

public record UserResponse(
    UUID id,
    String firstName,
    String lastName,
    String email,
    String phone,
    Role role,
    String department,
    String designation,
    String employeeId,
    AccountStatus status,
    String profilePicture,
    OffsetDateTime createdDate,
    OffsetDateTime updatedDate
) {
}

