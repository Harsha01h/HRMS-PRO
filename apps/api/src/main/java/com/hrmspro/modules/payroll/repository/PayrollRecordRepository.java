package com.hrmspro.modules.payroll.repository;

import com.hrmspro.modules.payroll.domain.PayrollRecord;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.lang.Nullable;

public interface PayrollRecordRepository
    extends JpaRepository<PayrollRecord, UUID>, JpaSpecificationExecutor<PayrollRecord> {

    @Override
    @EntityGraph(attributePaths = {"payrollRun", "employee", "employee.department"})
    Page<PayrollRecord> findAll(@Nullable Specification<PayrollRecord> spec, Pageable pageable);

    @EntityGraph(attributePaths = {
        "payrollRun",
        "employee",
        "employee.department",
        "componentLines"
    })
    Optional<PayrollRecord> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"employee", "employee.department", "componentLines"})
    List<PayrollRecord> findByPayrollRun_IdOrderByEmployeeCodeSnapshotAsc(UUID payrollRunId);

    @EntityGraph(attributePaths = {"payrollRun", "employee", "employee.department"})
    List<PayrollRecord> findByPayrollRun_IdInOrderByEmployeeCodeSnapshotAsc(List<UUID> payrollRunIds);

    void deleteByPayrollRun_Id(UUID payrollRunId);
}
