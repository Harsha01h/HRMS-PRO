package com.hrmspro.modules.helpdesk.domain;

import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "helpdesk_tickets",
    indexes = {
        @Index(name = "idx_hd_ticket_number", columnList = "ticket_number"),
        @Index(name = "idx_hd_ticket_status", columnList = "status"),
        @Index(name = "idx_hd_ticket_category", columnList = "category_id"),
        @Index(name = "idx_hd_ticket_requester", columnList = "requester_employee_id"),
        @Index(name = "idx_hd_ticket_assignee", columnList = "assigned_to_employee_id"),
        @Index(name = "idx_hd_ticket_group", columnList = "assigned_group_id"),
        @Index(name = "idx_hd_ticket_sla_fr", columnList = "first_response_due_at"),
        @Index(name = "idx_hd_ticket_sla_res", columnList = "resolution_due_at")
    }
)
public class HelpdeskTicket {

    @Id
    private UUID id;

    @Column(name = "ticket_number", nullable = false, unique = true, length = 32)
    private String ticketNumber;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(nullable = false, length = 4000)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private TicketCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TicketPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TicketStatus status = TicketStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_employee_id", nullable = false)
    private Employee requester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdByUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to_employee_id")
    private Employee assignedTo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_group_id")
    private SupportGroup assignedGroup;

    @Enumerated(EnumType.STRING)
    @Column(name = "related_entity_type", length = 32)
    private RelatedEntityType relatedEntityType;

