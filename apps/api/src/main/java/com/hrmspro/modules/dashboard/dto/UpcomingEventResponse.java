package com.hrmspro.modules.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record UpcomingEventResponse(
    UUID id,
    String title,
    String subtitle,
    LocalDate startDate,
    LocalDate endDate,
    BigDecimal totalDays,
    String departmentName,
    String actionUrl
) {}
