package com.hrmspro.modules.payroll.repository;

import com.hrmspro.modules.payroll.domain.Payslip;
import com.hrmspro.modules.payroll.domain.PayslipStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayslipRepository extends JpaRepository<Payslip, UUID> {

    @EntityGraph(attributePaths = {"payrollRun", "payrollRecord", "employee", "employee.department", "publishedBy"})
    Page<Payslip> findByEmployee_IdAndStatusOrderByPayrollYearDescPayrollMonthDesc(
        UUID employeeId,
        PayslipStatus status,
        Pageable pageable
    );

    @EntityGraph(attributePaths = {"payrollRun", "payrollRecord", "employee", "employee.department", "publishedBy"})
    Optional<Payslip> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"payrollRun", "payrollRecord", "employee", "employee.department"})
    Optional<Payslip> findByPayrollRecord_Id(UUID payrollRecordId);

    @EntityGraph(attributePaths = {"payrollRun", "payrollRecord", "employee", "employee.department", "publishedBy"})
    List<Payslip> findByPayrollRun_IdOrderByPayslipNumberAsc(UUID payrollRunId);

    Optional<Payslip> findTopByEmployee_IdAndStatusOrderByPayrollYearDescPayrollMonthDesc(
        UUID employeeId,
        PayslipStatus status
    );

    @EntityGraph(attributePaths = {"payrollRun", "payrollRecord", "employee", "employee.department", "publishedBy"})
    List<Payslip> findByEmployee_IdAndStatusOrderByPayrollYearDescPayrollMonthDesc(
        UUID employeeId,
        PayslipStatus status
    );

    long countByPayrollRun_IdAndStatus(UUID payrollRunId, PayslipStatus status);
}
