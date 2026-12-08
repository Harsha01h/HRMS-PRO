package com.hrmspro.modules.payroll.domain;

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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "payroll_runs",
    indexes = {
        @Index(name = "idx_payroll_run_period", columnList = "payroll_year,payroll_month"),
        @Index(name = "idx_payroll_run_status", columnList = "status")
    }
)
public class PayrollRun {

    @Id
    private UUID id;

    @Column(name = "payroll_month", nullable = false)
    private int payrollMonth;

    @Column(name = "payroll_year", nullable = false)
    private int payrollYear;

    @Column(nullable = false)
    private LocalDate periodStart;

    @Column(nullable = false)
    private LocalDate periodEnd;

    @Column(nullable = false)
    private int totalCalendarDays;

    @Column(nullable = false)
    private int totalWorkingDays;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ProrationBasis prorationBasis;

    @Column(nullable = false, length = 8)
    private String currencyCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PayrollRunStatus status;

    @Column(nullable = false)
    private int totalEmployees;

    @Column(nullable = false)
    private int flaggedEmployees;

    @Column(nullable = false, precision = 16, scale = 2)
    private BigDecimal totalGrossEarnings;

    @Column(nullable = false, precision = 16, scale = 2)
    private BigDecimal totalDeductions;

    @Column(nullable = false, precision = 16, scale = 2)
    private BigDecimal totalEmployerContributions;

    @Column(nullable = false, precision = 16, scale = 2)
    private BigDecimal totalNetPay;

    @Column(length = 1000)
    private String notes;

    @Column(length = 1000)
    private String failureReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "initiated_by_user_id")
    private User initiatedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by_user_id")
    private User approvedBy;

    private OffsetDateTime approvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "finalized_by_user_id")
    private User finalizedBy;

    private OffsetDateTime finalizedAt;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    @Column(nullable = false)
    private OffsetDateTime updatedAt;

    @Version
    private long version;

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

    public int getPayrollMonth() {
        return payrollMonth;
    }

    public void setPayrollMonth(int payrollMonth) {
        this.payrollMonth = payrollMonth;
    }

    public int getPayrollYear() {
        return payrollYear;
    }

    public void setPayrollYear(int payrollYear) {
        this.payrollYear = payrollYear;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(LocalDate periodEnd) {
        this.periodEnd = periodEnd;
    }

    public int getTotalCalendarDays() {
        return totalCalendarDays;
    }

    public void setTotalCalendarDays(int totalCalendarDays) {
        this.totalCalendarDays = totalCalendarDays;
    }

    public int getTotalWorkingDays() {
        return totalWorkingDays;
    }

    public void setTotalWorkingDays(int totalWorkingDays) {
        this.totalWorkingDays = totalWorkingDays;
    }

    public ProrationBasis getProrationBasis() {
        return prorationBasis;
    }

    public void setProrationBasis(ProrationBasis prorationBasis) {
        this.prorationBasis = prorationBasis;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public PayrollRunStatus getStatus() {
        return status;
    }

    public void setStatus(PayrollRunStatus status) {
        this.status = status;
    }

    public int getTotalEmployees() {
        return totalEmployees;
    }

    public void setTotalEmployees(int totalEmployees) {
        this.totalEmployees = totalEmployees;
    }

    public int getFlaggedEmployees() {
        return flaggedEmployees;
    }

    public void setFlaggedEmployees(int flaggedEmployees) {
        this.flaggedEmployees = flaggedEmployees;
    }

    public BigDecimal getTotalGrossEarnings() {
        return totalGrossEarnings;
    }

    public void setTotalGrossEarnings(BigDecimal totalGrossEarnings) {
        this.totalGrossEarnings = totalGrossEarnings;
    }

    public BigDecimal getTotalDeductions() {
        return totalDeductions;
    }

    public void setTotalDeductions(BigDecimal totalDeductions) {
        this.totalDeductions = totalDeductions;
    }

    public BigDecimal getTotalEmployerContributions() {
        return totalEmployerContributions;
    }

    public void setTotalEmployerContributions(BigDecimal totalEmployerContributions) {
        this.totalEmployerContributions = totalEmployerContributions;
    }

    public BigDecimal getTotalNetPay() {
        return totalNetPay;
    }

    public void setTotalNetPay(BigDecimal totalNetPay) {
        this.totalNetPay = totalNetPay;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public User getInitiatedBy() {
        return initiatedBy;
    }

    public void setInitiatedBy(User initiatedBy) {
        this.initiatedBy = initiatedBy;
    }

    public User getApprovedBy() {
        return approvedBy;
    }

    public void setApprovedBy(User approvedBy) {
        this.approvedBy = approvedBy;
    }

    public OffsetDateTime getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(OffsetDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public User getFinalizedBy() {
        return finalizedBy;
    }

    public void setFinalizedBy(User finalizedBy) {
        this.finalizedBy = finalizedBy;
    }

    public OffsetDateTime getFinalizedAt() {
        return finalizedAt;
    }

    public void setFinalizedAt(OffsetDateTime finalizedAt) {
        this.finalizedAt = finalizedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }
}
