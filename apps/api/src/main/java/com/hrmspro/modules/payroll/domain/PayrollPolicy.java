package com.hrmspro.modules.payroll.domain;

import com.hrmspro.modules.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "payroll_policies")
public class PayrollPolicy {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 8)
    private String currencyCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ProrationBasis prorationBasis;

    @Column(nullable = false)
    private boolean treatMissingAttendanceAsAbsent;

    @Column(nullable = false)
    private boolean autoPublishPayslipsOnFinalize;

    @Column(nullable = false)
    private boolean enableLateDeduction;

    @Column(nullable = false)
    private int lateThresholdDays;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal latePenaltyFractionPerUnit;

    @Column(nullable = false)
    private boolean enableOvertimePay;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal overtimeMultiplier;

    @Column(nullable = false, length = 160)
    private String companyDisplayName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by_user_id")
    private User updatedBy;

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

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public ProrationBasis getProrationBasis() {
        return prorationBasis;
    }

    public void setProrationBasis(ProrationBasis prorationBasis) {
        this.prorationBasis = prorationBasis;
    }

    public boolean isTreatMissingAttendanceAsAbsent() {
        return treatMissingAttendanceAsAbsent;
    }

    public void setTreatMissingAttendanceAsAbsent(boolean treatMissingAttendanceAsAbsent) {
        this.treatMissingAttendanceAsAbsent = treatMissingAttendanceAsAbsent;
    }

    public boolean isAutoPublishPayslipsOnFinalize() {
        return autoPublishPayslipsOnFinalize;
    }

    public void setAutoPublishPayslipsOnFinalize(boolean autoPublishPayslipsOnFinalize) {
        this.autoPublishPayslipsOnFinalize = autoPublishPayslipsOnFinalize;
    }

    public boolean isEnableLateDeduction() {
        return enableLateDeduction;
    }

    public void setEnableLateDeduction(boolean enableLateDeduction) {
        this.enableLateDeduction = enableLateDeduction;
    }

    public int getLateThresholdDays() {
        return lateThresholdDays;
    }

    public void setLateThresholdDays(int lateThresholdDays) {
        this.lateThresholdDays = lateThresholdDays;
    }

    public BigDecimal getLatePenaltyFractionPerUnit() {
        return latePenaltyFractionPerUnit;
    }

    public void setLatePenaltyFractionPerUnit(BigDecimal latePenaltyFractionPerUnit) {
        this.latePenaltyFractionPerUnit = latePenaltyFractionPerUnit;
    }

    public boolean isEnableOvertimePay() {
        return enableOvertimePay;
    }

    public void setEnableOvertimePay(boolean enableOvertimePay) {
        this.enableOvertimePay = enableOvertimePay;
    }

    public BigDecimal getOvertimeMultiplier() {
        return overtimeMultiplier;
    }

    public void setOvertimeMultiplier(BigDecimal overtimeMultiplier) {
        this.overtimeMultiplier = overtimeMultiplier;
    }

    public String getCompanyDisplayName() {
        return companyDisplayName;
    }

    public void setCompanyDisplayName(String companyDisplayName) {
        this.companyDisplayName = companyDisplayName;
    }

    public User getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(User updatedBy) {
        this.updatedBy = updatedBy;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
