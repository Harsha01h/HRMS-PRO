package com.hrmspro.modules.leave.domain;

import com.hrmspro.modules.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "leave_balance_adjustments")
public class LeaveBalanceAdjustment {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "leave_balance_id", nullable = false)
    private LeaveBalance leaveBalance;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal previousAllocatedDays;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal newAllocatedDays;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal previousUsedDays;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal newUsedDays;

    @Column(nullable = false, length = 500)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "adjusted_by_user_id", nullable = false)
    private User adjustedBy;

    @Column(nullable = false)
    private OffsetDateTime adjustedAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (adjustedAt == null) {
            adjustedAt = OffsetDateTime.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public LeaveBalance getLeaveBalance() {
        return leaveBalance;
    }

    public void setLeaveBalance(LeaveBalance leaveBalance) {
        this.leaveBalance = leaveBalance;
    }

    public BigDecimal getPreviousAllocatedDays() {
        return previousAllocatedDays;
    }

    public void setPreviousAllocatedDays(BigDecimal previousAllocatedDays) {
        this.previousAllocatedDays = previousAllocatedDays;
    }

    public BigDecimal getNewAllocatedDays() {
        return newAllocatedDays;
    }

    public void setNewAllocatedDays(BigDecimal newAllocatedDays) {
        this.newAllocatedDays = newAllocatedDays;
    }

    public BigDecimal getPreviousUsedDays() {
        return previousUsedDays;
    }

    public void setPreviousUsedDays(BigDecimal previousUsedDays) {
        this.previousUsedDays = previousUsedDays;
    }

    public BigDecimal getNewUsedDays() {
        return newUsedDays;
    }

    public void setNewUsedDays(BigDecimal newUsedDays) {
        this.newUsedDays = newUsedDays;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public User getAdjustedBy() {
        return adjustedBy;
    }

    public void setAdjustedBy(User adjustedBy) {
        this.adjustedBy = adjustedBy;
    }

    public OffsetDateTime getAdjustedAt() {
        return adjustedAt;
    }

    public void setAdjustedAt(OffsetDateTime adjustedAt) {
        this.adjustedAt = adjustedAt;
    }
}
