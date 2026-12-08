package com.hrmspro.modules.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Self-service profile fields an employee is permitted to update.
 * Protected fields (employeeCode, email, department, designation, manager, status, role) are excluded.
 */
public record UpdateSelfProfileRequest(
    @NotBlank(message = "Phone number is required.")
    @Size(min = 6, max = 32, message = "Phone number must be between 6 and 32 characters.")
    String phoneNumber,

    @Size(max = 32, message = "Alternate phone number must not exceed 32 characters.")
    String alternatePhoneNumber,

    @Size(max = 500, message = "Address must not exceed 500 characters.")
    String address,

    @Size(max = 500, message = "Profile photo URL must not exceed 500 characters.")
    String profilePhotoUrl,

    @Size(max = 120, message = "Emergency contact name must not exceed 120 characters.")
    String emergencyContactName,

    @Size(max = 32, message = "Emergency contact phone must not exceed 32 characters.")
    String emergencyContactPhone,

    List<@NotBlank(message = "Skill entries must not be blank.") @Size(max = 80, message = "Each skill must not exceed 80 characters.") String> skills
) {
}
