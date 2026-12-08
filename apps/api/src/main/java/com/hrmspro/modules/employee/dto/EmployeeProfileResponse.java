package com.hrmspro.modules.employee.dto;

import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.employee.domain.Gender;
import com.hrmspro.modules.user.domain.Role;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record EmployeeProfileResponse(
    UUID id,
    UUID userId,
    String employeeCode,
    String firstName,
    String lastName,
    LocalDate dateOfBirth,
    Gender gender,
    String email,
    String phoneNumber,
    String alternatePhoneNumber,
    String address,
    String profilePhotoUrl,
    EmployeeDepartmentSummary department,
    String designation,
    EmploymentType employmentType,
    LocalDate dateOfJoining,
    EmployeeManagerSummary reportingManager,
    String workLocation,
    EmploymentStatus employmentStatus,
    String emergencyContactName,
    String emergencyContactPhone,
    List<String> skills,
    Role role,
    boolean canEditPersonalDetails,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
