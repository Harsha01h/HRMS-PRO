package com.hrmspro.modules.employee.repository;

import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;

public interface EmployeeRepository extends JpaRepository<Employee, UUID>, JpaSpecificationExecutor<Employee> {

    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    boolean existsByEmployeeCodeIgnoreCaseAndIdNot(String employeeCode, UUID id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    boolean existsByUser_Id(UUID userId);

    boolean existsByReportingManager_IdAndEmploymentStatus(UUID reportingManagerId, EmploymentStatus status);

    @EntityGraph(attributePaths = {"user", "department", "reportingManager"})
    Optional<Employee> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"user", "department", "reportingManager"})
    Optional<Employee> findWithDetailsByUser_Id(UUID userId);

    @EntityGraph(attributePaths = {"department", "reportingManager"})
    List<Employee> findByDepartment_Id(UUID departmentId);

    @Override
    @EntityGraph(attributePaths = {"user", "department", "reportingManager"})
    Page<Employee> findAll(@Nullable Specification<Employee> spec, Pageable pageable);

    long countByEmploymentStatus(EmploymentStatus status);

    long countByCreatedAtGreaterThanEqual(OffsetDateTime since);

    @Query("""
        select e.id from Employee e
        left join e.department d
        left join e.reportingManager rm
        left join rm.user rmu
        where (rmu.id = :managerUserId or d.departmentHead.id = :managerUserId)
          and e.user.id <> :managerUserId
        """)
    List<UUID> findTeamEmployeeIdsByManagerUserId(@Param("managerUserId") UUID managerUserId);

    @Query("""
        select count(e) from Employee e
        where e.id in :employeeIds and e.employmentStatus = :status
        """)
    long countByIdInAndEmploymentStatus(
        @Param("employeeIds") List<UUID> employeeIds,
        @Param("status") EmploymentStatus status
    );

    @Query("""
        select coalesce(d.departmentCode, 'UNASSIGNED'),
               coalesce(d.departmentName, 'Unassigned'),
               count(e),
               sum(case when e.employmentStatus = com.hrmspro.modules.employee.domain.EmploymentStatus.ACTIVE then 1L else 0L end)
        from Employee e
        left join e.department d
        group by d.departmentCode, d.departmentName
        order by count(e) desc
        """)
    List<Object[]> countDepartmentDistribution();

    @EntityGraph(attributePaths = {"user", "department", "reportingManager"})
    @Query("select e from Employee e")
    List<Employee> findAllWithDetails();

    @Query("select e.dateOfJoining from Employee e where e.dateOfJoining is not null order by e.dateOfJoining asc")
    List<LocalDate> findAllJoiningDatesOrdered();
}
