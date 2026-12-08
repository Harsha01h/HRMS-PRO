package com.hrmspro.modules.helpdesk.dto;

import com.hrmspro.modules.helpdesk.domain.SlaCalendarType;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import java.time.OffsetDateTime;
import java.util.UUID;

public record SlaPolicyResponse(
    UUID id,
    String name,
    String description,
    TicketPriority priority,
    int firstResponseMinutes,
    int resolutionMinutes,
    SlaCalendarType calendarType,
    boolean pauseOnWaitingForEmployee,
    boolean escalationEnabled,
    boolean active,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
