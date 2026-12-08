package com.hrmspro.modules.helpdesk.dto;

import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class TicketMutationRequests {

    private TicketMutationRequests() {}

    public record AssignTicketRequest(
        UUID assigneeEmployeeId,
        UUID supportGroupId,
        @Size(max = 600) String reason
    ) {
    }

    public record ChangePriorityRequest(
        @NotNull TicketPriority priority,
        @Size(max = 600) String reason
    ) {
    }

    public record ChangeStatusRequest(
        @NotNull TicketStatus status,
        @Size(max = 2000) String reason
    ) {
    }

    public record ActionReasonRequest(
        @Size(max = 2000) String reason
    ) {
    }

    public record ResolveTicketRequest(
        @NotBlank @Size(max = 2000) String resolutionSummary
    ) {
    }

    public record PostMessageRequest(
        @NotBlank @Size(max = 4000) String message,
        boolean requestAdditionalInfo
    ) {
    }

    public record SubmitFeedbackRequest(
        @Min(1) @Max(5) int rating,
        @Size(max = 1000) String comments
    ) {
    }
}
