package com.hrmspro.modules.leave.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "leave_types")
public class LeaveType {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal defaultAnnualAllowance;

    private Integer maximumConsecutiveDays;

    @Column(nullable = false)
    private boolean paid = true;

    @Column(nullable = false)
    private boolean halfDayAllowed = true;

    @Column(nullable = false)
    private boolean active = true;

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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getDefaultAnnualAllowance() {
        return defaultAnnualAllowance;
    }

    public void setDefaultAnnualAllowance(BigDecimal defaultAnnualAllowance) {
        this.defaultAnnualAllowance = defaultAnnualAllowance;
    }

    public Integer getMaximumConsecutiveDays() {
        return maximumConsecutiveDays;
    }

    public void setMaximumConsecutiveDays(Integer maximumConsecutiveDays) {
        this.maximumConsecutiveDays = maximumConsecutiveDays;
    }

    public boolean isPaid() {
        return paid;
    }

    public void setPaid(boolean paid) {
        this.paid = paid;
    }

    public boolean isHalfDayAllowed() {
        return halfDayAllowed;
    }

    public void setHalfDayAllowed(boolean halfDayAllowed) {
        this.halfDayAllowed = halfDayAllowed;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
