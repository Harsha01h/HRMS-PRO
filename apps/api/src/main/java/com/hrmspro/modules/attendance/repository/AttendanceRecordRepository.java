package com.hrmspro.modules.attendance.repository;

import com.hrmspro.modules.attendance.domain.AttendanceRecord;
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

public interface AttendanceRecordRepository
    extends JpaRepository<AttendanceRecord, UUID>, JpaSpecificationExecutor<AttendanceRecord> {

    @EntityGraph(attributePaths = {"employee", "employee.department", "employee.user", "correctedBy"})
    Optional<AttendanceRecord> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"employee", "employee.department", "employee.user", "correctedBy"})
    Optional<AttendanceRecord> findByEmployee_IdAndAttendanceDate(UUID employeeId, LocalDate attendanceDate);

    @EntityGraph(attributePaths = {"employee"})
    List<AttendanceRecord> findByEmployee_IdInAndAttendanceDateBetween(
        Collection<UUID> employeeIds,
        LocalDate startDate,
        LocalDate endDate
    );

    @Override
    @EntityGraph(attributePaths = {"employee", "employee.department", "employee.user", "correctedBy"})
    Page<AttendanceRecord> findAll(@Nullable Specification<AttendanceRecord> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"employee", "employee.department", "employee.user", "correctedBy"})
    List<AttendanceRecord> findAll(@Nullable Specification<AttendanceRecord> spec, Sort sort);

    @Query("""
        select a.status as status, count(a) as count, coalesce(sum(a.totalWorkingMinutes), 0) as totalMinutes
        from AttendanceRecord a
        where a.attendanceDate between :startDate and :endDate
        group by a.status
        """)
    List<StatusAggregateProjection> aggregateStatusSummary(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query("""
        select a.status as status, count(a) as count, coalesce(sum(a.totalWorkingMinutes), 0) as totalMinutes
        from AttendanceRecord a
        where a.employee.id = :employeeId
          and a.attendanceDate between :startDate and :endDate
        group by a.status
        """)
    List<StatusAggregateProjection> aggregateStatusSummaryByEmployee(
        @Param("employeeId") UUID employeeId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query("""
        select a.status as status, count(a) as count, coalesce(sum(a.totalWorkingMinutes), 0) as totalMinutes
        from AttendanceRecord a
        where a.employee.department.id = :departmentId
          and a.attendanceDate between :startDate and :endDate
        group by a.status
        """)
    List<StatusAggregateProjection> aggregateStatusSummaryByDepartment(
        @Param("departmentId") UUID departmentId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query("""
        select
            e.id as employeeId,
            e.employeeCode as employeeCode,
            e.firstName as firstName,
            e.lastName as lastName,
            d.id as departmentId,
            d.departmentName as departmentName,
            count(a) as totalRecords,
            sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.PRESENT then 1L else 0L end) as presentCount,
            sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.LATE then 1L else 0L end) as lateCount,
            sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.HALF_DAY then 1L else 0L end) as halfDayCount,
            sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.ABSENT then 1L else 0L end) as absentCount,
            sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.ON_LEAVE then 1L else 0L end) as onLeaveCount,
            sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.HOLIDAY then 1L else 0L end) as holidayCount,
            sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.WEEKLY_OFF then 1L else 0L end) as weeklyOffCount,
            coalesce(sum(a.totalWorkingMinutes), 0L) as totalWorkingMinutes
        from AttendanceRecord a
        join a.employee e
        left join e.department d
        where a.attendanceDate between :startDate and :endDate
        group by e.id, e.employeeCode, e.firstName, e.lastName, d.id, d.departmentName
        order by e.firstName asc, e.lastName asc
        """)
    List<EmployeeReportProjection> aggregateEmployeeReport(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query("""
        select a.status as status, count(a) as count, coalesce(sum(a.totalWorkingMinutes), 0) as totalMinutes
        from AttendanceRecord a
        where a.employee.id in :employeeIds
          and a.attendanceDate between :startDate and :endDate
        group by a.status
        """)
    List<StatusAggregateProjection> aggregateStatusSummaryForEmployees(
        @Param("employeeIds") Collection<UUID> employeeIds,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query("""
        select a.attendanceDate as attendanceDate,
               sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.PRESENT then 1L else 0L end) as presentCount,
               sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.LATE then 1L else 0L end) as lateCount,
               sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.HALF_DAY then 1L else 0L end) as halfDayCount,
               sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.ABSENT then 1L else 0L end) as absentCount,
               sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.ON_LEAVE then 1L else 0L end) as onLeaveCount,
               coalesce(sum(a.totalWorkingMinutes), 0L) as totalWorkingMinutes
        from AttendanceRecord a
        where a.attendanceDate between :startDate and :endDate
        group by a.attendanceDate
        order by a.attendanceDate asc
        """)
    List<DailyAttendanceTrendProjection> aggregateDailyTrends(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    @Query("""
        select a.attendanceDate as attendanceDate,
               sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.PRESENT then 1L else 0L end) as presentCount,
               sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.LATE then 1L else 0L end) as lateCount,
               sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.HALF_DAY then 1L else 0L end) as halfDayCount,
               sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.ABSENT then 1L else 0L end) as absentCount,
               sum(case when a.status = com.hrmspro.modules.attendance.domain.AttendanceStatus.ON_LEAVE then 1L else 0L end) as onLeaveCount,
               coalesce(sum(a.totalWorkingMinutes), 0L) as totalWorkingMinutes
        from AttendanceRecord a
        where a.employee.id in :employeeIds
          and a.attendanceDate between :startDate and :endDate
        group by a.attendanceDate
        order by a.attendanceDate asc
        """)
    List<DailyAttendanceTrendProjection> aggregateDailyTrendsForEmployees(
        @Param("employeeIds") Collection<UUID> employeeIds,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );
}
