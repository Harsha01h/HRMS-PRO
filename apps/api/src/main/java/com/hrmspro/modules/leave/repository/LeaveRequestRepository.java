package com.hrmspro.modules.leave.repository;

import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;

public interface LeaveRequestRepository
    extends JpaRepository<LeaveRequest, UUID>, JpaSpecificationExecutor<LeaveRequest> {

    @EntityGraph(attributePaths = {
        "employee",
        "employee.department",
        "employee.reportingManager",
        "employee.user",
        "leaveType",
        "reviewedBy"
    })
    Optional<LeaveRequest> findWithDetailsById(UUID id);

    @Override
    @EntityGraph(attributePaths = {
        "employee",
        "employee.department",
        "employee.reportingManager",
        "employee.user",
        "leaveType",
        "reviewedBy"
    })
    Page<LeaveRequest> findAll(@Nullable Specification<LeaveRequest> spec, Pageable pageable);

    @EntityGraph(attributePaths = {
        "employee",
        "employee.department",
        "employee.reportingManager",
        "employee.user",
        "leaveType",
        "reviewedBy"
    })
    List<LeaveRequest> findAll(@Nullable Specification<LeaveRequest> spec, Sort sort);

    @Query("""
        select count(lr) > 0
        from LeaveRequest lr
        where lr.employee.id = :employeeId
          and lr.status in :statuses
          and lr.startDate <= :endDate
          and lr.endDate >= :startDate
        """)
    boolean existsOverlappingRequest(
        @Param("employeeId") UUID employeeId,
        @Param("statuses") Collection<LeaveStatus> statuses,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    long countByStatus(LeaveStatus status);

    long countByEmployee_IdAndStatus(UUID employeeId, LeaveStatus status);

    long countByEmployee_IdInAndStatus(Collection<UUID> employeeIds, LeaveStatus status);

    @Query("""
        select count(distinct lr.employee.id)
        from LeaveRequest lr
        where lr.status = com.hrmspro.modules.leave.domain.LeaveStatus.APPROVED
          and lr.startDate <= :targetDate
          and lr.endDate >= :targetDate
        """)
    long countDistinctEmployeesOnApprovedLeave(@Param("targetDate") LocalDate targetDate);

    @Query("""
        select count(distinct lr.employee.id)
        from LeaveRequest lr
        where lr.employee.id in :employeeIds
          and lr.status = com.hrmspro.modules.leave.domain.LeaveStatus.APPROVED
          and lr.startDate <= :targetDate
          and lr.endDate >= :targetDate
        """)
    long countDistinctEmployeesOnApprovedLeaveForEmployees(
        @Param("employeeIds") Collection<UUID> employeeIds,
        @Param("targetDate") LocalDate targetDate
    );

    @Query("""
        select lt.code, lt.name, count(lr), coalesce(sum(lr.totalDays), 0)
        from LeaveRequest lr
        join lr.leaveType lt
        where lr.startDate <= :endDate and lr.endDate >= :startDate
        group by lt.code, lt.name
        order by count(lr) desc
        """)
    List<Object[]> summarizeByLeaveType(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query("""
        select lt.code, lt.name, count(lr), coalesce(sum(lr.totalDays), 0)
        from LeaveRequest lr
        join lr.leaveType lt
        where lr.employee.id in :employeeIds
          and lr.startDate <= :endDate and lr.endDate >= :startDate
        group by lt.code, lt.name
        order by count(lr) desc
        """)
    List<Object[]> summarizeByLeaveTypeForEmployees(
        @Param("employeeIds") Collection<UUID> employeeIds,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @EntityGraph(attributePaths = {"employee", "leaveType"})
    @Query("""
        select lr from LeaveRequest lr
        where lr.employee.id in :employeeIds
          and lr.status = com.hrmspro.modules.leave.domain.LeaveStatus.APPROVED
          and lr.startDate <= :endDate
          and lr.endDate >= :startDate
        order by lr.startDate asc
        """)
    List<LeaveRequest> findApprovedLeavesOverlappingPeriod(
        @Param("employeeIds") Collection<UUID> employeeIds,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @EntityGraph(attributePaths = {"employee", "employee.department", "leaveType"})
    @Query("""
        select lr from LeaveRequest lr
        where lr.status = com.hrmspro.modules.leave.domain.LeaveStatus.APPROVED
          and lr.endDate >= :fromDate
          and lr.startDate <= :toDate
        order by lr.startDate asc
        """)
    List<LeaveRequest> findUpcomingApprovedLeaves(
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        Pageable pageable
    );

    @EntityGraph(attributePaths = {"employee", "employee.department", "leaveType"})
    @Query("""
        select lr from LeaveRequest lr
        where lr.employee.id in :employeeIds
          and lr.status = com.hrmspro.modules.leave.domain.LeaveStatus.APPROVED
          and lr.endDate >= :fromDate
          and lr.startDate <= :toDate
        order by lr.startDate asc
        """)
    List<LeaveRequest> findUpcomingApprovedLeavesForEmployees(
        @Param("employeeIds") Collection<UUID> employeeIds,
        @Param("fromDate") LocalDate fromDate,
        @Param("toDate") LocalDate toDate,
        Pageable pageable
    );
}
