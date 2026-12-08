package com.hrmspro.modules.attendance.dto;

import jakarta.validation.constraints.Size;

public record CheckOutRequest(
    @Size(max = 500, message = "Remarks must not exceed 500 characters.")
    String remarks
) {}
