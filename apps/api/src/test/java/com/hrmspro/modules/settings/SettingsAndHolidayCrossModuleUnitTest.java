package com.hrmspro.modules.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hrmspro.modules.attendance.config.AttendanceProperties;
import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.dto.CheckInRequest;
import com.hrmspro.modules.attendance.mapper.AttendanceMapper;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.attendance.service.AttendanceService;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.leave.config.LeaveProperties;
import com.hrmspro.modules.leave.domain.LeaveBalance;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveType;
import com.hrmspro.modules.leave.dto.CreateLeaveRequest;
import com.hrmspro.modules.leave.mapper.LeaveMapper;
import com.hrmspro.modules.leave.repository.LeaveBalanceAdjustmentRepository;
import com.hrmspro.modules.leave.repository.LeaveBalanceRepository;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.leave.repository.LeaveTypeRepository;
import com.hrmspro.modules.leave.service.LeaveEventNotifier;
import com.hrmspro.modules.leave.service.LeaveService;
import com.hrmspro.modules.notification.domain.NotificationType;
import com.hrmspro.modules.notification.repository.NotificationRepository;
import com.hrmspro.modules.notification.service.NotificationService;
import com.hrmspro.modules.settings.domain.Holiday;
import com.hrmspro.modules.settings.domain.HolidayType;
import com.hrmspro.modules.settings.domain.OrganizationSetting;
import com.hrmspro.modules.settings.domain.UserPreference;
import com.hrmspro.modules.settings.repository.HolidayRepository;
import com.hrmspro.modules.settings.repository.OrganizationSettingRepository;
import com.hrmspro.modules.settings.repository.UserPreferenceRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import com.hrmspro.shared.security.JwtProperties;
import com.hrmspro.shared.security.JwtService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

class SettingsAndHolidayCrossModuleUnitTest {

    @Test
    void attendanceCheckInRespectsConfiguredHolidayAndBlocksWithConflict() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-08-15T04:00:00Z"), ZoneOffset.UTC);
        LocalDate holidayDate = LocalDate.of(2026, 8, 15);

        AttendanceRecordRepository attRepo = mock(AttendanceRecordRepository.class);
        AttendancePolicyRepository polRepo = mock(AttendancePolicyRepository.class);
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        HolidayRepository holidayRepo = mock(HolidayRepository.class);

        User u = makeActiveUser();
        Employee emp = makeActiveEmployee(u);
        AttendancePolicy policy = new AttendancePolicy();
        policy.setTimezone("Asia/Kolkata");
        policy.setWorkStartTime(LocalTime.of(9, 30));
        policy.setWorkEndTime(LocalTime.of(18, 30));
        policy.setGracePeriodMinutes(15);
        policy.setMinFullDayMinutes(480);
        policy.setMinHalfDayMinutes(240);

        Holiday holiday = new Holiday();
        holiday.setName("Independence Day");
        holiday.setHolidayDate(holidayDate);
        holiday.setHolidayType(HolidayType.NATIONAL);
        holiday.setActive(true);
        holiday.setArchived(false);

        when(empRepo.findWithDetailsByUser_Id(u.getId())).thenReturn(Optional.of(emp));
        when(polRepo.findByPolicyKey(AttendanceService.DEFAULT_POLICY_KEY)).thenReturn(Optional.of(policy));
        when(holidayRepo.findFirstByHolidayDateAndArchivedFalseAndActiveTrue(holidayDate))
            .thenReturn(Optional.of(holiday));

        AttendanceService service = new AttendanceService(
            attRepo, polRepo, empRepo, new AttendanceProperties(), mock(AttendanceMapper.class),
            mock(ApplicationEventPublisher.class), fixedClock
        );
        ReflectionTestUtils.setField(service, "holidayRepository", holidayRepo);

