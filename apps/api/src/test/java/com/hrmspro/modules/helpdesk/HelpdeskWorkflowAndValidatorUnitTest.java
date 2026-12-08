package com.hrmspro.modules.helpdesk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.helpdesk.config.HelpdeskProperties;
import com.hrmspro.modules.helpdesk.domain.ConfidentialityLevel;
import com.hrmspro.modules.helpdesk.domain.HelpdeskTicket;
import com.hrmspro.modules.helpdesk.domain.TicketCategory;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import com.hrmspro.modules.helpdesk.dto.TicketResponse;
import com.hrmspro.modules.helpdesk.repository.HelpdeskTicketRepository;
import com.hrmspro.modules.helpdesk.repository.TicketEscalationRepository;
import com.hrmspro.modules.helpdesk.repository.TicketHistoryRepository;
import com.hrmspro.modules.helpdesk.service.HelpdeskEscalationSchedulerService;
import com.hrmspro.modules.helpdesk.service.HelpdeskMapper;
import com.hrmspro.modules.helpdesk.service.HelpdeskSanitizerAndWorkflowValidator;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.exception.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

class HelpdeskWorkflowAndValidatorUnitTest {

    private final HelpdeskSanitizerAndWorkflowValidator validator = new HelpdeskSanitizerAndWorkflowValidator();
    private final HelpdeskMapper mapper = new HelpdeskMapper();

