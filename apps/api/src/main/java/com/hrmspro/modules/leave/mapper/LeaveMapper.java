package com.hrmspro.modules.leave.mapper;

import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.leave.domain.LeaveBalance;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveType;
import com.hrmspro.modules.leave.dto.LeaveBalanceResponse;
import com.hrmspro.modules.leave.dto.LeaveRequestResponse;
import com.hrmspro.modules.leave.dto.LeaveTypeResponse;
import com.hrmspro.modules.user.domain.User;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class LeaveMapper {

    public LeaveTypeResponse toLeaveTypeResponse(LeaveType type) {
        return new LeaveTypeResponse(
            type.getId(),
            type.getName(),
            type.getCode(),
            type.getDescription(),
            type.getDefaultAnnualAllowance(),
            type.getMaximumConsecutiveDays(),
            type.isPaid(),
            type.isHalfDayAllowed(),
            type.isActive(),
            type.getCreatedAt(),
            type.getUpdatedAt()
        );
    }

    public LeaveRequestResponse toLeaveRequestResponse(LeaveRequest request) {
        Employee employee = request.getEmployee();
        Department department = employee.getDepartment();
        LeaveType leaveType = request.getLeaveType();
        User reviewer = request.getReviewedBy();

        String employeeName = (employee.getFirstName() + " " + employee.getLastName()).trim();
        String reviewerName = reviewer != null
            ? (reviewer.getFirstName() + " " + reviewer.getLastName()).trim()
            : null;

        return new LeaveRequestResponse(
            request.getId(),
            employee.getId(),
            employee.getEmployeeCode(),
            employeeName,
            department != null ? department.getId() : null,
            department != null ? department.getDepartmentName() : null,
            leaveType.getId(),
            leaveType.getCode(),
            leaveType.getName(),
            leaveType.isPaid(),
            request.getStartDate(),
            request.getEndDate(),
            request.getTotalDays(),
            request.isHalfDay(),
            request.getHalfDaySession(),
            request.getReason(),
            request.getStatus(),
            reviewer != null ? reviewer.getId() : null,
            reviewerName,
            request.getReviewedAt(),
            request.getReviewerComments(),
            request.getCancelledAt(),
            request.getCancellationReason(),
            request.getCreatedAt(),
            request.getUpdatedAt()
        );
    }

    public LeaveBalanceResponse toLeaveBalanceResponse(LeaveBalance balance) {
        Employee employee = balance.getEmployee();
        Department department = employee.getDepartment();
        LeaveType leaveType = balance.getLeaveType();
        User adjustedBy = balance.getLastAdjustedBy();

        String employeeName = (employee.getFirstName() + " " + employee.getLastName()).trim();
        String adjustedByName = adjustedBy != null
            ? (adjustedBy.getFirstName() + " " + adjustedBy.getLastName()).trim()
            : null;

        BigDecimal remaining = balance.getRemainingDays() != null ? balance.getRemainingDays() : BigDecimal.ZERO;
        BigDecimal pending = balance.getPendingDays() != null ? balance.getPendingDays() : BigDecimal.ZERO;
        BigDecimal available = remaining.subtract(pending).max(BigDecimal.ZERO);

        return new LeaveBalanceResponse(
            balance.getId(),
            employee.getId(),
            employee.getEmployeeCode(),
            employeeName,
            department != null ? department.getId() : null,
            department != null ? department.getDepartmentName() : null,
            leaveType.getId(),
            leaveType.getCode(),
            leaveType.getName(),
            leaveType.isPaid(),
            balance.getYear(),
            balance.getAllocatedDays(),
            balance.getUsedDays(),
            balance.getPendingDays(),
            remaining,
            available,
            balance.getLastAdjustmentReason(),
            adjustedByName,
            balance.getLastAdjustedAt()
        );
    }
}
