package com.hrmspro.modules.leave.dto;

import jakarta.validation.constraints.Size;

public record ReviewLeaveRequest(
    @Size(max = 1000, message = "Comments must not exceed 1000 characters.")
    String comments
) {}
