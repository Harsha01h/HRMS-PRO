package com.hrmspro.modules.helpdesk.dto;

import com.hrmspro.modules.helpdesk.domain.SlaCalendarType;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SlaPolicyRequest(
    @NotBlank @Size(max = 120) String name,
    @Size(max = 500) String description,
    @NotNull TicketPriority priority,
    @Min(5) @Max(43200) int firstResponseMinutes,
    @Min(15) @Max(129600) int resolutionMinutes,
    @NotNull SlaCalendarType calendarType,
    boolean pauseOnWaitingForEmployee,
    boolean escalationEnabled,
    boolean active
) {
}
