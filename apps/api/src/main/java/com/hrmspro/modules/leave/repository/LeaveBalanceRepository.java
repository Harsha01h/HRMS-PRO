package com.hrmspro.modules.leave.repository;

import com.hrmspro.modules.leave.domain.LeaveBalance;
import jakarta.persistence.LockModeType;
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
import org.springframework.data.jpa.repository.Lock;
import org.springframework.lang.Nullable;

public interface LeaveBalanceRepository
    extends JpaRepository<LeaveBalance, UUID>, JpaSpecificationExecutor<LeaveBalance> {

    @EntityGraph(attributePaths = {"employee", "employee.department", "leaveType", "lastAdjustedBy"})
    List<LeaveBalance> findByEmployee_IdAndYearOrderByLeaveType_NameAsc(UUID employeeId, Integer year);

    @EntityGraph(attributePaths = {"employee", "employee.department", "leaveType", "lastAdjustedBy"})
    Optional<LeaveBalance> findWithDetailsById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<LeaveBalance> findWithLockByEmployee_IdAndLeaveType_IdAndYear(
        UUID employeeId,
        UUID leaveTypeId,
        Integer year
    );

    Optional<LeaveBalance> findByEmployee_IdAndLeaveType_IdAndYear(
        UUID employeeId,
        UUID leaveTypeId,
        Integer year
    );

    @Override
    @EntityGraph(attributePaths = {"employee", "employee.department", "leaveType", "lastAdjustedBy"})
    Page<LeaveBalance> findAll(@Nullable Specification<LeaveBalance> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"employee", "employee.department", "leaveType"})
    List<LeaveBalance> findAll(@Nullable Specification<LeaveBalance> spec, Sort sort);
}
