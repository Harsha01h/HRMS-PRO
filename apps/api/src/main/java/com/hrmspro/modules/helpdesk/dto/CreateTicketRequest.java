package com.hrmspro.modules.helpdesk.dto;

import com.hrmspro.modules.helpdesk.domain.RelatedEntityType;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateTicketRequest(
    @NotNull UUID categoryId,
    @NotBlank @Size(max = 200) String subject,
    @NotBlank @Size(max = 4000) String description,
    TicketPriority priority,
    UUID onBehalfOfEmployeeId,
    String behalfReason,
    RelatedEntityType relatedEntityType,
    UUID relatedEntityId
) {
}
