package com.hrmspro.modules.payroll.service;

import com.hrmspro.modules.payroll.domain.EmployeeSalary;
import com.hrmspro.modules.payroll.domain.PayrollAdjustment;
import com.hrmspro.modules.payroll.domain.PayrollPolicy;
import com.hrmspro.modules.payroll.domain.PayrollRecord;
import com.hrmspro.modules.payroll.domain.PayrollRecordComponent;
import com.hrmspro.modules.payroll.domain.PayrollRun;
import com.hrmspro.modules.payroll.domain.Payslip;
import com.hrmspro.modules.payroll.domain.SalaryComponent;
import com.hrmspro.modules.payroll.domain.SalaryStructure;
import com.hrmspro.modules.payroll.domain.SalaryStructureComponent;
import com.hrmspro.modules.payroll.dto.EmployeeSalaryResponse;
import com.hrmspro.modules.payroll.dto.PayrollAdjustmentResponse;
import com.hrmspro.modules.payroll.dto.PayrollPolicyResponse;
import com.hrmspro.modules.payroll.dto.PayrollRecordComponentResponse;
import com.hrmspro.modules.payroll.dto.PayrollRecordDetailResponse;
import com.hrmspro.modules.payroll.dto.PayrollRecordResponse;
import com.hrmspro.modules.payroll.dto.PayrollRunResponse;
import com.hrmspro.modules.payroll.dto.PayslipResponse;
import com.hrmspro.modules.payroll.dto.SalaryComponentResponse;
import com.hrmspro.modules.payroll.dto.SalaryStructureComponentResponse;
import com.hrmspro.modules.payroll.dto.SalaryStructureResponse;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PayrollMapper {

    public PayrollPolicyResponse toPolicyResponse(PayrollPolicy p) {
        return new PayrollPolicyResponse(
            p.getId(),
            p.getCode(),
            p.getCurrencyCode(),
            p.getProrationBasis(),
            p.isTreatMissingAttendanceAsAbsent(),
            p.isAutoPublishPayslipsOnFinalize(),
            p.isEnableLateDeduction(),
            p.getLateThresholdDays(),
            p.getLatePenaltyFractionPerUnit(),
            p.isEnableOvertimePay(),
            p.getOvertimeMultiplier(),
            p.getCompanyDisplayName(),
            p.getUpdatedAt()
        );
    }

    public SalaryComponentResponse toComponentResponse(SalaryComponent c) {
        return new SalaryComponentResponse(
            c.getId(),
            c.getCode(),
            c.getName(),
            c.getComponentType(),
            c.getCalculationType(),
            c.getCalculationBase(),
            c.getDefaultValue(),
            c.isProratable(),
            c.isTaxable(),
            c.isStatutory(),
            c.isActive(),
            c.getDisplayOrder(),
            c.getDescription(),
            c.getCreatedAt(),
            c.getUpdatedAt()
        );
    }

    public SalaryStructureResponse toStructureResponse(SalaryStructure s) {
        List<SalaryStructureComponentResponse> comps = s.getComponents().stream()
            .sorted(Comparator.comparingInt(SalaryStructureComponent::getDisplayOrder))
            .map(sc -> new SalaryStructureComponentResponse(
                sc.getId(),
                sc.getSalaryComponent().getId(),
                sc.getSalaryComponent().getCode(),
                sc.getSalaryComponent().getName(),
                sc.getSalaryComponent().getComponentType(),
                sc.getOverrideCalculationType() != null ? sc.getOverrideCalculationType() : sc.getSalaryComponent().getCalculationType(),
                sc.getOverrideCalculationBase() != null ? sc.getOverrideCalculationBase() : sc.getSalaryComponent().getCalculationBase(),
                sc.getAmountOrPercentage(),
                sc.isProratable(),
                sc.getDisplayOrder()
            ))
            .toList();

        return new SalaryStructureResponse(
            s.getId(),
            s.getCode(),
            s.getName(),
            s.getDescription(),
            s.isActive(),
            s.getCreatedBy() != null ? s.getCreatedBy().getEmail() : null,
            comps,
            s.getCreatedAt(),
            s.getUpdatedAt()
        );
    }

    public EmployeeSalaryResponse toEmployeeSalaryResponse(EmployeeSalary es, LocalDate today) {
        boolean activeCurrently = !es.getEffectiveFrom().isAfter(today)
            && (es.getEffectiveTo() == null || !es.getEffectiveTo().isBefore(today));

        return new EmployeeSalaryResponse(
            es.getId(),
            es.getEmployee().getId(),
            es.getEmployee().getEmployeeCode(),
            es.getEmployee().getFirstName() + " " + es.getEmployee().getLastName(),
            es.getEmployee().getDepartment() != null ? es.getEmployee().getDepartment().getDepartmentName() : "Unassigned",
            es.getEmployee().getDesignation(),
            es.getSalaryStructure().getId(),
            es.getSalaryStructure().getCode(),
            es.getSalaryStructure().getName(),
            es.getMonthlyGross(),
            es.getEffectiveFrom(),
            es.getEffectiveTo(),
            es.getCurrencyCode(),
            es.getRevisionReason(),
            es.getCreatedBy() != null ? es.getCreatedBy().getEmail() : null,
            activeCurrently,
            es.getCreatedAt(),
            es.getUpdatedAt()
        );
    }

    public PayrollRunResponse toRunResponse(PayrollRun r, long publishedPayslipsCount) {
        return new PayrollRunResponse(
            r.getId(),
            r.getPayrollMonth(),
            r.getPayrollYear(),
            r.getPeriodStart(),
            r.getPeriodEnd(),
            r.getTotalCalendarDays(),
            r.getTotalWorkingDays(),
            r.getProrationBasis(),
            r.getCurrencyCode(),
            r.getStatus(),
            r.getTotalEmployees(),
            r.getFlaggedEmployees(),
            r.getTotalGrossEarnings(),
            r.getTotalDeductions(),
            r.getTotalEmployerContributions(),
            r.getTotalNetPay(),
            r.getNotes(),
            r.getFailureReason(),
            r.getInitiatedBy() != null ? r.getInitiatedBy().getEmail() : null,
            r.getApprovedBy() != null ? r.getApprovedBy().getEmail() : null,
            r.getApprovedAt(),
            r.getFinalizedBy() != null ? r.getFinalizedBy().getEmail() : null,
            r.getFinalizedAt(),
            publishedPayslipsCount,
            r.getCreatedAt(),
            r.getUpdatedAt()
        );
    }

    public PayrollRecordResponse toRecordResponse(PayrollRecord r) {
        return new PayrollRecordResponse(
            r.getId(),
            r.getPayrollRun().getId(),
            r.getEmployee().getId(),
            r.getEmployeeCodeSnapshot(),
            r.getEmployeeNameSnapshot(),
            r.getDepartmentNameSnapshot(),
            r.getDesignationSnapshot(),
            r.getSalaryStructureNameSnapshot(),
            r.getCurrencyCode(),
            r.getMonthlyGrossConfigured(),
            r.getPeriodStart(),
            r.getPeriodEnd(),
            r.getScheduledWorkingDays(),
            r.getAttendedDays(),
            r.getPaidLeaveDays(),
            r.getUnpaidLeaveDays(),
            r.getAbsentDays(),
            r.getLopDays(),
            r.getPayableDays(),
            r.getTotalDaysInBasis(),
            r.getProratedGross(),
            r.getTotalEarnings(),
            r.getTotalDeductions(),
            r.getLopDeductionAmount(),
            r.getManualEarningsAdjustment(),
            r.getManualDeductionsAdjustment(),
            r.getEmployerContributions(),
            r.getNetPay(),
            r.getStatus(),
            r.getWarningMessage(),
            r.isLocked(),
            r.getCalculatedAt()
        );
    }

    public PayrollRecordDetailResponse toRecordDetailResponse(PayrollRecord r) {
        List<PayrollRecordComponentResponse> lines = r.getComponentLines().stream()
            .map(this::toComponentLineResponse)
            .toList();
        List<PayrollAdjustmentResponse> adjustments = r.getAdjustments().stream()
            .map(this::toAdjustmentResponse)
            .toList();

        return new PayrollRecordDetailResponse(
            r.getId(),
            r.getPayrollRun().getId(),
            r.getPayrollRun().getPayrollMonth(),
            r.getPayrollRun().getPayrollYear(),
            r.getEmployee().getId(),
            r.getEmployeeCodeSnapshot(),
            r.getEmployeeNameSnapshot(),
            r.getDepartmentNameSnapshot(),
            r.getDesignationSnapshot(),
            r.getSalaryStructureNameSnapshot(),
            r.getCurrencyCode(),
            r.getMonthlyGrossConfigured(),
            r.getPeriodStart(),
            r.getPeriodEnd(),
            r.getScheduledWorkingDays(),
            r.getAttendedDays(),
            r.getPaidLeaveDays(),
            r.getUnpaidLeaveDays(),
            r.getAbsentDays(),
            r.getLopDays(),
            r.getPayableDays(),
            r.getTotalDaysInBasis(),
            r.getProratedGross(),
            r.getTotalEarnings(),
            r.getTotalDeductions(),
            r.getLopDeductionAmount(),
            r.getManualEarningsAdjustment(),
            r.getManualDeductionsAdjustment(),
            r.getEmployerContributions(),
            r.getNetPay(),
            r.getStatus(),
            r.getWarningMessage(),
            r.getCalculationNotes(),
            r.isLocked(),
            r.getCalculatedAt(),
            lines,
            adjustments
        );
    }

    public PayrollRecordComponentResponse toComponentLineResponse(PayrollRecordComponent c) {
        return new PayrollRecordComponentResponse(
            c.getId(),
            c.getSalaryComponent() != null ? c.getSalaryComponent().getId() : null,
            c.getComponentCode(),
            c.getComponentName(),
            c.getComponentType(),
            c.getCalculationType(),
            c.getCalculationBase(),
            c.getConfiguredValue(),
            c.getBaseMonthlyAmount(),
            c.getCalculatedAmount(),
            c.isProrated(),
            c.getDisplayOrder()
        );
    }

    public PayrollAdjustmentResponse toAdjustmentResponse(PayrollAdjustment a) {
        return new PayrollAdjustmentResponse(
            a.getId(),
            a.getAdjustmentType(),
            a.getLabel(),
            a.getAmount(),
            a.getReason(),
            a.getCreatedBy() != null ? a.getCreatedBy().getEmail() : null,
            a.getCreatedAt()
        );
    }

    public PayslipResponse toPayslipResponse(Payslip p) {
        return new PayslipResponse(
            p.getId(),
            p.getPayrollRecord().getId(),
            p.getPayrollRun().getId(),
            p.getEmployee().getId(),
            p.getEmployee().getEmployeeCode(),
            p.getEmployee().getFirstName() + " " + p.getEmployee().getLastName(),
            p.getEmployee().getDepartment() != null ? p.getEmployee().getDepartment().getDepartmentName() : "Unassigned",
            p.getEmployee().getDesignation(),
            p.getPayslipNumber(),
            p.getPayrollMonth(),
            p.getPayrollYear(),
            p.getCurrencyCode(),
            p.getStatus(),
            p.getGrossEarnings(),
            p.getTotalDeductions(),
            p.getEmployerContributions(),
            p.getNetPay(),
            p.getGeneratedAt(),
            p.getPublishedAt()
        );
    }
}
