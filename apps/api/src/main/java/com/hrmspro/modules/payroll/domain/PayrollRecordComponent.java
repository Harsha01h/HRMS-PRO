package com.hrmspro.modules.payroll.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "payroll_record_components")
public class PayrollRecordComponent {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payroll_record_id", nullable = false)
    private PayrollRecord payrollRecord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salary_component_id")
    private SalaryComponent salaryComponent;

    @Column(nullable = false, length = 40)
    private String componentCode;

    @Column(nullable = false, length = 120)
    private String componentName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ComponentType componentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private CalculationType calculationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private CalculationBase calculationBase;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal configuredValue;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal baseMonthlyAmount;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal calculatedAmount;

    @Column(nullable = false)
    private boolean prorated;

    @Column(nullable = false)
    private int displayOrder;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public PayrollRecord getPayrollRecord() {
        return payrollRecord;
    }

    public void setPayrollRecord(PayrollRecord payrollRecord) {
        this.payrollRecord = payrollRecord;
    }

    public SalaryComponent getSalaryComponent() {
        return salaryComponent;
    }

    public void setSalaryComponent(SalaryComponent salaryComponent) {
        this.salaryComponent = salaryComponent;
    }

    public String getComponentCode() {
        return componentCode;
    }

    public void setComponentCode(String componentCode) {
        this.componentCode = componentCode;
    }

    public String getComponentName() {
        return componentName;
    }

    public void setComponentName(String componentName) {
        this.componentName = componentName;
    }

    public ComponentType getComponentType() {
        return componentType;
    }

    public void setComponentType(ComponentType componentType) {
        this.componentType = componentType;
    }

    public CalculationType getCalculationType() {
        return calculationType;
    }

    public void setCalculationType(CalculationType calculationType) {
        this.calculationType = calculationType;
    }

    public CalculationBase getCalculationBase() {
        return calculationBase;
    }

    public void setCalculationBase(CalculationBase calculationBase) {
        this.calculationBase = calculationBase;
    }

    public BigDecimal getConfiguredValue() {
        return configuredValue;
    }

    public void setConfiguredValue(BigDecimal configuredValue) {
        this.configuredValue = configuredValue;
    }

    public BigDecimal getBaseMonthlyAmount() {
        return baseMonthlyAmount;
    }

    public void setBaseMonthlyAmount(BigDecimal baseMonthlyAmount) {
        this.baseMonthlyAmount = baseMonthlyAmount;
    }

    public BigDecimal getCalculatedAmount() {
        return calculatedAmount;
    }

    public void setCalculatedAmount(BigDecimal calculatedAmount) {
        this.calculatedAmount = calculatedAmount;
    }

    public boolean isProrated() {
        return prorated;
    }

    public void setProrated(boolean prorated) {
        this.prorated = prorated;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }
}
