package com.hrmspro.modules.attendance.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "attendance_policies")
public class AttendancePolicy {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 40)
    private String policyKey;

    @Column(nullable = false, length = 64)
    private String timezone;

    @Column(nullable = false)
    private LocalTime workStartTime;

    @Column(nullable = false)
    private LocalTime workEndTime;

    @Column(nullable = false)
    private Integer gracePeriodMinutes;

    @Column(nullable = false)
    private Integer minFullDayMinutes;

    @Column(nullable = false)
    private Integer minHalfDayMinutes;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "attendance_policy_weekly_offs", joinColumns = @JoinColumn(name = "policy_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 16)
    private Set<DayOfWeek> weeklyOffDays = new LinkedHashSet<>();

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    @Column(nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        if (id == null) {
            id = UUID.randomUUID();
        }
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

    public String getPolicyKey() {
        return policyKey;
    }

    public void setPolicyKey(String policyKey) {
        this.policyKey = policyKey;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public LocalTime getWorkStartTime() {
        return workStartTime;
    }

    public void setWorkStartTime(LocalTime workStartTime) {
        this.workStartTime = workStartTime;
    }

    public LocalTime getWorkEndTime() {
        return workEndTime;
    }

    public void setWorkEndTime(LocalTime workEndTime) {
        this.workEndTime = workEndTime;
    }

    public Integer getGracePeriodMinutes() {
        return gracePeriodMinutes;
    }

    public void setGracePeriodMinutes(Integer gracePeriodMinutes) {
        this.gracePeriodMinutes = gracePeriodMinutes;
    }

    public Integer getMinFullDayMinutes() {
        return minFullDayMinutes;
    }

    public void setMinFullDayMinutes(Integer minFullDayMinutes) {
        this.minFullDayMinutes = minFullDayMinutes;
    }

    public Integer getMinHalfDayMinutes() {
        return minHalfDayMinutes;
    }

    public void setMinHalfDayMinutes(Integer minHalfDayMinutes) {
        this.minHalfDayMinutes = minHalfDayMinutes;
    }

    public Set<DayOfWeek> getWeeklyOffDays() {
        return weeklyOffDays;
    }

    public void setWeeklyOffDays(Set<DayOfWeek> weeklyOffDays) {
        this.weeklyOffDays = weeklyOffDays != null ? new LinkedHashSet<>(weeklyOffDays) : new LinkedHashSet<>();
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
