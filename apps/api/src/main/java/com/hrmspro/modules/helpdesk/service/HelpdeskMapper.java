package com.hrmspro.modules.helpdesk.service;

import com.hrmspro.modules.helpdesk.domain.HelpdeskTicket;
import com.hrmspro.modules.helpdesk.domain.SLAPolicy;
import com.hrmspro.modules.helpdesk.domain.SupportGroup;
import com.hrmspro.modules.helpdesk.domain.TicketAttachment;
import com.hrmspro.modules.helpdesk.domain.TicketCategory;
import com.hrmspro.modules.helpdesk.domain.TicketEscalation;
import com.hrmspro.modules.helpdesk.domain.TicketFeedback;
import com.hrmspro.modules.helpdesk.domain.TicketHistory;
import com.hrmspro.modules.helpdesk.domain.TicketMessage;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import com.hrmspro.modules.helpdesk.dto.SlaPolicyResponse;
import com.hrmspro.modules.helpdesk.dto.SupportGroupResponse;
import com.hrmspro.modules.helpdesk.dto.TicketAttachmentResponse;
import com.hrmspro.modules.helpdesk.dto.TicketCategoryResponse;
import com.hrmspro.modules.helpdesk.dto.TicketEscalationResponse;
import com.hrmspro.modules.helpdesk.dto.TicketFeedbackResponse;
import com.hrmspro.modules.helpdesk.dto.TicketHistoryResponse;
import com.hrmspro.modules.helpdesk.dto.TicketMessageResponse;
import com.hrmspro.modules.helpdesk.dto.TicketResponse;
import com.hrmspro.modules.user.domain.User;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class HelpdeskMapper {

    private static final EnumSet<TicketStatus> TERMINAL_STATUSES = EnumSet.of(
        TicketStatus.RESOLVED,
        TicketStatus.CLOSED,
        TicketStatus.CANCELLED
    );

    public SlaPolicyResponse toSlaPolicyResponse(SLAPolicy p) {
        return new SlaPolicyResponse(
            p.getId(),
            p.getName(),
            p.getDescription(),
            p.getPriority(),
            p.getFirstResponseMinutes(),
            p.getResolutionMinutes(),
            p.getCalendarType(),
            p.isPauseOnWaitingForEmployee(),
            p.isEscalationEnabled(),
            p.isActive(),
            p.getCreatedAt(),
            p.getUpdatedAt()
        );
    }

    public SupportGroupResponse toSupportGroupResponse(SupportGroup g) {
        List<SupportGroupResponse.GroupMemberSummary> members = g.getMembers().stream()
            .sorted(Comparator.comparing(m -> m.getEmployeeCode() != null ? m.getEmployeeCode() : ""))
            .map(m -> new SupportGroupResponse.GroupMemberSummary(
                m.getId(),
                m.getEmployeeCode(),
                (m.getFirstName() + " " + m.getLastName()).trim(),
                m.getDepartment() != null ? m.getDepartment().getDepartmentName() : "Unassigned"
            ))
            .toList();

        return new SupportGroupResponse(
            g.getId(),
            g.getName(),
            g.getCode(),
            g.getDescription(),
            g.getDepartment() != null ? g.getDepartment().getId() : null,
            g.getDepartment() != null ? g.getDepartment().getDepartmentName() : null,
            g.getGroupLead() != null ? g.getGroupLead().getId() : null,
            g.getGroupLead() != null ? (g.getGroupLead().getFirstName() + " " + g.getGroupLead().getLastName()).trim() : null,
            members,
            g.isActive(),
            g.getCreatedAt(),
            g.getUpdatedAt()
        );
    }

    public TicketCategoryResponse toCategoryResponse(TicketCategory c) {
        return new TicketCategoryResponse(
            c.getId(),
            c.getName(),
            c.getCode(),
            c.getDescription(),
            c.getDefaultPriority(),
            c.getAssignedDepartment() != null ? c.getAssignedDepartment().getId() : null,
            c.getAssignedDepartment() != null ? c.getAssignedDepartment().getDepartmentName() : null,
            c.getDefaultSupportGroup() != null ? c.getDefaultSupportGroup().getId() : null,
            c.getDefaultSupportGroup() != null ? c.getDefaultSupportGroup().getName() : null,
            c.getSlaPolicy() != null ? c.getSlaPolicy().getId() : null,
            c.getSlaPolicy() != null ? c.getSlaPolicy().getName() : null,
            c.getConfidentialityLevel(),
            c.isActive(),
            c.getCreatedAt(),
            c.getUpdatedAt()
        );
    }

    public TicketResponse toTicketResponse(HelpdeskTicket t, OffsetDateTime now) {
        boolean slaPaused = t.getStatus() == TicketStatus.WAITING_FOR_EMPLOYEE && t.isSlaPauseOnWaiting();
        OffsetDateTime effectiveRefTime = slaPaused && t.getWaitingStartedAt() != null ? t.getWaitingStartedAt() : now;

        boolean firstResponseOverdueNow = t.getFirstRespondedAt() == null
            && !TERMINAL_STATUSES.contains(t.getStatus())
            && !slaPaused
            && effectiveRefTime.isAfter(t.getFirstResponseDueAt());

        boolean resolutionOverdueNow = !TERMINAL_STATUSES.contains(t.getStatus())
            && !slaPaused
            && effectiveRefTime.isAfter(t.getResolutionDueAt());

        long frRemaining = t.getFirstRespondedAt() != null
            ? 0L
            : Duration.between(effectiveRefTime, t.getFirstResponseDueAt()).toMinutes();

        long resRemaining = TERMINAL_STATUSES.contains(t.getStatus())
            ? 0L
            : Duration.between(effectiveRefTime, t.getResolutionDueAt()).toMinutes();

        String relatedLabel = t.getRelatedEntityType() != null && t.getRelatedEntityId() != null
            ? t.getRelatedEntityType().name().replace('_', ' ') + " (" + t.getRelatedEntityId().toString().substring(0, 8) + ")"
            : null;

        return new TicketResponse(
            t.getId(),
            t.getTicketNumber(),
            t.getSubject(),
            t.getDescription(),
            t.getCategory().getId(),
            t.getCategory().getCode(),
            t.getCategory().getName(),
            t.getPriority(),
            t.getStatus(),
            t.getRequester().getId(),
            t.getRequester().getEmployeeCode(),
            (t.getRequester().getFirstName() + " " + t.getRequester().getLastName()).trim(),
            t.getRequester().getDepartment() != null ? t.getRequester().getDepartment().getDepartmentName() : "Unassigned",
            t.getCreatedByUser().getId(),
            formatUserName(t.getCreatedByUser()),
            t.getAssignedTo() != null ? t.getAssignedTo().getId() : null,
            t.getAssignedTo() != null ? t.getAssignedTo().getEmployeeCode() : null,
            t.getAssignedTo() != null ? (t.getAssignedTo().getFirstName() + " " + t.getAssignedTo().getLastName()).trim() : null,
            t.getAssignedGroup() != null ? t.getAssignedGroup().getId() : null,
            t.getAssignedGroup() != null ? t.getAssignedGroup().getName() : null,
            t.getRelatedEntityType(),
            t.getRelatedEntityId(),
            relatedLabel,
            t.getConfidentialityLevel(),
            t.getSlaPolicyName(),
            t.getSlaCalendarType(),
            t.isSlaPauseOnWaiting(),
            t.getFirstResponseMinutesTarget(),
            t.getResolutionMinutesTarget(),
            t.getFirstResponseDueAt(),
            t.getResolutionDueAt(),
            t.getFirstRespondedAt(),
            t.isFirstResponseBreached() || firstResponseOverdueNow,
            t.isResolutionBreached() || resolutionOverdueNow,
            firstResponseOverdueNow,
            resolutionOverdueNow,
            frRemaining,
            resRemaining,
            slaPaused,
            t.getTotalPausedSeconds(),
            t.getResolvedAt(),
            t.getClosedAt(),
            t.getReopenedAt(),
            t.getReopenCount(),
            t.getResolutionSummary(),
            t.getCancellationReason(),
            t.getEscalationLevel(),
            t.getCreatedAt(),
            t.getUpdatedAt(),
            t.getVersion()
        );
    }

    public TicketMessageResponse toMessageResponse(TicketMessage m) {
        return new TicketMessageResponse(
            m.getId(),
            m.getTicket().getId(),
            m.getAuthor().getId(),
            formatUserName(m.getAuthor()),
            m.getAuthor().getRole().name(),
            m.getMessage(),
            m.getMessageType(),
            m.getVisibility(),
            m.getCreatedAt(),
            m.getUpdatedAt()
        );
    }

    public TicketAttachmentResponse toAttachmentResponse(TicketAttachment a) {
        return new TicketAttachmentResponse(
            a.getId(),
            a.getTicket().getId(),
            a.getMessageReference() != null ? a.getMessageReference().getId() : null,
            a.getUploadedBy().getId(),
            formatUserName(a.getUploadedBy()),
            a.getOriginalFileName(),
            a.getContentType(),
            a.getFileSize(),
            a.getChecksum(),
            a.getScanNote(),
            a.getCreatedAt()
        );
    }

    public TicketHistoryResponse toHistoryResponse(TicketHistory h) {
        return new TicketHistoryResponse(
            h.getId(),
            h.getAction().name(),
            h.getPreviousValue(),
            h.getNewValue(),
            h.getPerformedBy() != null ? h.getPerformedBy().getId() : null,
            formatUserName(h.getPerformedBy()),
            h.getReason(),
            h.getPerformedAt()
        );
    }

    public TicketEscalationResponse toEscalationResponse(TicketEscalation e) {
        return new TicketEscalationResponse(
            e.getId(),
            e.getEscalationLevel(),
            e.getEscalationKind(),
            e.getEscalationReason(),
            e.getEscalatedTo() != null ? e.getEscalatedTo().getId() : null,
            formatUserName(e.getEscalatedTo()),
            e.getEscalatedAt(),
            e.getAcknowledgedAt(),
            e.getStatus()
        );
    }

    public TicketFeedbackResponse toFeedbackResponse(TicketFeedback f) {
        return new TicketFeedbackResponse(
            f.getId(),
            f.getTicket().getId(),
            f.getTicket().getTicketNumber(),
            f.getSubmittedBy().getId(),
            formatUserName(f.getSubmittedBy()),
            f.getRating(),
            f.getComments(),
            f.getSubmittedAt()
        );
    }

    private String formatUserName(User u) {
        if (u == null) {
            return "System";
        }
        return (u.getFirstName() + " " + u.getLastName()).trim();
    }
}