        assertThatThrownBy(() -> service.checkIn(new CheckInRequest(null), new AuthUserPrincipal(u)))
            .isInstanceOf(ApiException.class)
            .satisfies(ex -> {
                ApiException apiEx = (ApiException) ex;
                assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(apiEx.getMessage()).contains("Independence Day");
            });
    }

    @Test
    void leaveCalculationExcludesConfiguredActivePublicHolidays() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-08-10T04:00:00Z"), ZoneOffset.UTC);
        LocalDate start = LocalDate.of(2026, 8, 13);
        LocalDate end = LocalDate.of(2026, 8, 17);
        LocalDate holidayDate = LocalDate.of(2026, 8, 15);

        User u = makeActiveUser();
        Employee emp = makeActiveEmployee(u);
        LeaveType lt = new LeaveType();
        lt.setId(UUID.randomUUID());
        lt.setName("Annual Leave");
        lt.setDefaultAnnualAllowance(new BigDecimal("18.0"));
        lt.setActive(true);

        LeaveBalance balance = new LeaveBalance();
        balance.setEmployee(emp);
        balance.setLeaveType(lt);
        balance.setYear(2026);
        balance.setAllocatedDays(new BigDecimal("18.0"));
        balance.setUsedDays(BigDecimal.ZERO);
        balance.setPendingDays(BigDecimal.ZERO);
        balance.recalculateRemaining();

        LeaveTypeRepository ltRepo = mock(LeaveTypeRepository.class);
        LeaveRequestRepository lrRepo = mock(LeaveRequestRepository.class);
        LeaveBalanceRepository lbRepo = mock(LeaveBalanceRepository.class);
        EmployeeRepository empRepo = mock(EmployeeRepository.class);
        AttendancePolicyRepository polRepo = mock(AttendancePolicyRepository.class);
        HolidayRepository holidayRepo = mock(HolidayRepository.class);
        OrganizationSettingRepository orgRepo = mock(OrganizationSettingRepository.class);

        AttendancePolicy ap = new AttendancePolicy();
        ap.setTimezone("Asia/Kolkata");
        OrganizationSetting org = new OrganizationSetting();
        org.setExcludeHolidaysFromLeave(true);

        Holiday holiday = new Holiday();
        holiday.setHolidayDate(holidayDate);
        holiday.setOptionalHoliday(false);
        holiday.setActive(true);
        holiday.setArchived(false);

        when(empRepo.findWithDetailsByUser_Id(u.getId())).thenReturn(Optional.of(emp));
        when(ltRepo.findById(lt.getId())).thenReturn(Optional.of(lt));
        when(polRepo.findByPolicyKey(AttendanceService.DEFAULT_POLICY_KEY)).thenReturn(Optional.of(ap));
        when(orgRepo.findBySettingKey(OrganizationSetting.DEFAULT_KEY)).thenReturn(Optional.of(org));
        when(holidayRepo.findByHolidayDateBetweenAndArchivedFalseAndActiveTrueOrderByHolidayDateAsc(start, end))
            .thenReturn(List.of(holiday));
        when(lrRepo.existsOverlappingRequest(any(), any(), any(), any())).thenReturn(false);
        when(lbRepo.findWithLockByEmployee_IdAndLeaveType_IdAndYear(emp.getId(), lt.getId(), 2026))
            .thenReturn(Optional.of(balance));
        when(lrRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        LeaveProperties props = new LeaveProperties();
        props.setExcludeConfiguredWeeklyOffs(false);

        LeaveService service = new LeaveService(
            ltRepo, lrRepo, lbRepo, mock(LeaveBalanceAdjustmentRepository.class),
            empRepo, mock(AttendanceRecordRepository.class), polRepo,
            props, mock(LeaveMapper.class), mock(LeaveEventNotifier.class),
            mock(ApplicationEventPublisher.class), fixedClock
        );
        ReflectionTestUtils.setField(service, "holidayRepository", holidayRepo);
        ReflectionTestUtils.setField(service, "orgSettingRepository", orgRepo);

        service.applyLeave(new CreateLeaveRequest(lt.getId(), start, end, false, null, "Vacation"), new AuthUserPrincipal(u));

        ArgumentCaptor<LeaveRequest> captor = ArgumentCaptor.forClass(LeaveRequest.class);
        verify(lrRepo).save(captor.capture());
        // 5 calendar days (13..17) minus 1 configured holiday (15) = 4.0 days!
        assertThat(captor.getValue().getTotalDays()).isEqualByComparingTo("4.0");
    }

    @Test
    void notificationServiceRespectsUserPreferencesAndJwtInvalidatesOnTokenVersionBump() {
        User u = makeActiveUser();

        NotificationRepository notifRepo = mock(NotificationRepository.class);
        UserPreferenceRepository prefRepo = mock(UserPreferenceRepository.class);
        UserPreference pref = new UserPreference();
        pref.setUser(u);
        pref.setNotifyLeaveEvents(false);
        pref.setNotifyHelpdeskEvents(true);

        when(prefRepo.findByUser_Id(u.getId())).thenReturn(Optional.of(pref));

        NotificationService notifService = new NotificationService(notifRepo, Clock.systemUTC());
        ReflectionTestUtils.setField(notifService, "userPreferenceRepository", prefRepo);

        notifService.createNotificationIfAbsent(u, "Leave Approved", "Approved", NotificationType.LEAVE_APPROVED, "LEAVE", UUID.randomUUID(), "/leave", "k1");
        verify(notifRepo, never()).save(any());

        notifService.createNotificationIfAbsent(u, "Ticket Assigned", "Assigned", NotificationType.HELPDESK_TICKET_ASSIGNED, "TICKET", UUID.randomUUID(), "/helpdesk", "k2");
        verify(notifRepo).save(any());

        JwtProperties jwtProps = new JwtProperties();
        jwtProps.setIssuer("hrms-pro-test");
        jwtProps.setSecret("isolated-test-signing-key-at-least-32-bytes");
        jwtProps.setAccessTokenTtl(Duration.ofMinutes(15));
        JwtService jwtService = new JwtService(jwtProps, new MockEnvironment());

        String oldToken = jwtService.generateAccessToken(u);
        assertThat(jwtService.isValid(oldToken, new AuthUserPrincipal(u))).isTrue();

        u.incrementTokenVersion();
        assertThat(jwtService.isValid(oldToken, new AuthUserPrincipal(u))).isFalse();
    }

    private User makeActiveUser() {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setEmail("dev@hrmspro.com");
        u.setFirstName("Dev");
        u.setLastName("Khanna");
        u.setRole(Role.EMPLOYEE);
        u.setStatus(AccountStatus.ACTIVE);
        return u;
    }

    private Employee makeActiveEmployee(User u) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setEmployeeCode("EMP-0004");
        e.setUser(u);
        e.setEmploymentStatus(EmploymentStatus.ACTIVE);
        return e;
    }
}
