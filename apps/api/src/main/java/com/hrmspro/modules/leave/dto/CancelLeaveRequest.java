package com.hrmspro.modules.leave.dto;

import jakarta.validation.constraints.Size;

public record CancelLeaveRequest(
    @Size(max = 500, message = "Cancellation reason must not exceed 500 characters.")
    String reason
) {}
