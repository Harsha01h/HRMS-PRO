package com.hrmspro.modules.department.mapper;

import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.dto.DepartmentEmployeeResponse;
import com.hrmspro.modules.department.dto.DepartmentHeadSummary;
import com.hrmspro.modules.department.dto.DepartmentResponse;
import com.hrmspro.modules.user.domain.User;
import org.springframework.stereotype.Component;

@Component
public class DepartmentMapper {

    public DepartmentResponse toResponse(Department department, long employeeCount) {
        User head = department.getDepartmentHead();
        DepartmentHeadSummary headSummary = head == null
            ? null
            : new DepartmentHeadSummary(
                head.getId(),
                head.getEmployeeId(),
                head.getFirstName(),
                head.getLastName(),
                head.getEmail(),
                head.getDesignation()
            );

        return new DepartmentResponse(
            department.getId(),
            department.getDepartmentName(),
            department.getDepartmentCode(),
            department.getDescription(),
            headSummary,
            employeeCount,
            department.getStatus(),
            department.getCreatedAt(),
            department.getUpdatedAt()
        );
    }

    public DepartmentEmployeeResponse toEmployeeResponse(User user) {
        return new DepartmentEmployeeResponse(
            user.getId(),
            user.getEmployeeId(),
            user.getFirstName(),
            user.getLastName(),
            user.getEmail(),
            user.getDesignation(),
            user.getRole(),
            user.getStatus()
        );
    }
}
