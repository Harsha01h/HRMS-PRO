package com.hrmspro.modules.payroll.domain;

import com.hrmspro.modules.employee.domain.Employee;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.BatchSize;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
    name = "payroll_records",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_payroll_record_run_emp", columnNames = {"payroll_run_id", "employee_id"})
    },
    indexes = {
        @Index(name = "idx_payroll_rec_run", columnList = "payroll_run_id"),
        @Index(name = "idx_payroll_rec_emp", columnList = "employee_id"),
        @Index(name = "idx_payroll_rec_status", columnList = "status")
    }
)
public class PayrollRecord {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payroll_run_id", nullable = false)
    private PayrollRun payrollRun;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false, length = 32)
    private String employeeCodeSnapshot;

    @Column(nullable = false, length = 180)
    private String employeeNameSnapshot;

    @Column(length = 120)
    private String departmentNameSnapshot;

    @Column(length = 120)
    private String designationSnapshot;

    @Column(length = 140)
    private String salaryStructureNameSnapshot;

    @Column(nullable = false, length = 8)
    private String currencyCode;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal monthlyGrossConfigured;

    @Column(nullable = false)
    private LocalDate periodStart;

    @Column(nullable = false)
    private LocalDate periodEnd;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal scheduledWorkingDays;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal attendedDays;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal paidLeaveDays;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal unpaidLeaveDays;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal absentDays;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal lopDays;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal payableDays;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal totalDaysInBasis;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal proratedGross;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalEarnings;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalDeductions;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal lopDeductionAmount;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal manualEarningsAdjustment;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal manualDeductionsAdjustment;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal employerContributions;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal netPay;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PayrollRecordStatus status;

    @Column(length = 1000)
    private String warningMessage;

    @Column(length = 1000)
    private String calculationNotes;

    @Column(nullable = false)
    private OffsetDateTime calculatedAt;

    @Column(nullable = false)
    private boolean locked;

    @OneToMany(mappedBy = "payrollRecord", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC, id ASC")
    private List<PayrollRecordComponent> componentLines = new ArrayList<>();

    @OneToMany(mappedBy = "payrollRecord", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC, id ASC")
    @BatchSize(size = 50)
    private List<PayrollAdjustment> adjustments = new ArrayList<>();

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

    public PayrollRun getPayrollRun() {
        return payrollRun;
    }

    public void setPayrollRun(PayrollRun payrollRun) {
        this.payrollRun = payrollRun;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public String getEmployeeCodeSnapshot() {
        return employeeCodeSnapshot;
    }

    public void setEmployeeCodeSnapshot(String employeeCodeSnapshot) {
        this.employeeCodeSnapshot = employeeCodeSnapshot;
    }

    public String getEmployeeNameSnapshot() {
        return employeeNameSnapshot;
    }

    public void setEmployeeNameSnapshot(String employeeNameSnapshot) {
        this.employeeNameSnapshot = employeeNameSnapshot;
    }

    public String getDepartmentNameSnapshot() {
        return departmentNameSnapshot;
    }

    public void setDepartmentNameSnapshot(String departmentNameSnapshot) {
        this.departmentNameSnapshot = departmentNameSnapshot;
    }

    public String getDesignationSnapshot() {
        return designationSnapshot;
    }

    public void setDesignationSnapshot(String designationSnapshot) {
        this.designationSnapshot = designationSnapshot;
    }

    public String getSalaryStructureNameSnapshot() {
        return salaryStructureNameSnapshot;
    }

    public void setSalaryStructureNameSnapshot(String salaryStructureNameSnapshot) {
        this.salaryStructureNameSnapshot = salaryStructureNameSnapshot;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public BigDecimal getMonthlyGrossConfigured() {
        return monthlyGrossConfigured;
    }

    public void setMonthlyGrossConfigured(BigDecimal monthlyGrossConfigured) {
        this.monthlyGrossConfigured = monthlyGrossConfigured;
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

    public BigDecimal getScheduledWorkingDays() {
        return scheduledWorkingDays;
    }

    public void setScheduledWorkingDays(BigDecimal scheduledWorkingDays) {
        this.scheduledWorkingDays = scheduledWorkingDays;
    }

    public BigDecimal getAttendedDays() {
        return attendedDays;
    }

    public void setAttendedDays(BigDecimal attendedDays) {
        this.attendedDays = attendedDays;
    }

    public BigDecimal getPaidLeaveDays() {
        return paidLeaveDays;
    }

    public void setPaidLeaveDays(BigDecimal paidLeaveDays) {
        this.paidLeaveDays = paidLeaveDays;
    }

    public BigDecimal getUnpaidLeaveDays() {
        return unpaidLeaveDays;
    }

    public void setUnpaidLeaveDays(BigDecimal unpaidLeaveDays) {
        this.unpaidLeaveDays = unpaidLeaveDays;
    }

    public BigDecimal getAbsentDays() {
        return absentDays;
    }

    public void setAbsentDays(BigDecimal absentDays) {
        this.absentDays = absentDays;
    }

    public BigDecimal getLopDays() {
        return lopDays;
    }

    public void setLopDays(BigDecimal lopDays) {
        this.lopDays = lopDays;
    }

    public BigDecimal getPayableDays() {
        return payableDays;
    }

    public void setPayableDays(BigDecimal payableDays) {
        this.payableDays = payableDays;
    }

    public BigDecimal getTotalDaysInBasis() {
        return totalDaysInBasis;
    }

    public void setTotalDaysInBasis(BigDecimal totalDaysInBasis) {
        this.totalDaysInBasis = totalDaysInBasis;
    }

    public BigDecimal getProratedGross() {
        return proratedGross;
    }

    public void setProratedGross(BigDecimal proratedGross) {
        this.proratedGross = proratedGross;
    }

    public BigDecimal getTotalEarnings() {
        return totalEarnings;
    }

    public void setTotalEarnings(BigDecimal totalEarnings) {
        this.totalEarnings = totalEarnings;
    }

    public BigDecimal getTotalDeductions() {
        return totalDeductions;
    }

    public void setTotalDeductions(BigDecimal totalDeductions) {
        this.totalDeductions = totalDeductions;
    }

    public BigDecimal getLopDeductionAmount() {
        return lopDeductionAmount;
    }

    public void setLopDeductionAmount(BigDecimal lopDeductionAmount) {
        this.lopDeductionAmount = lopDeductionAmount;
    }

    public BigDecimal getManualEarningsAdjustment() {
        return manualEarningsAdjustment;
    }

    public void setManualEarningsAdjustment(BigDecimal manualEarningsAdjustment) {
        this.manualEarningsAdjustment = manualEarningsAdjustment;
    }

    public BigDecimal getManualDeductionsAdjustment() {
        return manualDeductionsAdjustment;
    }

    public void setManualDeductionsAdjustment(BigDecimal manualDeductionsAdjustment) {
        this.manualDeductionsAdjustment = manualDeductionsAdjustment;
    }

    public BigDecimal getEmployerContributions() {
        return employerContributions;
    }

    public void setEmployerContributions(BigDecimal employerContributions) {
        this.employerContributions = employerContributions;
    }

    public BigDecimal getNetPay() {
        return netPay;
    }

    public void setNetPay(BigDecimal netPay) {
        this.netPay = netPay;
    }

    public PayrollRecordStatus getStatus() {
        return status;
    }

    public void setStatus(PayrollRecordStatus status) {
        this.status = status;
    }

    public String getWarningMessage() {
        return warningMessage;
    }

    public void setWarningMessage(String warningMessage) {
        this.warningMessage = warningMessage;
    }

    public String getCalculationNotes() {
        return calculationNotes;
    }

    public void setCalculationNotes(String calculationNotes) {
        this.calculationNotes = calculationNotes;
    }

    public OffsetDateTime getCalculatedAt() {
        return calculatedAt;
    }

    public void setCalculatedAt(OffsetDateTime calculatedAt) {
        this.calculatedAt = calculatedAt;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public List<PayrollRecordComponent> getComponentLines() {
        return componentLines;
    }

    public void setComponentLines(List<PayrollRecordComponent> componentLines) {
        this.componentLines = componentLines;
    }

    public List<PayrollAdjustment> getAdjustments() {
        return adjustments;
    }

    public void setAdjustments(List<PayrollAdjustment> adjustments) {
        this.adjustments = adjustments;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
