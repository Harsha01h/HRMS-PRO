package com.hrmspro.modules.attendance.mapper;

import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.dto.AttendancePolicyResponse;
import com.hrmspro.modules.attendance.dto.AttendanceRecordResponse;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.user.domain.User;
import java.util.LinkedHashSet;
import org.springframework.stereotype.Component;

@Component
public class AttendanceMapper {

    public AttendanceRecordResponse toResponse(AttendanceRecord record) {
        Employee employee = record.getEmployee();
        Department department = employee.getDepartment();
        User correctedBy = record.getCorrectedBy();

        String employeeName = (employee.getFirstName() + " " + employee.getLastName()).trim();
        String correctedByName = correctedBy != null
            ? (correctedBy.getFirstName() + " " + correctedBy.getLastName()).trim()
            : null;

        return new AttendanceRecordResponse(
            record.getId(),
            employee.getId(),
            employee.getEmployeeCode(),
            employeeName,
            department != null ? department.getId() : null,
            department != null ? department.getDepartmentName() : null,
            record.getAttendanceDate(),
            record.getCheckInTime(),
            record.getCheckOutTime(),
            record.getTotalWorkingMinutes(),
            record.getLateMinutes(),
            record.getEarlyDepartureMinutes(),
            record.getStatus(),
            record.getRemarks(),
            record.isManuallyCorrected(),
            record.getCorrectionReason(),
            correctedBy != null ? correctedBy.getId() : null,
            correctedByName,
            record.getCorrectedAt(),
            record.getCreatedAt(),
            record.getUpdatedAt()
        );
    }

    public AttendancePolicyResponse toPolicyResponse(AttendancePolicy policy) {
        return new AttendancePolicyResponse(
            policy.getPolicyKey(),
            policy.getTimezone(),
            policy.getWorkStartTime(),
            policy.getWorkEndTime(),
            policy.getGracePeriodMinutes(),
            policy.getMinFullDayMinutes(),
            policy.getMinHalfDayMinutes(),
            new LinkedHashSet<>(policy.getWeeklyOffDays()),
            policy.getUpdatedAt()
        );
    }
}
