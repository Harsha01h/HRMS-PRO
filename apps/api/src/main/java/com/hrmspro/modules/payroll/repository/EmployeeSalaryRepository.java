package com.hrmspro.modules.payroll.repository;

import com.hrmspro.modules.payroll.domain.EmployeeSalary;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeSalaryRepository extends JpaRepository<EmployeeSalary, UUID> {

    @EntityGraph(attributePaths = {
        "employee",
        "employee.department",
        "salaryStructure",
        "salaryStructure.components",
        "salaryStructure.components.salaryComponent",
        "createdBy"
    })
    List<EmployeeSalary> findByEmployee_IdOrderByEffectiveFromDesc(UUID employeeId);

    @EntityGraph(attributePaths = {
        "employee",
        "employee.department",
        "salaryStructure",
        "salaryStructure.components",
        "salaryStructure.components.salaryComponent",
        "createdBy"
    })
    Optional<EmployeeSalary> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {
        "employee",
        "employee.department",
        "salaryStructure"
    })
    @Query("""
        select es from EmployeeSalary es
        where es.employee.id in :employeeIds
          and es.effectiveFrom <= :periodEnd
          and (es.effectiveTo is null or es.effectiveTo >= :periodStart)
        order by es.employee.id asc, es.effectiveFrom asc
        """)
    List<EmployeeSalary> findEffectiveSalariesForPeriod(
        @Param("employeeIds") Collection<UUID> employeeIds,
        @Param("periodStart") LocalDate periodStart,
        @Param("periodEnd") LocalDate periodEnd
    );

    @EntityGraph(attributePaths = {"employee", "employee.department", "salaryStructure", "createdBy"})
    @Query("""
        select es from EmployeeSalary es
        where es.effectiveFrom <= :asOfDate
          and (es.effectiveTo is null or es.effectiveTo >= :asOfDate)
        order by es.employee.firstName asc, es.employee.lastName asc, es.effectiveFrom desc
        """)
    List<EmployeeSalary> findAllActiveAsOf(@Param("asOfDate") LocalDate asOfDate);

    @EntityGraph(attributePaths = {"employee", "employee.department", "salaryStructure", "createdBy"})
    List<EmployeeSalary> findAllByOrderByEmployee_FirstNameAscEmployee_LastNameAscEffectiveFromDesc();

    boolean existsBySalaryStructure_Id(UUID structureId);
}
