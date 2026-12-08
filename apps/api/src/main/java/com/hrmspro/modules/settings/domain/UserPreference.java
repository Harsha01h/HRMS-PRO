package com.hrmspro.modules.settings.domain;

import com.hrmspro.modules.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "user_preferences")
public class UserPreference {

    @Id
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "theme_preference", nullable = false, length = 16)
    private ThemePreference themePreference = ThemePreference.SYSTEM;

    @Column(name = "email_notifications_enabled", nullable = false)
    private boolean emailNotificationsEnabled = true;

    @Column(name = "notify_leave_events", nullable = false)
    private boolean notifyLeaveEvents = true;

    @Column(name = "notify_attendance_events", nullable = false)
    private boolean notifyAttendanceEvents = true;

    @Column(name = "notify_payroll_events", nullable = false)
    private boolean notifyPayrollEvents = true;

    @Column(name = "notify_recruitment_events", nullable = false)
    private boolean notifyRecruitmentEvents = true;

    @Column(name = "notify_document_events", nullable = false)
    private boolean notifyDocumentEvents = true;

    @Column(name = "notify_helpdesk_events", nullable = false)
    private boolean notifyHelpdeskEvents = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        if (id == null) id = UUID.randomUUID();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public ThemePreference getThemePreference() { return themePreference; }
    public void setThemePreference(ThemePreference themePreference) { this.themePreference = themePreference; }
    public boolean isEmailNotificationsEnabled() { return emailNotificationsEnabled; }
    public void setEmailNotificationsEnabled(boolean emailNotificationsEnabled) { this.emailNotificationsEnabled = emailNotificationsEnabled; }
    public boolean isNotifyLeaveEvents() { return notifyLeaveEvents; }
    public void setNotifyLeaveEvents(boolean notifyLeaveEvents) { this.notifyLeaveEvents = notifyLeaveEvents; }
    public boolean isNotifyAttendanceEvents() { return notifyAttendanceEvents; }
    public void setNotifyAttendanceEvents(boolean notifyAttendanceEvents) { this.notifyAttendanceEvents = notifyAttendanceEvents; }
    public boolean isNotifyPayrollEvents() { return notifyPayrollEvents; }
    public void setNotifyPayrollEvents(boolean notifyPayrollEvents) { this.notifyPayrollEvents = notifyPayrollEvents; }
    public boolean isNotifyRecruitmentEvents() { return notifyRecruitmentEvents; }
    public void setNotifyRecruitmentEvents(boolean notifyRecruitmentEvents) { this.notifyRecruitmentEvents = notifyRecruitmentEvents; }
    public boolean isNotifyDocumentEvents() { return notifyDocumentEvents; }
    public void setNotifyDocumentEvents(boolean notifyDocumentEvents) { this.notifyDocumentEvents = notifyDocumentEvents; }
    public boolean isNotifyHelpdeskEvents() { return notifyHelpdeskEvents; }
    public void setNotifyHelpdeskEvents(boolean notifyHelpdeskEvents) { this.notifyHelpdeskEvents = notifyHelpdeskEvents; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
