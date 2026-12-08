package com.hrmspro.modules.payroll.repository;

import com.hrmspro.modules.payroll.domain.PayrollRun;
import com.hrmspro.modules.payroll.domain.PayrollRunStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PayrollRunRepository extends JpaRepository<PayrollRun, UUID>, JpaSpecificationExecutor<PayrollRun> {

    @EntityGraph(attributePaths = {"initiatedBy", "approvedBy", "finalizedBy"})
    Optional<PayrollRun> findWithUsersById(UUID id);

    @EntityGraph(attributePaths = {"initiatedBy", "approvedBy", "finalizedBy"})
    List<PayrollRun> findAllByOrderByPayrollYearDescPayrollMonthDescCreatedAtDesc();

    boolean existsByPayrollMonthAndPayrollYearAndStatusNotIn(
        int payrollMonth,
        int payrollYear,
        Collection<PayrollRunStatus> excludedStatuses
    );

    Optional<PayrollRun> findTopByStatusOrderByPayrollYearDescPayrollMonthDescFinalizedAtDesc(PayrollRunStatus status);

    Optional<PayrollRun> findTopByOrderByPayrollYearDescPayrollMonthDescCreatedAtDesc();
}
