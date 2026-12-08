package com.hrmspro.modules.employee.mapper;

import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.dto.EmployeeDepartmentSummary;
import com.hrmspro.modules.employee.dto.EmployeeManagerSummary;
import com.hrmspro.modules.employee.dto.EmployeeProfileResponse;
import com.hrmspro.modules.employee.dto.EmployeeResponse;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class EmployeeMapper {

    public EmployeeResponse toResponse(Employee employee, boolean includeSensitivePersonal) {
        return new EmployeeResponse(
            employee.getId(),
            employee.getUser().getId(),
            employee.getEmployeeCode(),
            employee.getFirstName(),
            employee.getLastName(),
            includeSensitivePersonal ? employee.getDateOfBirth() : null,
            employee.getGender(),
            employee.getEmail(),
            employee.getPhoneNumber(),
            includeSensitivePersonal ? employee.getAlternatePhoneNumber() : null,
            includeSensitivePersonal ? employee.getAddress() : null,
            employee.getProfilePhotoUrl(),
            toDepartmentSummary(employee.getDepartment()),
            employee.getDesignation(),
            employee.getEmploymentType(),
            employee.getDateOfJoining(),
            toManagerSummary(employee.getReportingManager()),
            employee.getWorkLocation(),
            employee.getEmploymentStatus(),
            includeSensitivePersonal ? employee.getEmergencyContactName() : null,
            includeSensitivePersonal ? employee.getEmergencyContactPhone() : null,
            employee.getSkills() == null ? List.of() : List.copyOf(employee.getSkills()),
            employee.getUser().getRole(),
            employee.getCreatedAt(),
            employee.getUpdatedAt()
        );
    }

    public EmployeeProfileResponse toProfileResponse(
        Employee employee,
        boolean includeSensitivePersonal,
        boolean canEditPersonalDetails
    ) {
        return new EmployeeProfileResponse(
            employee.getId(),
            employee.getUser().getId(),
            employee.getEmployeeCode(),
            employee.getFirstName(),
            employee.getLastName(),
            includeSensitivePersonal ? employee.getDateOfBirth() : null,
            employee.getGender(),
            employee.getEmail(),
            employee.getPhoneNumber(),
            includeSensitivePersonal ? employee.getAlternatePhoneNumber() : null,
            includeSensitivePersonal ? employee.getAddress() : null,
            employee.getProfilePhotoUrl(),
            toDepartmentSummary(employee.getDepartment()),
            employee.getDesignation(),
            employee.getEmploymentType(),
            employee.getDateOfJoining(),
            toManagerSummary(employee.getReportingManager()),
            employee.getWorkLocation(),
            employee.getEmploymentStatus(),
            includeSensitivePersonal ? employee.getEmergencyContactName() : null,
            includeSensitivePersonal ? employee.getEmergencyContactPhone() : null,
            employee.getSkills() == null ? List.of() : List.copyOf(employee.getSkills()),
            employee.getUser().getRole(),
            canEditPersonalDetails,
            employee.getCreatedAt(),
            employee.getUpdatedAt()
        );
    }

    private EmployeeDepartmentSummary toDepartmentSummary(Department department) {
        if (department == null) {
            return null;
        }
        return new EmployeeDepartmentSummary(
            department.getId(),
            department.getDepartmentName(),
            department.getDepartmentCode()
        );
    }

    private EmployeeManagerSummary toManagerSummary(Employee manager) {
        if (manager == null) {
            return null;
        }
        return new EmployeeManagerSummary(
            manager.getId(),
            manager.getEmployeeCode(),
            manager.getFirstName(),
            manager.getLastName(),
            manager.getEmail(),
            manager.getDesignation()
        );
    }
}
