package com.hrmspro.modules.leave.domain;

import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "leave_balances",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_leave_balance_emp_type_year",
            columnNames = {"employee_id", "leave_type_id", "balance_year"}
        )
    },
    indexes = {
        @Index(name = "idx_leave_bal_emp_year", columnList = "employee_id,balance_year")
    }
)
public class LeaveBalance {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "leave_type_id", nullable = false)
    private LeaveType leaveType;

    @Column(name = "balance_year", nullable = false)
    private Integer year;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal allocatedDays = BigDecimal.ZERO;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal usedDays = BigDecimal.ZERO;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal pendingDays = BigDecimal.ZERO;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal remainingDays = BigDecimal.ZERO;

    @Column(length = 500)
    private String lastAdjustmentReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "last_adjusted_by_user_id")
    private User lastAdjustedBy;

    private OffsetDateTime lastAdjustedAt;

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
        recalculateRemaining();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        recalculateRemaining();
        updatedAt = OffsetDateTime.now();
    }

    public void recalculateRemaining() {
        BigDecimal allocated = allocatedDays != null ? allocatedDays : BigDecimal.ZERO;
        BigDecimal used = usedDays != null ? usedDays : BigDecimal.ZERO;
        this.remainingDays = allocated.subtract(used).max(BigDecimal.ZERO);
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public LeaveType getLeaveType() {
        return leaveType;
    }

    public void setLeaveType(LeaveType leaveType) {
        this.leaveType = leaveType;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public BigDecimal getAllocatedDays() {
        return allocatedDays;
    }

    public void setAllocatedDays(BigDecimal allocatedDays) {
        this.allocatedDays = allocatedDays;
        recalculateRemaining();
    }

    public BigDecimal getUsedDays() {
        return usedDays;
    }

    public void setUsedDays(BigDecimal usedDays) {
        this.usedDays = usedDays;
        recalculateRemaining();
    }

    public BigDecimal getPendingDays() {
        return pendingDays;
    }

    public void setPendingDays(BigDecimal pendingDays) {
        this.pendingDays = pendingDays;
    }

    public BigDecimal getRemainingDays() {
        return remainingDays;
    }

    public void setRemainingDays(BigDecimal remainingDays) {
        this.remainingDays = remainingDays;
    }

    public String getLastAdjustmentReason() {
        return lastAdjustmentReason;
    }

    public void setLastAdjustmentReason(String lastAdjustmentReason) {
        this.lastAdjustmentReason = lastAdjustmentReason;
    }

    public User getLastAdjustedBy() {
        return lastAdjustedBy;
    }

    public void setLastAdjustedBy(User lastAdjustedBy) {
        this.lastAdjustedBy = lastAdjustedBy;
    }

    public OffsetDateTime getLastAdjustedAt() {
        return lastAdjustedAt;
    }

    public void setLastAdjustedAt(OffsetDateTime lastAdjustedAt) {
        this.lastAdjustedAt = lastAdjustedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
