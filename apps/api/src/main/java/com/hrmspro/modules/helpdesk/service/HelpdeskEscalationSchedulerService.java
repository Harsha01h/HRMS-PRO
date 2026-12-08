package com.hrmspro.modules.helpdesk.service;

import com.hrmspro.modules.helpdesk.config.HelpdeskProperties;
import com.hrmspro.modules.helpdesk.domain.ConfidentialityLevel;
import com.hrmspro.modules.helpdesk.domain.EscalationStatus;
import com.hrmspro.modules.helpdesk.domain.HelpdeskTicket;
import com.hrmspro.modules.helpdesk.domain.TicketEscalation;
import com.hrmspro.modules.helpdesk.domain.TicketHistory;
import com.hrmspro.modules.helpdesk.domain.TicketHistoryAction;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import com.hrmspro.modules.helpdesk.repository.HelpdeskTicketRepository;
import com.hrmspro.modules.helpdesk.repository.TicketEscalationRepository;
import com.hrmspro.modules.helpdesk.repository.TicketHistoryRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.HelpdeskLifecycleEvent;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HelpdeskEscalationSchedulerService {

    private static final EnumSet<TicketStatus> ACTIVE_STATUSES = EnumSet.of(
        TicketStatus.OPEN,
        TicketStatus.ASSIGNED,
        TicketStatus.IN_PROGRESS,
        TicketStatus.REOPENED
    );

    private final HelpdeskTicketRepository ticketRepository;
    private final TicketEscalationRepository escalationRepository;
    private final TicketHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final HelpdeskProperties properties;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public HelpdeskEscalationSchedulerService(
        HelpdeskTicketRepository ticketRepository,
        TicketEscalationRepository escalationRepository,
        TicketHistoryRepository historyRepository,
        UserRepository userRepository,
        HelpdeskProperties properties,
        ApplicationEventPublisher eventPublisher,
        Clock clock
    ) {
        this.ticketRepository = ticketRepository;
        this.escalationRepository = escalationRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
        this.properties = properties;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Scheduled(fixedDelay = 300_000L)
    @Transactional
    public void scheduledSlaAndEscalationSweep() {
        processSlaAndEscalations(OffsetDateTime.now(clock));
    }

    @Transactional
    public EscalationSweepSummary processSlaAndEscalations(OffsetDateTime referenceNow) {
        int slaBreachesDetected = 0;
        int escalationsTriggered = 0;
        int approachingAlerts = 0;
        int autoClosedCount = 0;

        int approachingMinutes = Math.max(5, properties.getApproachingSlaMinutesThreshold());
        OffsetDateTime approachingCutoff = referenceNow.plusMinutes(approachingMinutes);

        // Process active (non-waiting, non-resolved/closed/cancelled) tickets
        List<HelpdeskTicket> activeTickets = ticketRepository.findByStatusIn(ACTIVE_STATUSES);

        for (HelpdeskTicket ticket : activeTickets) {
            boolean dirty = false;

            if (ticket.getFirstRespondedAt() == null) {
                if (referenceNow.isAfter(ticket.getFirstResponseDueAt())) {
                    if (!ticket.isFirstResponseBreached()) {
                        ticket.setFirstResponseBreached(true);
                        dirty = true;
                        slaBreachesDetected++;
                    }
                    if (ticket.isSlaEscalationEnabled() && createEscalationIfAbsent(ticket, "FIRST_RESPONSE_BREACH", 1, "First response SLA deadline breached", referenceNow, HelpdeskLifecycleEvent.Kind.SLA_BREACHED)) {
                        escalationsTriggered++;
                        if (ticket.getEscalationLevel() < 1) {
                            ticket.setEscalationLevel(1);
                            dirty = true;
                        }
                    }
                } else if (!approachingCutoff.isBefore(ticket.getFirstResponseDueAt()) && ticket.isSlaEscalationEnabled()) {
                    if (createEscalationIfAbsent(ticket, "APPROACHING_FIRST_RESPONSE", 0, "First response deadline approaching", referenceNow, HelpdeskLifecycleEvent.Kind.SLA_APPROACHING)) {
                        approachingAlerts++;
                    }
                }
            }

            if (referenceNow.isAfter(ticket.getResolutionDueAt())) {
                if (!ticket.isResolutionBreached()) {
                    ticket.setResolutionBreached(true);
                    dirty = true;
                    slaBreachesDetected++;
                }
                if (ticket.isSlaEscalationEnabled() && createEscalationIfAbsent(ticket, "RESOLUTION_BREACH", 2, "Resolution SLA deadline breached", referenceNow, HelpdeskLifecycleEvent.Kind.TICKET_ESCALATED)) {
                    escalationsTriggered++;
                    if (ticket.getEscalationLevel() < 2) {
                        ticket.setEscalationLevel(2);
                        dirty = true;
                    }
                }
            } else if (!approachingCutoff.isBefore(ticket.getResolutionDueAt()) && ticket.isSlaEscalationEnabled()) {
                if (createEscalationIfAbsent(ticket, "APPROACHING_RESOLUTION", 0, "Resolution SLA deadline approaching", referenceNow, HelpdeskLifecycleEvent.Kind.SLA_APPROACHING)) {
                    approachingAlerts++;
                }
            }

            if (dirty) {
                ticketRepository.save(ticket);
            }
        }

        // Optional policy-driven auto-close after resolution ONLY when explicitly enabled (> 0)
        int autoCloseDays = properties.getAutoCloseDaysAfterResolution();
        if (autoCloseDays > 0) {
            List<HelpdeskTicket> resolved = ticketRepository.findByStatusIn(List.of(TicketStatus.RESOLVED));
            for (HelpdeskTicket t : resolved) {
                if (t.getResolvedAt() != null && referenceNow.isAfter(t.getResolvedAt().plusDays(autoCloseDays))) {
                    t.setStatus(TicketStatus.CLOSED);
                    t.setClosedAt(referenceNow);
                    HelpdeskTicket saved = ticketRepository.save(t);
                    recordSystemHistory(saved, TicketHistoryAction.CLOSED, TicketStatus.RESOLVED.name(), TicketStatus.CLOSED.name(),
                        "Automatically closed after " + autoCloseDays + " day(s) per helpdesk policy", referenceNow);
                    autoClosedCount++;
                }
            }
        }

        return new EscalationSweepSummary(slaBreachesDetected, escalationsTriggered, approachingAlerts, autoClosedCount);
    }

    private boolean createEscalationIfAbsent(
        HelpdeskTicket ticket,
        String kind,
        int level,
        String reason,
        OffsetDateTime now,
        HelpdeskLifecycleEvent.Kind eventKind
    ) {
        if (escalationRepository.existsByTicket_IdAndEscalationKindAndEscalationLevel(ticket.getId(), kind, level)) {
            return false;
        }
        User leadOrAdmin = resolveEscalationTargetUser(ticket);

        TicketEscalation esc = new TicketEscalation();
        esc.setTicket(ticket);
        esc.setEscalationKind(kind);
        esc.setEscalationLevel(level);
        esc.setEscalationReason(reason);
        esc.setEscalatedTo(leadOrAdmin);
        esc.setEscalatedAt(now);
        esc.setStatus(EscalationStatus.ACTIVE);

        try {
            escalationRepository.saveAndFlush(esc);
        } catch (DataIntegrityViolationException ex) {
            return false;
        }

        if (level > 0) {
            recordSystemHistory(ticket, TicketHistoryAction.ESCALATED, "Level " + ticket.getEscalationLevel(), "Level " + Math.max(ticket.getEscalationLevel(), level), reason, now);
        }

        Set<UUID> recipients = new LinkedHashSet<>();
        if (ticket.getAssignedTo() != null && ticket.getAssignedTo().getUser() != null) {
            recipients.add(ticket.getAssignedTo().getUser().getId());
        }
        if (leadOrAdmin != null) {
            recipients.add(leadOrAdmin.getId());
        }
        boolean confidential = ticket.getConfidentialityLevel() == ConfidentialityLevel.CONFIDENTIAL_PAYROLL
            || ticket.getConfidentialityLevel() == ConfidentialityLevel.RESTRICTED_HR;
        for (User admin : userRepository.findByRoleInAndStatus(
            confidential ? List.of(Role.SUPER_ADMIN) : List.of(Role.SUPER_ADMIN, Role.HR_ADMIN),
            AccountStatus.ACTIVE
        )) {
            recipients.add(admin.getId());
        }

        if (!recipients.isEmpty()) {
            eventPublisher.publishEvent(new HelpdeskLifecycleEvent(
                eventKind,
                ticket.getId(),
                ticket.getTicketNumber(),
                confidential ? "Confidential ticket SLA alert" : ticket.getSubject(),
                reason,
                confidential,
                null,
                null,
                new ArrayList<>(recipients),
                kind + ":" + level
            ));
        }

        return true;
    }

    private User resolveEscalationTargetUser(HelpdeskTicket ticket) {
        if (ticket.getAssignedGroup() != null
            && ticket.getAssignedGroup().getGroupLead() != null
            && ticket.getAssignedGroup().getGroupLead().getUser() != null) {
            return ticket.getAssignedGroup().getGroupLead().getUser();
        }
        return userRepository.findByRoleInAndStatus(List.of(Role.SUPER_ADMIN), AccountStatus.ACTIVE).stream()
            .findFirst()
            .orElse(null);
    }

    private void recordSystemHistory(HelpdeskTicket ticket, TicketHistoryAction action, String prev, String next, String reason, OffsetDateTime now) {
        TicketHistory h = new TicketHistory();
        h.setTicket(ticket);
        h.setAction(action);
        h.setPreviousValue(prev);
        h.setNewValue(next);
        h.setPerformedBy(null);
        h.setReason(reason);
        h.setPerformedAt(now);
        historyRepository.save(h);
    }

    public record EscalationSweepSummary(
        int slaBreachesDetected,
        int escalationsTriggered,
        int approachingAlerts,
        int autoClosedCount
    ) {
    }
}
