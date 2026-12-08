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
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(
    name = "salary_structure_components",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_structure_component",
            columnNames = {"salary_structure_id", "salary_component_id"}
        )
    }
)
public class SalaryStructureComponent {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "salary_structure_id", nullable = false)
    private SalaryStructure salaryStructure;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "salary_component_id", nullable = false)
    private SalaryComponent salaryComponent;

    @Enumerated(EnumType.STRING)
    @Column(length = 24)
    private CalculationType overrideCalculationType;

    @Enumerated(EnumType.STRING)
    @Column(length = 24)
    private CalculationBase overrideCalculationBase;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amountOrPercentage;

    @Column(nullable = false)
    private boolean proratable;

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

    public SalaryStructure getSalaryStructure() {
        return salaryStructure;
    }

    public void setSalaryStructure(SalaryStructure salaryStructure) {
        this.salaryStructure = salaryStructure;
    }

    public SalaryComponent getSalaryComponent() {
        return salaryComponent;
    }

    public void setSalaryComponent(SalaryComponent salaryComponent) {
        this.salaryComponent = salaryComponent;
    }

    public CalculationType getOverrideCalculationType() {
        return overrideCalculationType;
    }

    public void setOverrideCalculationType(CalculationType overrideCalculationType) {
        this.overrideCalculationType = overrideCalculationType;
    }

    public CalculationBase getOverrideCalculationBase() {
        return overrideCalculationBase;
    }

    public void setOverrideCalculationBase(CalculationBase overrideCalculationBase) {
        this.overrideCalculationBase = overrideCalculationBase;
    }

    public BigDecimal getAmountOrPercentage() {
        return amountOrPercentage;
    }

    public void setAmountOrPercentage(BigDecimal amountOrPercentage) {
        this.amountOrPercentage = amountOrPercentage;
    }

    public boolean isProratable() {
        return proratable;
    }

    public void setProratable(boolean proratable) {
        this.proratable = proratable;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }
}