    @Column(name = "related_entity_id")
    private UUID relatedEntityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "confidentiality_level", nullable = false, length = 32)
    private ConfidentialityLevel confidentialityLevel = ConfidentialityLevel.STANDARD;

    // SLA Policy Snapshot (preserved even if SLA policies are later edited)
    @Column(name = "sla_policy_id")
    private UUID slaPolicyId;

    @Column(name = "sla_policy_name", length = 120)
    private String slaPolicyName;

    @Enumerated(EnumType.STRING)
    @Column(name = "sla_calendar_type", nullable = false, length = 32)
    private SlaCalendarType slaCalendarType = SlaCalendarType.ELAPSED_24X7;

    @Column(name = "sla_pause_on_waiting", nullable = false)
    private boolean slaPauseOnWaiting = true;

    @Column(name = "sla_escalation_enabled", nullable = false)
    private boolean slaEscalationEnabled = true;

    @Column(name = "first_response_minutes_target", nullable = false)
    private int firstResponseMinutesTarget;

    @Column(name = "resolution_minutes_target", nullable = false)
    private int resolutionMinutesTarget;

    @Column(name = "first_response_due_at", nullable = false)
    private OffsetDateTime firstResponseDueAt;

    @Column(name = "resolution_due_at", nullable = false)
    private OffsetDateTime resolutionDueAt;

    @Column(name = "first_responded_at")
    private OffsetDateTime firstRespondedAt;

    @Column(name = "first_response_breached", nullable = false)
    private boolean firstResponseBreached;

    @Column(name = "resolution_breached", nullable = false)
    private boolean resolutionBreached;

    @Column(name = "waiting_started_at")
    private OffsetDateTime waitingStartedAt;

    @Column(name = "total_paused_seconds", nullable = false)
    private long totalPausedSeconds;

    @Column(name = "resolved_at")
    private OffsetDateTime resolvedAt;

    @Column(name = "closed_at")
    private OffsetDateTime closedAt;

    @Column(name = "reopened_at")
    private OffsetDateTime reopenedAt;

    @Column(name = "reopen_count", nullable = false)
    private int reopenCount;

    @Column(name = "resolution_summary", length = 2000)
    private String resolutionSummary;

    @Column(name = "cancellation_reason", length = 600)
    private String cancellationReason;

    @Column(name = "escalation_level", nullable = false)
    private int escalationLevel;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Version
    private Long version;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        OffsetDateTime now = OffsetDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public void setTicketNumber(String ticketNumber) {
        this.ticketNumber = ticketNumber;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TicketCategory getCategory() {
        return category;
    }

    public void setCategory(TicketCategory category) {
        this.category = category;
    }

    public TicketPriority getPriority() {
        return priority;
    }

    public void setPriority(TicketPriority priority) {
        this.priority = priority;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
    }

    public Employee getRequester() {
        return requester;
    }

    public void setRequester(Employee requester) {
        this.requester = requester;
    }

    public User getCreatedByUser() {
        return createdByUser;
    }

    public void setCreatedByUser(User createdByUser) {
        this.createdByUser = createdByUser;
    }

    public Employee getAssignedTo() {
        return assignedTo;
    }

    public void setAssignedTo(Employee assignedTo) {
        this.assignedTo = assignedTo;
    }

    public SupportGroup getAssignedGroup() {
        return assignedGroup;
    }

    public void setAssignedGroup(SupportGroup assignedGroup) {
        this.assignedGroup = assignedGroup;
    }

    public RelatedEntityType getRelatedEntityType() {
        return relatedEntityType;
    }

    public void setRelatedEntityType(RelatedEntityType relatedEntityType) {
        this.relatedEntityType = relatedEntityType;
    }

    public UUID getRelatedEntityId() {
        return relatedEntityId;
    }

    public void setRelatedEntityId(UUID relatedEntityId) {
        this.relatedEntityId = relatedEntityId;
    }

    public ConfidentialityLevel getConfidentialityLevel() {
        return confidentialityLevel;
    }

    public void setConfidentialityLevel(ConfidentialityLevel confidentialityLevel) {
        this.confidentialityLevel = confidentialityLevel;
    }

    public UUID getSlaPolicyId() {
        return slaPolicyId;
    }

    public void setSlaPolicyId(UUID slaPolicyId) {
        this.slaPolicyId = slaPolicyId;
    }

    public String getSlaPolicyName() {
        return slaPolicyName;
    }

    public void setSlaPolicyName(String slaPolicyName) {
        this.slaPolicyName = slaPolicyName;
    }

    public SlaCalendarType getSlaCalendarType() {
        return slaCalendarType;
    }

    public void setSlaCalendarType(SlaCalendarType slaCalendarType) {
        this.slaCalendarType = slaCalendarType;
    }

    public boolean isSlaPauseOnWaiting() {
        return slaPauseOnWaiting;
    }

    public void setSlaPauseOnWaiting(boolean slaPauseOnWaiting) {
        this.slaPauseOnWaiting = slaPauseOnWaiting;
    }

    public boolean isSlaEscalationEnabled() {
        return slaEscalationEnabled;
    }

    public void setSlaEscalationEnabled(boolean slaEscalationEnabled) {
        this.slaEscalationEnabled = slaEscalationEnabled;
    }

    public int getFirstResponseMinutesTarget() {
        return firstResponseMinutesTarget;
    }

    public void setFirstResponseMinutesTarget(int firstResponseMinutesTarget) {
        this.firstResponseMinutesTarget = firstResponseMinutesTarget;
    }

    public int getResolutionMinutesTarget() {
        return resolutionMinutesTarget;
    }

    public void setResolutionMinutesTarget(int resolutionMinutesTarget) {
        this.resolutionMinutesTarget = resolutionMinutesTarget;
    }

    public OffsetDateTime getFirstResponseDueAt() {
        return firstResponseDueAt;
    }

    public void setFirstResponseDueAt(OffsetDateTime firstResponseDueAt) {
        this.firstResponseDueAt = firstResponseDueAt;
    }

    public OffsetDateTime getResolutionDueAt() {
        return resolutionDueAt;
    }

    public void setResolutionDueAt(OffsetDateTime resolutionDueAt) {
        this.resolutionDueAt = resolutionDueAt;
    }

    public OffsetDateTime getFirstRespondedAt() {
        return firstRespondedAt;
    }

    public void setFirstRespondedAt(OffsetDateTime firstRespondedAt) {
        this.firstRespondedAt = firstRespondedAt;
    }

    public boolean isFirstResponseBreached() {
        return firstResponseBreached;
    }

    public void setFirstResponseBreached(boolean firstResponseBreached) {
        this.firstResponseBreached = firstResponseBreached;
    }

    public boolean isResolutionBreached() {
        return resolutionBreached;
    }

    public void setResolutionBreached(boolean resolutionBreached) {
        this.resolutionBreached = resolutionBreached;
    }

    public OffsetDateTime getWaitingStartedAt() {
        return waitingStartedAt;
    }

    public void setWaitingStartedAt(OffsetDateTime waitingStartedAt) {
        this.waitingStartedAt = waitingStartedAt;
    }

    public long getTotalPausedSeconds() {
        return totalPausedSeconds;
    }

    public void setTotalPausedSeconds(long totalPausedSeconds) {
        this.totalPausedSeconds = totalPausedSeconds;
    }

    public OffsetDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(OffsetDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public OffsetDateTime getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(OffsetDateTime closedAt) {
        this.closedAt = closedAt;
    }

    public OffsetDateTime getReopenedAt() {
        return reopenedAt;
    }

    public void setReopenedAt(OffsetDateTime reopenedAt) {
        this.reopenedAt = reopenedAt;
    }

    public int getReopenCount() {
        return reopenCount;
    }

    public void setReopenCount(int reopenCount) {
        this.reopenCount = reopenCount;
    }

    public String getResolutionSummary() {
        return resolutionSummary;
    }

    public void setResolutionSummary(String resolutionSummary) {
        this.resolutionSummary = resolutionSummary;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public void setCancellationReason(String cancellationReason) {
        this.cancellationReason = cancellationReason;
    }

    public int getEscalationLevel() {
        return escalationLevel;
    }

    public void setEscalationLevel(int escalationLevel) {
        this.escalationLevel = escalationLevel;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
