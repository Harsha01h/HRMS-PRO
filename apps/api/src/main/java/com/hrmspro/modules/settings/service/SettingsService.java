package com.hrmspro.modules.settings.service;

import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.service.AttendanceService;
import com.hrmspro.modules.auth.service.PasswordResetService;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.documents.repository.DocumentCategoryRepository;
import com.hrmspro.modules.helpdesk.repository.SLAPolicyRepository;
import com.hrmspro.modules.helpdesk.repository.TicketCategoryRepository;
import com.hrmspro.modules.leave.repository.LeaveTypeRepository;
import com.hrmspro.modules.payroll.domain.PayrollPolicy;
import com.hrmspro.modules.payroll.repository.PayrollPolicyRepository;
import com.hrmspro.modules.settings.domain.Holiday;
import com.hrmspro.modules.settings.domain.HolidayType;
import com.hrmspro.modules.settings.domain.OrganizationSetting;
import com.hrmspro.modules.settings.domain.SettingsAuditLog;
import com.hrmspro.modules.settings.domain.UserPreference;
import com.hrmspro.modules.settings.dto.SettingsDtos;
import com.hrmspro.modules.settings.repository.HolidayRepository;
import com.hrmspro.modules.settings.repository.OrganizationSettingRepository;
import com.hrmspro.modules.settings.repository.SettingsAuditLogRepository;
import com.hrmspro.modules.settings.repository.UserPreferenceRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.dto.UserResponse;
import com.hrmspro.modules.user.mapper.UserMapper;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import com.hrmspro.shared.security.SecurityActorResolver;
import java.time.DateTimeException;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SettingsService {

    private static final Set<String> ALLOWED_DATE_FORMATS = Set.of(
        "dd MMM yyyy",
        "yyyy-MM-dd",
        "dd/MM/yyyy",
        "MM/dd/yyyy"
    );

    private final OrganizationSettingRepository orgSettingRepository;
    private final HolidayRepository holidayRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final SettingsAuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final RefreshTokenService refreshTokenService;
    private final PasswordResetService passwordResetService;

    private final ObjectProvider<AttendancePolicyRepository> attendancePolicyRepoProvider;
    private final ObjectProvider<PayrollPolicyRepository> payrollPolicyRepoProvider;
    private final ObjectProvider<LeaveTypeRepository> leaveTypeRepoProvider;
    private final ObjectProvider<DocumentCategoryRepository> docCategoryRepoProvider;
    private final ObjectProvider<SLAPolicyRepository> slaPolicyRepoProvider;
    private final ObjectProvider<TicketCategoryRepository> ticketCategoryRepoProvider;

    public SettingsService(
        OrganizationSettingRepository orgSettingRepository,
        HolidayRepository holidayRepository,
        UserPreferenceRepository preferenceRepository,
        SettingsAuditLogRepository auditLogRepository,
        UserRepository userRepository,
        UserMapper userMapper,
        RefreshTokenService refreshTokenService,
        PasswordResetService passwordResetService,
        ObjectProvider<AttendancePolicyRepository> attendancePolicyRepoProvider,
        ObjectProvider<PayrollPolicyRepository> payrollPolicyRepoProvider,
        ObjectProvider<LeaveTypeRepository> leaveTypeRepoProvider,
        ObjectProvider<DocumentCategoryRepository> docCategoryRepoProvider,
        ObjectProvider<SLAPolicyRepository> slaPolicyRepoProvider,
        ObjectProvider<TicketCategoryRepository> ticketCategoryRepoProvider
    ) {
        this.orgSettingRepository = orgSettingRepository;
        this.holidayRepository = holidayRepository;
        this.preferenceRepository = preferenceRepository;
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.refreshTokenService = refreshTokenService;
        this.passwordResetService = passwordResetService;
        this.attendancePolicyRepoProvider = attendancePolicyRepoProvider;
        this.payrollPolicyRepoProvider = payrollPolicyRepoProvider;
        this.leaveTypeRepoProvider = leaveTypeRepoProvider;
        this.docCategoryRepoProvider = docCategoryRepoProvider;
        this.slaPolicyRepoProvider = slaPolicyRepoProvider;
        this.ticketCategoryRepoProvider = ticketCategoryRepoProvider;
    }

    @Transactional
    public SettingsDtos.SettingsWorkspaceResponse getWorkspace(AuthUserPrincipal principal) {
        User actor = requireActor(principal);
        Role role = actor.getRole();
        OrganizationSetting org = resolveOrCreateOrgSetting();
        UserPreference pref = resolveOrCreatePreference(actor);

        boolean isSuperAdmin = role == Role.SUPER_ADMIN;
        boolean isHrOrSuper = isSuperAdmin || role == Role.HR_ADMIN;

        List<SettingsDtos.PolicySummaryItem> policies = isHrOrSuper
            ? buildPolicySummaries(isSuperAdmin)
            : List.of();

        return new SettingsDtos.SettingsWorkspaceResponse(
            role,
            isSuperAdmin,
            isSuperAdmin,
            isHrOrSuper,
            isHrOrSuper,
            toCompanyResponse(org),
            toPreferenceResponse(pref),
            policies
        );
    }

    @Transactional
    public SettingsDtos.CompanyProfileResponse getCompanyProfile() {
        return toCompanyResponse(resolveOrCreateOrgSetting());
    }

    @Transactional
    public SettingsDtos.CompanyProfileResponse updateCompanyProfile(
        SettingsDtos.UpdateCompanyProfileRequest req,
        AuthUserPrincipal principal
    ) {
        User actor = requireSuperAdmin(principal);
        OrganizationSetting org = resolveOrCreateOrgSetting();
        String prev = "company=" + org.getCompanyName() + ", email=" + org.getContactEmail();

        org.setCompanyName(req.companyName().trim());
        org.setLogoUrl(validateOptionalUrl(req.logoUrl(), "Logo URL"));
        org.setContactEmail(cleanOptional(req.contactEmail()));
        org.setContactPhone(cleanOptional(req.contactPhone()));
        org.setWebsite(validateOptionalUrl(req.website(), "Website URL"));
        org.setAddress(cleanOptional(req.address()));

        OrganizationSetting saved = orgSettingRepository.save(org);
        syncCompanyDisplayNameToPayroll(saved.getCompanyName());

        recordAudit(
            "COMPANY_PROFILE",
            "UPDATED_COMPANY_PROFILE",
            "OrganizationSetting",
            saved.getSettingKey(),
            prev,
            "company=" + saved.getCompanyName() + ", email=" + saved.getContactEmail(),
            actor
        );
        return toCompanyResponse(saved);
    }

    @Transactional
    public SettingsDtos.CompanyProfileResponse updateGeneralPreferences(
        SettingsDtos.UpdateGeneralPreferencesRequest req,
        AuthUserPrincipal principal
    ) {
        User actor = requireSuperAdmin(principal);
        String zone = validateZoneId(req.timezone());
        String currency = req.currencyCode().trim().toUpperCase(Locale.ROOT);
        String dateFormat = req.dateFormat().trim();
        if (!ALLOWED_DATE_FORMATS.contains(dateFormat)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported date format. Allowed: " + ALLOWED_DATE_FORMATS);
        }

        OrganizationSetting org = resolveOrCreateOrgSetting();
        String prev = "tz=" + org.getTimezone() + ", currency=" + org.getCurrencyCode()
            + ", fyMonth=" + org.getFinancialYearStartMonth()
            + ", excludeHolidaysFromLeave=" + org.isExcludeHolidaysFromLeave();

        org.setTimezone(zone);
        org.setCurrencyCode(currency);
        org.setDateFormat(dateFormat);
        org.setFinancialYearStartMonth(req.financialYearStartMonth());
        org.setExcludeHolidaysFromLeave(req.excludeHolidaysFromLeave());

        OrganizationSetting saved = orgSettingRepository.save(org);
        syncGeneralDefaultsToPolicies(zone, currency);

        recordAudit(
            "GENERAL_PREFERENCES",
            "UPDATED_GENERAL_PREFERENCES",
            "OrganizationSetting",
            saved.getSettingKey(),
            prev,
            "tz=" + saved.getTimezone() + ", currency=" + saved.getCurrencyCode()
                + ", fyMonth=" + saved.getFinancialYearStartMonth()
                + ", excludeHolidaysFromLeave=" + saved.isExcludeHolidaysFromLeave(),
            actor
        );
        return toCompanyResponse(saved);
    }

    public List<SettingsDtos.HolidayResponse> listHolidays(
        Integer year,
        Boolean includeArchived,
        HolidayType type,
        String search
    ) {
        boolean showArchived = Boolean.TRUE.equals(includeArchived);
        String q = search != null && !search.isBlank() ? search.trim().toLowerCase(Locale.ROOT) : null;
        return holidayRepository.findAllByOrderByHolidayDateAsc().stream()
            .filter(h -> showArchived || !h.isArchived())
            .filter(h -> year == null || h.getHolidayDate().getYear() == year)
            .filter(h -> type == null || h.getHolidayType() == type)
            .filter(h -> q == null || h.getName().toLowerCase(Locale.ROOT).contains(q)
                || (h.getDescription() != null && h.getDescription().toLowerCase(Locale.ROOT).contains(q)))
            .map(this::toHolidayResponse)
            .toList();
    }

    @Transactional
    public SettingsDtos.HolidayResponse createHoliday(
        SettingsDtos.HolidayRequest req,
        AuthUserPrincipal principal
    ) {
        User actor = requireHrOrSuperAdmin(principal);
        String name = req.name().trim();
        if (holidayRepository.existsByHolidayDateAndNameIgnoreCase(req.holidayDate(), name)) {
            throw new ApiException(HttpStatus.CONFLICT, "Holiday '" + name + "' already exists on " + req.holidayDate() + ".");
        }

        Holiday holiday = new Holiday();
        holiday.setName(name);
        holiday.setHolidayDate(req.holidayDate());
        holiday.setHolidayType(req.holidayType());
        holiday.setDescription(cleanOptional(req.description()));
        holiday.setOptionalHoliday(req.optionalHoliday());
        holiday.setActive(req.active());
        holiday.setArchived(false);

        Holiday saved = holidayRepository.save(holiday);
        recordAudit(
            "HOLIDAY_CALENDAR",
            "CREATED_HOLIDAY",
            "Holiday",
            saved.getHolidayDate().toString(),
            null,
            saved.getName() + " (" + saved.getHolidayType() + ", active=" + saved.isActive() + ")",
            actor
        );
        return toHolidayResponse(saved);
    }

    @Transactional
    public SettingsDtos.HolidayResponse updateHoliday(
        UUID id,
        SettingsDtos.HolidayRequest req,
        AuthUserPrincipal principal
    ) {
        User actor = requireHrOrSuperAdmin(principal);
        Holiday holiday = holidayRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Holiday not found."));
        String name = req.name().trim();
        if (holidayRepository.existsByHolidayDateAndNameIgnoreCaseAndIdNot(req.holidayDate(), name, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Another holiday named '" + name + "' already exists on " + req.holidayDate() + ".");
        }

        String prev = holiday.getName() + " on " + holiday.getHolidayDate() + " (" + holiday.getHolidayType() + ")";
        holiday.setName(name);
        holiday.setHolidayDate(req.holidayDate());
        holiday.setHolidayType(req.holidayType());
        holiday.setDescription(cleanOptional(req.description()));
        holiday.setOptionalHoliday(req.optionalHoliday());
        holiday.setActive(req.active());

        Holiday saved = holidayRepository.save(holiday);
        recordAudit(
            "HOLIDAY_CALENDAR",
            "UPDATED_HOLIDAY",
            "Holiday",
            saved.getHolidayDate().toString(),
            prev,
            saved.getName() + " on " + saved.getHolidayDate() + " (" + saved.getHolidayType() + ", active=" + saved.isActive() + ")",
            actor
        );
        return toHolidayResponse(saved);
    }

    @Transactional
    public SettingsDtos.HolidayResponse archiveHoliday(UUID id, AuthUserPrincipal principal) {
        User actor = requireHrOrSuperAdmin(principal);
        Holiday holiday = holidayRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Holiday not found."));
        holiday.setArchived(true);
        holiday.setActive(false);
        Holiday saved = holidayRepository.save(holiday);
        recordAudit(
            "HOLIDAY_CALENDAR",
            "ARCHIVED_HOLIDAY",
            "Holiday",
            saved.getHolidayDate().toString(),
            "archived=false",
            saved.getName() + " archived=true",
            actor
        );
        return toHolidayResponse(saved);
    }

    @Transactional
    public SettingsDtos.HolidayResponse restoreHoliday(UUID id, AuthUserPrincipal principal) {
        User actor = requireHrOrSuperAdmin(principal);
        Holiday holiday = holidayRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Holiday not found."));
        holiday.setArchived(false);
        holiday.setActive(true);
        Holiday saved = holidayRepository.save(holiday);
        recordAudit(
            "HOLIDAY_CALENDAR",
            "RESTORED_HOLIDAY",
            "Holiday",
            saved.getHolidayDate().toString(),
            "archived=true",
            saved.getName() + " active=true",
            actor
        );
        return toHolidayResponse(saved);
    }

    @Transactional
    public SettingsDtos.UserPreferenceResponse getPersonalPreferences(AuthUserPrincipal principal) {
        User actor = requireActor(principal);
        return toPreferenceResponse(resolveOrCreatePreference(actor));
    }

    @Transactional
    public SettingsDtos.UserPreferenceResponse updatePersonalPreferences(
        SettingsDtos.UpdateUserPreferenceRequest req,
        AuthUserPrincipal principal
    ) {
        User actor = requireActor(principal);
        UserPreference pref = resolveOrCreatePreference(actor);
        pref.setThemePreference(req.themePreference());
        pref.setEmailNotificationsEnabled(req.emailNotificationsEnabled());
        pref.setNotifyLeaveEvents(req.notifyLeaveEvents());
        pref.setNotifyAttendanceEvents(req.notifyAttendanceEvents());
        pref.setNotifyPayrollEvents(req.notifyPayrollEvents());
        pref.setNotifyRecruitmentEvents(req.notifyRecruitmentEvents());
        pref.setNotifyDocumentEvents(req.notifyDocumentEvents());
        pref.setNotifyHelpdeskEvents(req.notifyHelpdeskEvents());
        return toPreferenceResponse(preferenceRepository.save(pref));
    }

    public List<UserResponse> listAdminUsers(AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        return userRepository.findAll().stream()
            .sorted((a, b) -> a.getEmail().compareToIgnoreCase(b.getEmail()))
            .map(userMapper::toResponse)
            .toList();
    }

    @Transactional
    public UserResponse updateUserStatus(
        UUID targetUserId,
        SettingsDtos.UpdateUserStatusRequest req,
        AuthUserPrincipal principal
    ) {
        User actor = requireHrOrSuperAdmin(principal);
        User target = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Target user not found."));

        if (actor.getId().equals(target.getId()) && req.status() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "You cannot suspend or deactivate your own account.");
        }
        if (actor.getRole() == Role.HR_ADMIN
            && (target.getRole() == Role.SUPER_ADMIN || target.getRole() == Role.HR_ADMIN)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "HR Administrators cannot change account status of Super Admin or fellow HR Admin users.");
        }
        if (target.getRole() == Role.SUPER_ADMIN
            && target.getStatus() == AccountStatus.ACTIVE
            && req.status() != AccountStatus.ACTIVE) {
            assertNotLastActiveSuperAdmin(target.getId());
        }

        AccountStatus prevStatus = target.getStatus();
        target.setStatus(req.status());
        if (req.status() != AccountStatus.ACTIVE) {
            target.incrementTokenVersion();
            refreshTokenService.revokeAll(target);
        }
        User saved = userRepository.save(target);

        recordAudit(
            "USER_ADMINISTRATION",
            "UPDATED_USER_STATUS",
            "User",
            saved.getEmail(),
            "status=" + prevStatus,
            "status=" + saved.getStatus() + (req.reason() != null ? " (" + req.reason().trim() + ")" : ""),
            actor
        );
        return userMapper.toResponse(saved);
    }

    @Transactional
    public UserResponse updateUserRole(
        UUID targetUserId,
        SettingsDtos.UpdateUserRoleRequest req,
        AuthUserPrincipal principal
    ) {
        User actor = requireSuperAdmin(principal);
        User target = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Target user not found."));

        if (actor.getId().equals(target.getId()) && req.role() != Role.SUPER_ADMIN) {
            throw new ApiException(HttpStatus.CONFLICT, "You cannot demote your own Super Admin privileges.");
        }
        if (target.getRole() == Role.SUPER_ADMIN && req.role() != Role.SUPER_ADMIN) {
            assertNotLastActiveSuperAdmin(target.getId());
        }

        Role prevRole = target.getRole();
        target.setRole(req.role());
        target.incrementTokenVersion();
        User saved = userRepository.save(target);
        refreshTokenService.revokeAll(saved);

        recordAudit(
            "USER_ADMINISTRATION",
            "UPDATED_USER_ROLE",
            "User",
            saved.getEmail(),
            "role=" + prevRole,
            "role=" + saved.getRole() + (req.reason() != null ? " (" + req.reason().trim() + ")" : ""),
            actor
        );
        return userMapper.toResponse(saved);
    }

    @Transactional
    public SettingsDtos.PasswordResetInitiatedResponse initiateUserPasswordReset(
        UUID targetUserId,
        AuthUserPrincipal principal
    ) {
        User actor = requireHrOrSuperAdmin(principal);
        User target = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Target user not found."));

        if (actor.getRole() == Role.HR_ADMIN && target.getRole() == Role.SUPER_ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "HR Administrators cannot initiate password resets for Super Admin accounts.");
        }
        if (target.getStatus() == AccountStatus.SUSPENDED) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot issue password reset for a suspended account.");
        }

        PasswordResetService.IssuedResetToken issued = passwordResetService.issueToken(target);
        target.incrementTokenVersion();
        userRepository.save(target);
        refreshTokenService.revokeAll(target);

        recordAudit(
            "USER_ADMINISTRATION",
            "INITIATED_PASSWORD_RESET",
            "User",
            target.getEmail(),
            null,
            "Reset token issued & active sessions invalidated",
            actor
        );

        return new SettingsDtos.PasswordResetInitiatedResponse(
            target.getId(),
            target.getEmail(),
            issued.expiresAt(),
            "Password reset initiated and existing sessions invalidated."
        );
    }

    public PageResponse<SettingsDtos.SettingsAuditLogResponse> listAuditLogs(
        String section,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        requireHrOrSuperAdmin(principal);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), 50);
        PageRequest pageable = PageRequest.of(boundedPage, boundedSize);
        Page<SettingsAuditLog> results = (section != null && !section.isBlank())
            ? auditLogRepository.findBySectionIgnoreCaseOrderByPerformedAtDesc(section.trim(), pageable)
            : auditLogRepository.findAllByOrderByPerformedAtDesc(pageable);

        return PageResponse.from(results.map(a -> new SettingsDtos.SettingsAuditLogResponse(
            a.getId(),
            a.getSection(),
            a.getAction(),
            a.getTargetEntity(),
            a.getTargetIdentifier(),
            a.getPreviousSummary(),
            a.getNewSummary(),
            a.getPerformedBy() != null ? a.getPerformedBy().getId() : null,
            a.getPerformedByName(),
            a.getPerformedAt()
        )));
    }

    private void assertNotLastActiveSuperAdmin(UUID targetUserId) {
        long otherActiveSuperAdmins = userRepository.findAll().stream()
            .filter(u -> u.getRole() == Role.SUPER_ADMIN && u.getStatus() == AccountStatus.ACTIVE && !u.getId().equals(targetUserId))
            .count();
        if (otherActiveSuperAdmins <= 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Operation blocked: system must retain at least one active SUPER_ADMIN.");
        }
    }

    private OrganizationSetting resolveOrCreateOrgSetting() {
        return orgSettingRepository.findBySettingKey(OrganizationSetting.DEFAULT_KEY)
            .orElseGet(() -> {
                OrganizationSetting s = new OrganizationSetting();
                s.setSettingKey(OrganizationSetting.DEFAULT_KEY);
                return orgSettingRepository.save(s);
            });
    }

    private UserPreference resolveOrCreatePreference(User actor) {
        return preferenceRepository.findByUser_Id(actor.getId())
            .orElseGet(() -> {
                User managed = userRepository.findById(actor.getId()).orElse(actor);
                UserPreference p = new UserPreference();
                p.setUser(managed);
                return preferenceRepository.save(p);
            });
    }

    private void syncCompanyDisplayNameToPayroll(String companyName) {
        PayrollPolicyRepository payRepo = payrollPolicyRepoProvider.getIfAvailable();
        if (payRepo != null) {
            payRepo.findAll().stream().findFirst().ifPresent(p -> {
                p.setCompanyDisplayName(companyName);
                payRepo.save(p);
            });
        }
    }

    private void syncGeneralDefaultsToPolicies(String timezone, String currencyCode) {
        AttendancePolicyRepository attRepo = attendancePolicyRepoProvider.getIfAvailable();
        if (attRepo != null) {
            attRepo.findByPolicyKey(AttendanceService.DEFAULT_POLICY_KEY).ifPresent(p -> {
                p.setTimezone(timezone);
                attRepo.save(p);
            });
        }
        PayrollPolicyRepository payRepo = payrollPolicyRepoProvider.getIfAvailable();
        if (payRepo != null) {
            payRepo.findAll().stream().findFirst().ifPresent(p -> {
                p.setCurrencyCode(currencyCode);
                payRepo.save(p);
            });
        }
    }

    private List<SettingsDtos.PolicySummaryItem> buildPolicySummaries(boolean isSuperAdmin) {
        List<SettingsDtos.PolicySummaryItem> items = new ArrayList<>();

        String attSummary = attendancePolicyRepoProvider.getIfAvailable() != null
            ? attendancePolicyRepoProvider.getIfAvailable().findByPolicyKey(AttendanceService.DEFAULT_POLICY_KEY)
                .map(p -> p.getWorkStartTime() + "–" + p.getWorkEndTime() + " (" + p.getTimezone() + "), grace " + p.getGracePeriodMinutes() + "m")
                .orElse("Configured defaults active")
            : "Attendance shift & grace policy";
        items.add(new SettingsDtos.PolicySummaryItem("ATTENDANCE", "Attendance & Work Schedule Policy", attSummary, "/attendance", true));

        long leaveTypeCount = leaveTypeRepoProvider.getIfAvailable() != null ? leaveTypeRepoProvider.getIfAvailable().count() : 0;
        items.add(new SettingsDtos.PolicySummaryItem("LEAVE", "Leave Types & Approval Rules", leaveTypeCount + " leave types configured", "/leave", true));

        String paySummary = payrollPolicyRepoProvider.getIfAvailable() != null
            ? payrollPolicyRepoProvider.getIfAvailable().findAll().stream().findFirst()
                .map(p -> "Currency " + p.getCurrencyCode() + ", Basis " + p.getProrationBasis())
                .orElse("Payroll components & statutory policy")
            : "Payroll components & statutory policy";
        items.add(new SettingsDtos.PolicySummaryItem("PAYROLL", "Payroll Policy & Salary Structures", paySummary, "/payroll", isSuperAdmin));

        items.add(new SettingsDtos.PolicySummaryItem("RECRUITMENT", "Recruitment & Offer Workflow Policy", "Hiring stages, interview feedback & offer approval controls", "/recruitment", true));

        long docCatCount = docCategoryRepoProvider.getIfAvailable() != null ? docCategoryRepoProvider.getIfAvailable().count() : 0;
        items.add(new SettingsDtos.PolicySummaryItem("DOCUMENTS", "Document Retention & Categories", docCatCount + " document categories active", "/documents", true));

        long slaCount = slaPolicyRepoProvider.getIfAvailable() != null ? slaPolicyRepoProvider.getIfAvailable().count() : 0;
        long hdCatCount = ticketCategoryRepoProvider.getIfAvailable() != null ? ticketCategoryRepoProvider.getIfAvailable().count() : 0;
        items.add(new SettingsDtos.PolicySummaryItem("HELPDESK", "Helpdesk SLAs & Support Categories", slaCount + " SLA policies, " + hdCatCount + " categories", "/helpdesk", isSuperAdmin));

        return items;
    }

    private void recordAudit(
        String section,
        String action,
        String targetEntity,
        String targetIdentifier,
        String prev,
        String next,
        User actor
    ) {
        SettingsAuditLog log = new SettingsAuditLog();
        log.setSection(section);
        log.setAction(action);
        log.setTargetEntity(targetEntity);
        log.setTargetIdentifier(targetIdentifier);
        log.setPreviousSummary(truncate(prev, 600));
        log.setNewSummary(truncate(next, 600));
        log.setPerformedBy(userRepository.findById(actor.getId()).orElse(actor));
        log.setPerformedByName(SecurityActorResolver.formatName(actor));
        log.setPerformedAt(OffsetDateTime.now());
        auditLogRepository.save(log);
    }

    private User requireActor(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        return userRepository.findById(principal.getUser().getId()).orElse(principal.getUser());
    }

    private User requireSuperAdmin(AuthUserPrincipal principal) {
        User u = requireActor(principal);
        if (u.getRole() != Role.SUPER_ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Requires SUPER_ADMIN privileges.");
        }
        return u;
    }

    private User requireHrOrSuperAdmin(AuthUserPrincipal principal) {
        User u = requireActor(principal);
        if (u.getRole() != Role.SUPER_ADMIN && u.getRole() != Role.HR_ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Requires SUPER_ADMIN or HR_ADMIN privileges.");
        }
        return u;
    }

    private String validateZoneId(String raw) {
        try {
            return ZoneId.of(raw.trim()).getId();
        } catch (DateTimeException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid timezone identifier: " + raw);
        }
    }

    private String validateOptionalUrl(String raw, String field) {
        String clean = cleanOptional(raw);
        if (clean == null) return null;
        String lower = clean.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("https://") && !lower.startsWith("http://") && !lower.startsWith("/")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, field + " must begin with http://, https://, or /.");
        }
        return clean;
    }

    private static String cleanOptional(String val) {
        return val == null || val.isBlank() ? null : val.trim();
    }

    private static String truncate(String val, int max) {
        if (val == null) return null;
        return val.length() <= max ? val : val.substring(0, max);
    }

    private SettingsDtos.CompanyProfileResponse toCompanyResponse(OrganizationSetting s) {
        return new SettingsDtos.CompanyProfileResponse(
            s.getCompanyName(),
            s.getLogoUrl(),
            s.getContactEmail(),
            s.getContactPhone(),
            s.getWebsite(),
            s.getAddress(),
            s.getTimezone(),
            s.getCurrencyCode(),
            s.getDateFormat(),
            s.getFinancialYearStartMonth(),
            s.isExcludeHolidaysFromLeave(),
            s.getUpdatedAt()
        );
    }

    private SettingsDtos.HolidayResponse toHolidayResponse(Holiday h) {
        return new SettingsDtos.HolidayResponse(
            h.getId(),
            h.getName(),
            h.getHolidayDate(),
            h.getHolidayType(),
            h.getDescription(),
            h.isOptionalHoliday(),
            h.isActive(),
            h.isArchived(),
            h.getCreatedAt(),
            h.getUpdatedAt()
        );
    }

    private SettingsDtos.UserPreferenceResponse toPreferenceResponse(UserPreference p) {
        return new SettingsDtos.UserPreferenceResponse(
            p.getUser().getId(),
            p.getThemePreference(),
            p.isEmailNotificationsEnabled(),
            p.isNotifyLeaveEvents(),
            p.isNotifyAttendanceEvents(),
            p.isNotifyPayrollEvents(),
            p.isNotifyRecruitmentEvents(),
            p.isNotifyDocumentEvents(),
            p.isNotifyHelpdeskEvents(),
            p.getUpdatedAt()
        );
    }
}
