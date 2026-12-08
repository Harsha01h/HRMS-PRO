package com.hrmspro.modules.settings.dto;

import com.hrmspro.modules.settings.domain.HolidayType;
import com.hrmspro.modules.settings.domain.ThemePreference;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class SettingsDtos {

    private SettingsDtos() {
    }

    public record CompanyProfileResponse(
        String companyName,
        String logoUrl,
        String contactEmail,
        String contactPhone,
        String website,
        String address,
        String timezone,
        String currencyCode,
        String dateFormat,
        int financialYearStartMonth,
        boolean excludeHolidaysFromLeave,
        OffsetDateTime updatedAt
    ) {
    }

    public record UpdateCompanyProfileRequest(
        @NotBlank @Size(max = 160) String companyName,
        @Size(max = 500) String logoUrl,
        @Email @Size(max = 160) String contactEmail,
        @Size(max = 40) String contactPhone,
        @Size(max = 240) String website,
        @Size(max = 500) String address
    ) {
    }

    public record UpdateGeneralPreferencesRequest(
        @NotBlank @Size(max = 64) String timezone,
        @NotBlank @Size(min = 3, max = 8) String currencyCode,
        @NotBlank @Size(max = 32) String dateFormat,
        @Min(1) @Max(12) int financialYearStartMonth,
        boolean excludeHolidaysFromLeave
    ) {
    }

    public record HolidayResponse(
        UUID id,
        String name,
        LocalDate holidayDate,
        HolidayType holidayType,
        String description,
        boolean optionalHoliday,
        boolean active,
        boolean archived,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
    ) {
    }

    public record HolidayRequest(
        @NotBlank @Size(max = 140) String name,
        @NotNull LocalDate holidayDate,
        @NotNull HolidayType holidayType,
        @Size(max = 500) String description,
        boolean optionalHoliday,
        boolean active
    ) {
    }

    public record UserPreferenceResponse(
        UUID userId,
        ThemePreference themePreference,
        boolean emailNotificationsEnabled,
        boolean notifyLeaveEvents,
        boolean notifyAttendanceEvents,
        boolean notifyPayrollEvents,
        boolean notifyRecruitmentEvents,
        boolean notifyDocumentEvents,
        boolean notifyHelpdeskEvents,
        OffsetDateTime updatedAt
    ) {
    }

    public record UpdateUserPreferenceRequest(
        @NotNull ThemePreference themePreference,
        boolean emailNotificationsEnabled,
        boolean notifyLeaveEvents,
        boolean notifyAttendanceEvents,
        boolean notifyPayrollEvents,
        boolean notifyRecruitmentEvents,
        boolean notifyDocumentEvents,
        boolean notifyHelpdeskEvents
    ) {
    }

    public record UpdateUserStatusRequest(
        @NotNull AccountStatus status,
        @Size(max = 300) String reason
    ) {
    }

    public record UpdateUserRoleRequest(
        @NotNull Role role,
        @Size(max = 300) String reason
    ) {
    }

    public record PasswordResetInitiatedResponse(
        UUID userId,
        String email,
        OffsetDateTime expiresAt,
        String message
    ) {
    }

    public record PolicySummaryItem(
        String moduleKey,
        String title,
        String summary,
        String routePath,
        boolean canEdit
    ) {
    }

    public record SettingsAuditLogResponse(
        UUID id,
        String section,
        String action,
        String targetEntity,
        String targetIdentifier,
        String previousSummary,
        String newSummary,
        UUID performedByUserId,
        String performedByName,
        OffsetDateTime performedAt
    ) {
    }

    public record SettingsWorkspaceResponse(
        Role viewerRole,
        boolean canManageCompanyAndGeneral,
        boolean canManageRoles,
        boolean canManageHolidaysAndUsers,
        boolean canViewAudit,
        CompanyProfileResponse organization,
        UserPreferenceResponse personalPreferences,
        List<PolicySummaryItem> modulePolicies
    ) {
    }
}
