package com.hrmspro.modules.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.service.AttendanceService;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.auth.service.TokenHashService;
import com.hrmspro.modules.dashboard.domain.ActivityEvent;
import com.hrmspro.modules.dashboard.repository.ActivityEventRepository;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.notification.controller.NotificationController;
import com.hrmspro.modules.notification.domain.Notification;
import com.hrmspro.modules.notification.domain.NotificationType;
import com.hrmspro.modules.notification.repository.NotificationRepository;
import com.hrmspro.modules.notification.service.HrmsDomainEventListener;
import com.hrmspro.modules.notification.service.NotificationService;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.AttendanceCorrectedEvent;
import com.hrmspro.shared.events.DepartmentUpdatedEvent;
import com.hrmspro.shared.events.EmployeeCreatedEvent;
import com.hrmspro.shared.events.EmployeeStatusChangedEvent;
import com.hrmspro.shared.events.LeaveLifecycleEvent;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.CustomUserDetailsService;
import com.hrmspro.shared.security.JwtService;
import com.hrmspro.shared.security.RestAccessDeniedHandler;
import com.hrmspro.shared.security.RestAuthenticationEntryPoint;
import com.hrmspro.shared.security.SecurityConfig;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {NotificationController.class})
@ActiveProfiles("test")
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    NotificationService.class,
    HrmsDomainEventListener.class,
    NotificationModuleIntegrationTest.FixedClockConfig.class,
    RefreshTokenService.class,
    TokenHashService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class NotificationModuleIntegrationTest {

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-04T06:00:00Z"), ZoneId.of("UTC"));
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private HrmsDomainEventListener eventListener;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @MockBean
    private NotificationRepository notificationRepository;

    @MockBean
    private ActivityEventRepository activityEventRepository;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private EmployeeRepository employeeRepository;

    @MockBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockBean
    private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, User> usersById = new ConcurrentHashMap<>();
    private final Map<UUID, Employee> employeesById = new ConcurrentHashMap<>();
    private final Map<UUID, Notification> notificationsById = new ConcurrentHashMap<>();
    private final Map<UUID, ActivityEvent> activitiesById = new ConcurrentHashMap<>();

    private User hrUser;
    private User managerUser;
    private User empUser;
    private Employee empRecord;

    @BeforeEach
    void setUp() {
        usersById.clear();
        employeesById.clear();
        notificationsById.clear();
        activitiesById.clear();

        hrUser = createUser("Kabir", "Mehta", "hr@test.local", Role.HR_ADMIN);
        managerUser = createUser("Ananya", "Rao", "mgr@test.local", Role.SENIOR_MANAGER);
        empUser = createUser("Neha", "Verma", "emp@test.local", Role.EMPLOYEE);

        Department engDept = new Department();
        engDept.setId(UUID.randomUUID());
        engDept.setDepartmentName("Engineering");
        engDept.setDepartmentCode("ENG");
        engDept.setStatus(DepartmentStatus.ACTIVE);
        engDept.setDepartmentHead(managerUser);

        empRecord = new Employee();
        empRecord.setId(UUID.randomUUID());
        empRecord.setUser(empUser);
        empRecord.setEmployeeCode("EMP-0010");
        empRecord.setFirstName("Neha");
        empRecord.setLastName("Verma");
        empRecord.setDepartment(engDept);
        empRecord.setEmploymentStatus(EmploymentStatus.ACTIVE);
        employeesById.put(empRecord.getId(), empRecord);

        when(userRepository.findById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(usersById.get(inv.getArgument(0, UUID.class)))
        );
        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            return usersById.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        });
        when(userRepository.findByRoleInAndStatus(any(), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            List<Role> roles = (List<Role>) inv.getArgument(0);
            AccountStatus st = inv.getArgument(1, AccountStatus.class);
            return usersById.values().stream()
                .filter(u -> roles.contains(u.getRole()) && u.getStatus() == st)
                .toList();
        });

        when(employeeRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(employeesById.get(inv.getArgument(0, UUID.class)))
        );

        when(notificationRepository.findWithRecipientById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(notificationsById.get(inv.getArgument(0, UUID.class)))
        );
        when(notificationRepository.existsByRecipientUser_IdAndDeduplicationKey(any(UUID.class), anyString()))
            .thenAnswer(inv -> {
                UUID uid = inv.getArgument(0, UUID.class);
                String key = inv.getArgument(1, String.class);
                return notificationsById.values().stream()
                    .anyMatch(n -> n.getRecipientUser().getId().equals(uid) && key.equals(n.getDeduplicationKey()));
            });
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0, Notification.class);
            if (n.getId() == null) {
                n.setId(UUID.randomUUID());
            }
            notificationsById.put(n.getId(), n);
            return n;
        });
        when(notificationRepository.countByRecipientUser_IdAndReadFalse(any(UUID.class))).thenAnswer(inv -> {
            UUID uid = inv.getArgument(0, UUID.class);
            return notificationsById.values().stream()
                .filter(n -> n.getRecipientUser().getId().equals(uid) && !n.isRead())
                .count();
        });
        when(notificationRepository.findByRecipientUser_IdOrderByCreatedAtDesc(any(UUID.class), any(Pageable.class)))
            .thenAnswer(inv -> pageForUser(inv.getArgument(0), null, inv.getArgument(1)));
        when(notificationRepository.findByRecipientUser_IdAndReadOrderByCreatedAtDesc(
            any(UUID.class), any(Boolean.class), any(Pageable.class)))
            .thenAnswer(inv -> pageForUser(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2)));
        when(notificationRepository.markAllAsRead(any(UUID.class), any(OffsetDateTime.class))).thenAnswer(inv -> {
            UUID uid = inv.getArgument(0, UUID.class);
            OffsetDateTime readAt = inv.getArgument(1, OffsetDateTime.class);
            int updated = 0;
            for (Notification n : notificationsById.values()) {
                if (n.getRecipientUser().getId().equals(uid) && !n.isRead()) {
                    n.setRead(true);
                    n.setReadAt(readAt);
                    updated++;
                }
            }
            return updated;
        });
        doAnswer(inv -> {
            Notification n = inv.getArgument(0, Notification.class);
            notificationsById.remove(n.getId());
            return null;
        }).when(notificationRepository).delete(any(Notification.class));

        when(activityEventRepository.existsByDeduplicationKey(anyString())).thenAnswer(inv -> {
            String k = inv.getArgument(0, String.class);
            return activitiesById.values().stream().anyMatch(a -> k.equals(a.getDeduplicationKey()));
        });
        when(activityEventRepository.save(any(ActivityEvent.class))).thenAnswer(inv -> {
            ActivityEvent a = inv.getArgument(0, ActivityEvent.class);
            if (a.getId() == null) {
                a.setId(UUID.randomUUID());
            }
            activitiesById.put(a.getId(), a);
            return a;
        });
    }

    @Test
    void notificationLifecycleOwnershipUnreadReadDeleteAndUnauthenticatedChecks() throws Exception {
        // 401 unauthenticated
        mockMvc.perform(get("/api/v1/notifications")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/notifications/unread-count")).andExpect(status().isUnauthorized());

        notificationService.createNotificationIfAbsent(
            empUser,
            "Welcome",
            "Profile active.",
            NotificationType.SYSTEM,
            "EMPLOYEE",
            empRecord.getId(),
            "/my-profile",
            "welcome-1"
        );
        notificationService.createNotificationIfAbsent(
            empUser,
            "Leave approved",
            "Your leave was approved.",
            NotificationType.LEAVE_APPROVED,
            "LEAVE",
            UUID.randomUUID(),
            "/leave",
            "leave-app-1"
        );
        // Duplicate deduplication key for same user must NOT create a third notification
        notificationService.createNotificationIfAbsent(
            empUser,
            "Leave approved",
            "Duplicate delivery",
            NotificationType.LEAVE_APPROVED,
            "LEAVE",
            UUID.randomUUID(),
            "/leave",
            "leave-app-1"
        );

        String empToken = jwtService.generateAccessToken(empUser);
        String hrToken = jwtService.generateAccessToken(hrUser);

        mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.unreadCount").value(2));

        mockMvc.perform(get("/api/v1/notifications").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(2)));

        UUID firstId = notificationsById.values().stream().findFirst().orElseThrow().getId();

        // HR Admin CANNOT mark or delete Employee's private notification -> 403 Forbidden
        mockMvc.perform(patch("/api/v1/notifications/" + firstId + "/read")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/notifications/" + firstId)
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isForbidden());

        // Employee marks one read -> unread count drops to 1
        mockMvc.perform(patch("/api/v1/notifications/" + firstId + "/read")
                .header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.read").value(true));

        mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.unreadCount").value(1));

        mockMvc.perform(get("/api/v1/notifications?unreadOnly=true").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(1)));

        // Mark all as read -> unread count drops to 0
        mockMvc.perform(patch("/api/v1/notifications/read-all")
                .header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.unreadCount").value(0));

        // Delete own notification -> 204
        mockMvc.perform(delete("/api/v1/notifications/" + firstId)
                .header("Authorization", "Bearer " + empToken))
            .andExpect(status().isNoContent());

        assertThat(notificationsById).hasSize(1);
    }

    @Test
    void domainEventsCreateTargetedNotificationsDeduplicationAndAvoidFailedOps() {
        UUID leaveId = UUID.randomUUID();
        LocalDate d = LocalDate.of(2026, 12, 15);

        // 1. Leave submitted -> notifies manager (not HR since manager is active)
        eventListener.onLeaveLifecycle(new LeaveLifecycleEvent(
            leaveId,
            empRecord.getId(),
            empUser.getId(),
            "EMP-0010",
            "Neha Verma",
            managerUser.getId(),
            managerUser.getId(),
            "Casual Leave",
            d,
            d,
            LeaveLifecycleEvent.Action.REQUESTED,
            empUser.getId(),
            "Neha Verma",
            leaveId + ":REQUESTED"
        ));

        // Duplicate replay of same event key does not duplicate notification
        eventListener.onLeaveLifecycle(new LeaveLifecycleEvent(
            leaveId,
            empRecord.getId(),
            empUser.getId(),
            "EMP-0010",
            "Neha Verma",
            managerUser.getId(),
            managerUser.getId(),
            "Casual Leave",
            d,
            d,
            LeaveLifecycleEvent.Action.REQUESTED,
            empUser.getId(),
            "Neha Verma",
            leaveId + ":REQUESTED"
        ));

        assertThat(notificationsById.values().stream()
            .filter(n -> n.getRecipientUser().getId().equals(managerUser.getId())
                && n.getNotificationType() == NotificationType.LEAVE_REQUESTED))
            .hasSize(1)
            .allMatch(n -> "/leave-approval".equals(n.getActionUrl()));

        // 2. Leave approved -> notifies employee
        eventListener.onLeaveLifecycle(new LeaveLifecycleEvent(
            leaveId, empRecord.getId(), empUser.getId(), "EMP-0010", "Neha Verma",
            managerUser.getId(), managerUser.getId(), "Casual Leave", d, d,
            LeaveLifecycleEvent.Action.APPROVED, managerUser.getId(), "Ananya Rao", leaveId + ":APPROVED"
        ));

        // 3. Leave rejected -> notifies employee
        UUID leaveId2 = UUID.randomUUID();
        eventListener.onLeaveLifecycle(new LeaveLifecycleEvent(
            leaveId2, empRecord.getId(), empUser.getId(), "EMP-0010", "Neha Verma",
            managerUser.getId(), managerUser.getId(), "Sick Leave", d, d,
            LeaveLifecycleEvent.Action.REJECTED, hrUser.getId(), "Kabir Mehta", leaveId2 + ":REJECTED"
        ));

        // 4. Attendance corrected -> notifies employee
        eventListener.onAttendanceCorrected(new AttendanceCorrectedEvent(
            UUID.randomUUID(), empRecord.getId(), empUser.getId(), "EMP-0010", "Neha Verma",
            LocalDate.of(2026, 12, 3), "PRESENT", hrUser.getId(), "Kabir Mehta", "att-corr-1"
        ));

        // 5. Employee created -> notifies HR admin; status change & department head update
        eventListener.onEmployeeCreated(new EmployeeCreatedEvent(
            empRecord.getId(), "EMP-0010", "Neha Verma", "Engineering", empUser.getId(),
            null, "System", "emp-c-1"
        ));
        eventListener.onEmployeeStatusChanged(new EmployeeStatusChangedEvent(
            empRecord.getId(), "EMP-0010", "Neha Verma", empUser.getId(), "ACTIVE", "ON_LEAVE",
            hrUser.getId(), "Kabir Mehta", "emp-st-1"
        ));
        eventListener.onDepartmentUpdated(new DepartmentUpdatedEvent(
            UUID.randomUUID(), "Engineering", "ENG", false, true, managerUser.getId(), null,
            hrUser.getId(), "Kabir Mehta", "dept-h-1"
        ));

        assertThat(notificationsById.values().stream()
            .filter(n -> n.getRecipientUser().getId().equals(empUser.getId()))
            .map(Notification::getNotificationType))
            .contains(
                NotificationType.LEAVE_APPROVED,
                NotificationType.LEAVE_REJECTED,
                NotificationType.ATTENDANCE_CORRECTED,
                NotificationType.EMPLOYEE_STATUS_CHANGED
            );

        assertThat(activitiesById).hasSize(7);
    }

    @Test
    void failedServiceOperationNeverEmitsNotification() {
        // Verify rejected invalid actionUrl throws ApiException cleanly without persisting
        try {
            notificationService.createNotificationIfAbsent(
                empUser, "Bad", "Bad route", NotificationType.SYSTEM,
                "SYSTEM", UUID.randomUUID(), "https://evil.example", "bad-1"
            );
        } catch (ApiException expected) {
            assertThat(expected.getStatus().value()).isEqualTo(400);
        }
        assertThat(notificationsById).isEmpty();
    }

    private org.springframework.data.domain.Page<Notification> pageForUser(
        UUID userId,
        Boolean readFilter,
        Pageable pageable
    ) {
        List<Notification> matched = notificationsById.values().stream()
            .filter(n -> n.getRecipientUser().getId().equals(userId))
            .filter(n -> readFilter == null || n.isRead() == readFilter)
            .sorted(Comparator.comparing(Notification::getCreatedAt).reversed())
            .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), matched.size());
        List<Notification> slice = start >= matched.size() ? List.of() : matched.subList(start, end);
        return new PageImpl<>(slice, pageable, matched.size());
    }

    private User createUser(String first, String last, String email, Role role) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setFirstName(first);
        u.setLastName(last);
        u.setEmail(email);
        u.setRole(role);
        u.setDepartment("Engineering");
        u.setDesignation("Staff");
        u.setEmployeeId("EMP-" + first.toUpperCase());
        u.setStatus(AccountStatus.ACTIVE);
        u.setPasswordHash("hashed");
        usersById.put(u.getId(), u);
        return u;
    }
}