    @Test
    void validatesTicketWorkflowTransitionsAndRejectsInvalidOnes() {
        validator.validateTransition(TicketStatus.OPEN, TicketStatus.ASSIGNED);
        validator.validateTransition(TicketStatus.OPEN, TicketStatus.CANCELLED);
        validator.validateTransition(TicketStatus.ASSIGNED, TicketStatus.WAITING_FOR_EMPLOYEE);
        validator.validateTransition(TicketStatus.WAITING_FOR_EMPLOYEE, TicketStatus.IN_PROGRESS);
        validator.validateTransition(TicketStatus.RESOLVED, TicketStatus.REOPENED);
        validator.validateTransition(TicketStatus.RESOLVED, TicketStatus.CLOSED);

        assertThatThrownBy(() -> validator.validateTransition(TicketStatus.OPEN, TicketStatus.OPEN))
            .isInstanceOf(ApiException.class)
            .extracting(e -> ((ApiException) e).getStatus())
            .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThatThrownBy(() -> validator.validateTransition(TicketStatus.CLOSED, TicketStatus.REOPENED))
            .isInstanceOf(ApiException.class)
            .extracting(e -> ((ApiException) e).getStatus())
            .isEqualTo(HttpStatus.CONFLICT);

        assertThatThrownBy(() -> validator.validateTransition(TicketStatus.CANCELLED, TicketStatus.IN_PROGRESS))
            .isInstanceOf(ApiException.class)
            .extracting(e -> ((ApiException) e).getStatus())
            .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void sanitizesStoredXssPayloadsWhilePreservingPlainText() {
        String dirty = "Payroll mismatch <script>alert(1)</script> on <b>May payslip</b> javascript:evil()";
        String cleaned = validator.sanitizePlainText(dirty);

        assertThat(cleaned).doesNotContain("<script>", "<b>", "javascript:");
        assertThat(cleaned).contains("Payroll mismatch", "May payslip");
    }

    @Test
    void mapperSuspendsSlaCountdownWhileWaitingAndAccountsForPausedSeconds() {
        OffsetDateTime base = OffsetDateTime.of(2026, 5, 1, 9, 0, 0, 0, ZoneOffset.UTC);

        TicketCategory cat = new TicketCategory();
        cat.setId(UUID.randomUUID());
        cat.setCode("IT_ACCESS");
        cat.setName("IT Access");
        cat.setConfidentialityLevel(ConfidentialityLevel.STANDARD);

        Department dept = new Department();
        dept.setDepartmentName("Engineering");
        Employee req = new Employee();
        req.setId(UUID.randomUUID());
        req.setEmployeeCode("EMP-0004");
        req.setFirstName("Dev");
        req.setLastName("Khanna");
        req.setDepartment(dept);
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setFirstName("Dev");
        u.setLastName("Khanna");

        HelpdeskTicket ticket = new HelpdeskTicket();
        ticket.setId(UUID.randomUUID());
        ticket.setTicketNumber("HD-2026-000001");
        ticket.setSubject("VPN issue");
        ticket.setDescription("Cannot login");
        ticket.setCategory(cat);
        ticket.setPriority(TicketPriority.HIGH);
        ticket.setStatus(TicketStatus.WAITING_FOR_EMPLOYEE);
        ticket.setRequester(req);
        ticket.setCreatedByUser(u);
        ticket.setFirstResponseDueAt(base.plusHours(2));
        ticket.setFirstRespondedAt(base.plusMinutes(20));
        ticket.setResolutionDueAt(base.plusHours(8));
        ticket.setSlaPauseOnWaiting(true);
        ticket.setWaitingStartedAt(base.plusHours(3));
        ticket.setTotalPausedSeconds(0L);
        ticket.setCreatedAt(base);
        ticket.setUpdatedAt(base);

        // Even 20 hours later while STILL WAITING_FOR_EMPLOYEE, remaining pauses at base+3h -> 5 hours (300m) left!
        TicketResponse res = mapper.toTicketResponse(ticket, base.plusHours(20));
        assertThat(res.slaPaused()).isTrue();
        assertThat(res.resolutionOverdueNow()).isFalse();
        assertThat(res.resolutionRemainingMinutes()).isEqualTo(300L);
    }

    @Test
    void schedulerDetectsBreachesAndDeduplicatesEscalations() {
        OffsetDateTime now = OffsetDateTime.of(2026, 5, 2, 12, 0, 0, 0, ZoneOffset.UTC);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-05-02T12:00:00Z"), ZoneOffset.UTC);

        HelpdeskTicketRepository ticketRepo = mock(HelpdeskTicketRepository.class);
        TicketEscalationRepository escRepo = mock(TicketEscalationRepository.class);
        TicketHistoryRepository histRepo = mock(TicketHistoryRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        HelpdeskProperties props = new HelpdeskProperties();
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);

        HelpdeskTicket overdue = new HelpdeskTicket();
        overdue.setId(UUID.randomUUID());
        overdue.setTicketNumber("HD-2026-000009");
        overdue.setSubject("Urgent VPN outage");
        overdue.setStatus(TicketStatus.OPEN);
        overdue.setPriority(TicketPriority.URGENT);
        overdue.setConfidentialityLevel(ConfidentialityLevel.STANDARD);
        overdue.setFirstResponseDueAt(now.minusMinutes(30));
        overdue.setResolutionDueAt(now.minusMinutes(10));
        overdue.setSlaEscalationEnabled(true);

        User superAdmin = new User();
        superAdmin.setId(UUID.randomUUID());
        superAdmin.setRole(Role.SUPER_ADMIN);

        List<String> createdKeys = new CopyOnWriteArrayList<>();

        when(ticketRepo.findByStatusIn(any(Collection.class))).thenReturn(List.of(overdue));
        when(ticketRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepo.findByRoleInAndStatus(anyCollection(), any(AccountStatus.class)))
            .thenReturn(List.of(superAdmin));
        when(escRepo.existsByTicket_IdAndEscalationKindAndEscalationLevel(any(), anyString(), anyInt()))
            .thenAnswer(inv -> createdKeys.contains(inv.getArgument(1) + ":" + inv.getArgument(2)));
        when(escRepo.saveAndFlush(any())).thenAnswer(inv -> {
            var esc = (com.hrmspro.modules.helpdesk.domain.TicketEscalation) inv.getArgument(0);
            createdKeys.add(esc.getEscalationKind() + ":" + esc.getEscalationLevel());
            return esc;
        });

        HelpdeskEscalationSchedulerService service = new HelpdeskEscalationSchedulerService(
            ticketRepo, escRepo, histRepo, userRepo, props, publisher, fixedClock
        );

        var firstRun = service.processSlaAndEscalations(now);
        assertThat(firstRun.slaBreachesDetected()).isEqualTo(2);
        assertThat(firstRun.escalationsTriggered()).isEqualTo(2);
        assertThat(overdue.isFirstResponseBreached()).isTrue();
        assertThat(overdue.isResolutionBreached()).isTrue();
        assertThat(overdue.getEscalationLevel()).isEqualTo(2);

        // Second sweep must not duplicate escalations
        var secondRun = service.processSlaAndEscalations(now.plusMinutes(5));
        assertThat(secondRun.slaBreachesDetected()).isZero();
        assertThat(secondRun.escalationsTriggered()).isZero();
    }
}
