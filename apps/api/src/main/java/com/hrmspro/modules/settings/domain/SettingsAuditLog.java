package com.hrmspro.modules.settings.domain;

import com.hrmspro.modules.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "settings_audit_logs",
    indexes = {
        @Index(name = "idx_settings_audit_section", columnList = "section, performed_at"),
        @Index(name = "idx_settings_audit_performed_at", columnList = "performed_at")
    }
)
public class SettingsAuditLog {

    @Id
    private UUID id;

    @Column(nullable = false, length = 48)
    private String section;

    @Column(nullable = false, length = 64)
    private String action;

    @Column(name = "target_entity", nullable = false, length = 80)
    private String targetEntity;

    @Column(name = "target_identifier", length = 160)
    private String targetIdentifier;

    @Column(name = "previous_summary", length = 600)
    private String previousSummary;

    @Column(name = "new_summary", length = 600)
    private String newSummary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performed_by_user_id")
    private User performedBy;

    @Column(name = "performed_by_name", length = 160)
    private String performedByName;

    @Column(name = "performed_at", nullable = false)
    private OffsetDateTime performedAt;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID();
        if (performedAt == null) performedAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getTargetEntity() { return targetEntity; }
    public void setTargetEntity(String targetEntity) { this.targetEntity = targetEntity; }
    public String getTargetIdentifier() { return targetIdentifier; }
    public void setTargetIdentifier(String targetIdentifier) { this.targetIdentifier = targetIdentifier; }
    public String getPreviousSummary() { return previousSummary; }
    public void setPreviousSummary(String previousSummary) { this.previousSummary = previousSummary; }
    public String getNewSummary() { return newSummary; }
    public void setNewSummary(String newSummary) { this.newSummary = newSummary; }
    public User getPerformedBy() { return performedBy; }
    public void setPerformedBy(User performedBy) { this.performedBy = performedBy; }
    public String getPerformedByName() { return performedByName; }
    public void setPerformedByName(String performedByName) { this.performedByName = performedByName; }
    public OffsetDateTime getPerformedAt() { return performedAt; }
    public void setPerformedAt(OffsetDateTime performedAt) { this.performedAt = performedAt; }
}
