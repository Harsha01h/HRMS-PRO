package com.hrmspro.modules.settings.controller;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.settings.domain.HolidayType;
import com.hrmspro.modules.settings.dto.SettingsDtos;
import com.hrmspro.modules.settings.service.SettingsService;
import com.hrmspro.modules.user.dto.UserResponse;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/settings")
@SecurityRequirement(name = "bearerAuth")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public SettingsDtos.SettingsWorkspaceResponse getWorkspace(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return settingsService.getWorkspace(principal);
    }

    @GetMapping("/company")
    @PreAuthorize("isAuthenticated()")
    public SettingsDtos.CompanyProfileResponse getCompanyProfile() {
        return settingsService.getCompanyProfile();
    }

    @PutMapping("/company")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SettingsDtos.CompanyProfileResponse updateCompanyProfile(
        @Valid @RequestBody SettingsDtos.UpdateCompanyProfileRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return settingsService.updateCompanyProfile(request, principal);
    }

    @PutMapping("/general")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SettingsDtos.CompanyProfileResponse updateGeneralPreferences(
        @Valid @RequestBody SettingsDtos.UpdateGeneralPreferencesRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return settingsService.updateGeneralPreferences(request, principal);
    }

    @GetMapping("/holidays")
    @PreAuthorize("isAuthenticated()")
    public List<SettingsDtos.HolidayResponse> listHolidays(
        @RequestParam(required = false) Integer year,
        @RequestParam(defaultValue = "false") boolean includeArchived,
        @RequestParam(required = false) HolidayType type,
        @RequestParam(required = false) String search
    ) {
        return settingsService.listHolidays(year, includeArchived, type, search);
    }

    @PostMapping("/holidays")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<SettingsDtos.HolidayResponse> createHoliday(
        @Valid @RequestBody SettingsDtos.HolidayRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(settingsService.createHoliday(request, principal));
    }

    @PutMapping("/holidays/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public SettingsDtos.HolidayResponse updateHoliday(
        @PathVariable UUID id,
        @Valid @RequestBody SettingsDtos.HolidayRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return settingsService.updateHoliday(id, request, principal);
    }

    @PatchMapping("/holidays/{id}/archive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public SettingsDtos.HolidayResponse archiveHoliday(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return settingsService.archiveHoliday(id, principal);
    }

    @PatchMapping("/holidays/{id}/restore")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public SettingsDtos.HolidayResponse restoreHoliday(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return settingsService.restoreHoliday(id, principal);
    }

    @GetMapping("/preferences")
    @PreAuthorize("isAuthenticated()")
    public SettingsDtos.UserPreferenceResponse getPersonalPreferences(
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return settingsService.getPersonalPreferences(principal);
    }

    @PutMapping("/preferences")
    @PreAuthorize("isAuthenticated()")
    public SettingsDtos.UserPreferenceResponse updatePersonalPreferences(
        @Valid @RequestBody SettingsDtos.UpdateUserPreferenceRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return settingsService.updatePersonalPreferences(request, principal);
    }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<UserResponse> listAdminUsers(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return settingsService.listAdminUsers(principal);
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public UserResponse updateUserStatus(
        @PathVariable UUID id,
        @Valid @RequestBody SettingsDtos.UpdateUserStatusRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return settingsService.updateUserStatus(id, request, principal);
    }

    @PatchMapping("/users/{id}/role")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public UserResponse updateUserRole(
        @PathVariable UUID id,
        @Valid @RequestBody SettingsDtos.UpdateUserRoleRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return settingsService.updateUserRole(id, request, principal);
    }

    @PostMapping("/users/{id}/reset-password")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public SettingsDtos.PasswordResetInitiatedResponse initiatePasswordReset(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return settingsService.initiateUserPasswordReset(id, principal);
    }

    @GetMapping("/audit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PageResponse<SettingsDtos.SettingsAuditLogResponse> listAuditLogs(
        @RequestParam(required = false) String section,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return settingsService.listAuditLogs(section, page, size, principal);
    }
}
