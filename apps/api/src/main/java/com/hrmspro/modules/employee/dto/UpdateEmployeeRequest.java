package com.hrmspro.modules.employee.dto;

import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.employee.domain.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record UpdateEmployeeRequest(
    @NotBlank(message = "Employee code is required.")
    @Size(min = 2, max = 32, message = "Employee code must be between 2 and 32 characters.")
    @Pattern(
        regexp = "^[A-Za-z0-9_-]+$",
        message = "Employee code may contain only letters, numbers, hyphens, and underscores."
    )
    String employeeCode,

    @NotBlank(message = "First name is required.")
    @Size(max = 80, message = "First name must not exceed 80 characters.")
    String firstName,

    @NotBlank(message = "Last name is required.")
    @Size(max = 80, message = "Last name must not exceed 80 characters.")
    String lastName,

    @Past(message = "Date of birth must be in the past.")
    LocalDate dateOfBirth,

    Gender gender,

    @NotBlank(message = "Email is required.")
    @Email(message = "Email must be valid.")
    @Size(max = 160, message = "Email must not exceed 160 characters.")
    String email,

    @NotBlank(message = "Phone number is required.")
    @Size(min = 6, max = 32, message = "Phone number must be between 6 and 32 characters.")
    String phoneNumber,

    @Size(max = 32, message = "Alternate phone number must not exceed 32 characters.")
    String alternatePhoneNumber,

    @Size(max = 500, message = "Address must not exceed 500 characters.")
    String address,

    @Size(max = 500, message = "Profile photo URL must not exceed 500 characters.")
    String profilePhotoUrl,

    UUID departmentId,

    @NotBlank(message = "Designation is required.")
    @Size(min = 2, max = 120, message = "Designation must be between 2 and 120 characters.")
    String designation,

    @NotNull(message = "Employment type is required.")
    EmploymentType employmentType,

    @NotNull(message = "Date of joining is required.")
    LocalDate dateOfJoining,

    UUID reportingManagerId,

    @Size(max = 120, message = "Work location must not exceed 120 characters.")
    String workLocation,

    @NotNull(message = "Employment status is required.")
    EmploymentStatus employmentStatus,

    @Size(max = 120, message = "Emergency contact name must not exceed 120 characters.")
    String emergencyContactName,

    @Size(max = 32, message = "Emergency contact phone must not exceed 32 characters.")
    String emergencyContactPhone,

    List<@NotBlank(message = "Skill entries must not be blank.") @Size(max = 80, message = "Each skill must not exceed 80 characters.") String> skills
) {
}
