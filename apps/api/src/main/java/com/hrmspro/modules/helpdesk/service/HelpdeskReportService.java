package com.hrmspro.modules.helpdesk.service;

import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.helpdesk.domain.ConfidentialityLevel;
import com.hrmspro.modules.helpdesk.domain.HelpdeskTicket;
import com.hrmspro.modules.helpdesk.domain.TicketFeedback;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import com.hrmspro.modules.helpdesk.dto.HelpdeskReportResponses;
import com.hrmspro.modules.helpdesk.dto.HelpdeskSummaryResponse;
import com.hrmspro.modules.helpdesk.dto.TicketFeedbackResponse;
import com.hrmspro.modules.helpdesk.repository.HelpdeskTicketRepository;
import com.hrmspro.modules.helpdesk.repository.TicketFeedbackRepository;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class HelpdeskReportService {

    private static final String SLA_DEFINITION =
        "SLA targets measure elapsed calendar minutes (ELAPSED_24X7) adjusted for paused WAITING_FOR_EMPLOYEE windows; unresolved active tickets are separated from resolved compliance counts, and tickets missing required response/resolution timestamps are excluded from duration averages.";

    private static final EnumSet<TicketStatus> RESOLVED_OR_CLOSED = EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CLOSED);
    private static final EnumSet<TicketStatus> ACTIVE_OPEN = EnumSet.of(
        TicketStatus.OPEN,
        TicketStatus.ASSIGNED,
        TicketStatus.IN_PROGRESS,
        TicketStatus.WAITING_FOR_EMPLOYEE,
        TicketStatus.REOPENED
    );

    private final HelpdeskTicketRepository ticketRepository;
    private final TicketFeedbackRepository feedbackRepository;
    private final HelpdeskAccessService accessService;
    private final HelpdeskMapper mapper;
    private final Clock clock;

    public HelpdeskReportService(
        HelpdeskTicketRepository ticketRepository,
        TicketFeedbackRepository feedbackRepository,
        HelpdeskAccessService accessService,
        HelpdeskMapper mapper,
        Clock clock
    ) {
        this.ticketRepository = ticketRepository;
        this.feedbackRepository = feedbackRepository;
        this.accessService = accessService;
        this.mapper = mapper;
        this.clock = clock;
    }

    public HelpdeskSummaryResponse getSummary(AuthUserPrincipal principal) {
        List<HelpdeskTicket> scoped = loadAuthorizedTickets(null, null, principal, false);
        OffsetDateTime now = OffsetDateTime.now(clock);

        long open = scoped.stream().filter(t -> t.getStatus() == TicketStatus.OPEN || t.getStatus() == TicketStatus.REOPENED).count();
        long assigned = scoped.stream().filter(t -> t.getStatus() == TicketStatus.ASSIGNED).count();
        long inProgress = scoped.stream().filter(t -> t.getStatus() == TicketStatus.IN_PROGRESS).count();
        long waiting = scoped.stream().filter(t -> t.getStatus() == TicketStatus.WAITING_FOR_EMPLOYEE).count();
        long resolved = scoped.stream().filter(t -> t.getStatus() == TicketStatus.RESOLVED).count();
        long closed = scoped.stream().filter(t -> t.getStatus() == TicketStatus.CLOSED).count();
        long overdue = scoped.stream().filter(t -> isCurrentlyOverdue(t, now)).count();

        List<HelpdeskTicket> resList = scoped.stream()
            .filter(t -> RESOLVED_OR_CLOSED.contains(t.getStatus()) && t.getResolvedAt() != null)
            .toList();

        double avgResMins = resList.isEmpty()
            ? 0.0
            : round2(resList.stream().mapToLong(this::effectiveResolutionMinutes).average().orElse(0.0));

        long resSlaMet = resList.stream().filter(t -> !t.isResolutionBreached()).count();
        double slaCompliance = resList.isEmpty() ? 100.0 : round2((resSlaMet * 100.0) / resList.size());

        Set<UUID> scopedTicketIds = scoped.stream().map(HelpdeskTicket::getId).collect(Collectors.toSet());
        List<TicketFeedback> fbs = feedbackRepository.findAllByOrderBySubmittedAtDesc().stream()
            .filter(f -> scopedTicketIds.contains(f.getTicket().getId()))
            .toList();
        Double avgRating = fbs.isEmpty()
            ? null
            : round2(fbs.stream().mapToInt(TicketFeedback::getRating).average().orElse(0.0));

        return new HelpdeskSummaryResponse(
            scoped.size(),
            open,
            assigned,
            inProgress,
            waiting,
            resolved,
            closed,
            overdue,
            avgResMins,
            resList.size(),
            slaCompliance,
            avgRating,
            fbs.size()
        );
    }

    public HelpdeskReportResponses.StatusReportResponse getStatusReport(LocalDate startDate, LocalDate endDate, AuthUserPrincipal principal) {
        requireSupportReportingAccess(principal);
        List<HelpdeskTicket> scoped = loadAuthorizedTickets(startDate, endDate, principal, true);

        Map<TicketStatus, Long> statusMap = new EnumMap<>(TicketStatus.class);
        for (TicketStatus s : TicketStatus.values()) statusMap.put(s, 0L);

        Map<TicketPriority, Long> priorityMap = new EnumMap<>(TicketPriority.class);
        for (TicketPriority p : TicketPriority.values()) priorityMap.put(p, 0L);

        Map<LocalDate, long[]> daily = new LinkedHashMap<>();
        for (HelpdeskTicket t : scoped) {
            statusMap.merge(t.getStatus(), 1L, Long::sum);
            priorityMap.merge(t.getPriority(), 1L, Long::sum);
            LocalDate cDate = t.getCreatedAt().toLocalDate();
            daily.computeIfAbsent(cDate, k -> new long[2])[0]++;
            if (t.getResolvedAt() != null) {
                LocalDate rDate = t.getResolvedAt().toLocalDate();
                daily.computeIfAbsent(rDate, k -> new long[2])[1]++;
            }
        }

        List<HelpdeskReportResponses.StatusReportResponse.StatusBucket> byStatus = statusMap.entrySet().stream()
            .map(e -> new HelpdeskReportResponses.StatusReportResponse.StatusBucket(e.getKey().name(), e.getValue()))
            .toList();
        List<HelpdeskReportResponses.StatusReportResponse.PriorityBucket> byPriority = priorityMap.entrySet().stream()
            .map(e -> new HelpdeskReportResponses.StatusReportResponse.PriorityBucket(e.getKey().name(), e.getValue()))
            .toList();
        List<HelpdeskReportResponses.StatusReportResponse.DailyVolumeBucket> dailyBuckets = daily.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(e -> new HelpdeskReportResponses.StatusReportResponse.DailyVolumeBucket(e.getKey().toString(), e.getValue()[0], e.getValue()[1]))
            .toList();

        return new HelpdeskReportResponses.StatusReportResponse(scoped.size(), byStatus, byPriority, dailyBuckets);
    }

    public List<HelpdeskReportResponses.CategoryReportItem> getCategoryReport(LocalDate startDate, LocalDate endDate, AuthUserPrincipal principal) {
        requireSupportReportingAccess(principal);
        List<HelpdeskTicket> scoped = loadAuthorizedTickets(startDate, endDate, principal, true);
        OffsetDateTime now = OffsetDateTime.now(clock);

        Map<String, long[]> counts = new LinkedHashMap<>();
        Map<String, String> names = new HashMap<>();
        for (HelpdeskTicket t : scoped) {
            String code = t.getCategory().getCode();
            names.put(code, t.getCategory().getName());
            long[] arr = counts.computeIfAbsent(code, k -> new long[4]);
            arr[0]++;
            if (ACTIVE_OPEN.contains(t.getStatus())) arr[1]++;
            if (RESOLVED_OR_CLOSED.contains(t.getStatus())) arr[2]++;
            if (t.isFirstResponseBreached() || t.isResolutionBreached() || isCurrentlyOverdue(t, now)) arr[3]++;
        }
        return counts.entrySet().stream()
            .map(e -> new HelpdeskReportResponses.CategoryReportItem(
                e.getKey(),
                names.get(e.getKey()),
                e.getValue()[0],
                e.getValue()[1],
                e.getValue()[2],
                e.getValue()[3]
            ))
            .sorted(Comparator.comparingLong(HelpdeskReportResponses.CategoryReportItem::totalTickets).reversed())
            .toList();
    }

    public HelpdeskReportResponses.SlaReportResponse getSlaReport(LocalDate startDate, LocalDate endDate, AuthUserPrincipal principal) {
        requireSupportReportingAccess(principal);
        List<HelpdeskTicket> scoped = loadAuthorizedTickets(startDate, endDate, principal, true);
        OffsetDateTime now = OffsetDateTime.now(clock);

        long activeUnresolved = scoped.stream().filter(t -> ACTIVE_OPEN.contains(t.getStatus())).count();
        long activeOverdue = scoped.stream().filter(t -> ACTIVE_OPEN.contains(t.getStatus()) && isCurrentlyOverdue(t, now)).count();

        List<HelpdeskTicket> nonCancelled = scoped.stream().filter(t -> t.getStatus() != TicketStatus.CANCELLED).toList();
        List<HelpdeskTicket> frEval = nonCancelled.stream().filter(t -> t.getFirstRespondedAt() != null).toList();
        long frMissing = nonCancelled.size() - frEval.size();
        double avgFrMins = frEval.isEmpty()
            ? 0.0
            : round2(frEval.stream().mapToLong(t -> Math.max(0L, Duration.between(t.getCreatedAt(), t.getFirstRespondedAt()).toMinutes())).average().orElse(0.0));
        long frMet = frEval.stream().filter(t -> !t.isFirstResponseBreached()).count();
        double frPct = frEval.isEmpty() ? 100.0 : round2((frMet * 100.0) / frEval.size());

        List<HelpdeskTicket> resolvedOrClosed = scoped.stream().filter(t -> RESOLVED_OR_CLOSED.contains(t.getStatus())).toList();
        List<HelpdeskTicket> resEval = resolvedOrClosed.stream().filter(t -> t.getResolvedAt() != null).toList();
        long resMissing = resolvedOrClosed.size() - resEval.size();
        double avgResMins = resEval.isEmpty()
            ? 0.0
            : round2(resEval.stream().mapToLong(this::effectiveResolutionMinutes).average().orElse(0.0));
        long resMet = resEval.stream().filter(t -> !t.isResolutionBreached()).count();
        double resPct = resEval.isEmpty() ? 100.0 : round2((resMet * 100.0) / resEval.size());

        long reopenedCount = scoped.stream().filter(t -> t.getReopenCount() > 0).count();
        double reopenedPct = nonCancelled.isEmpty() ? 0.0 : round2((reopenedCount * 100.0) / nonCancelled.size());

        return new HelpdeskReportResponses.SlaReportResponse(
            SLA_DEFINITION,
            scoped.size(),
            activeUnresolved,
            activeOverdue,
            resolvedOrClosed.size(),
            frEval.size(),
            frMissing,
            avgFrMins,
            frMet,
            frPct,
            resEval.size(),
            resMissing,
            avgResMins,
            resMet,
            resPct,
            reopenedCount,
            reopenedPct
        );
    }

    public List<HelpdeskReportResponses.AgentPerformanceItem> getAgentPerformance(LocalDate startDate, LocalDate endDate, AuthUserPrincipal principal) {
        requireSupportReportingAccess(principal);
        List<HelpdeskTicket> scoped = loadAuthorizedTickets(startDate, endDate, principal, true);
        OffsetDateTime now = OffsetDateTime.now(clock);

        Map<UUID, TicketFeedback> feedbackByTicket = feedbackRepository.findAllByOrderBySubmittedAtDesc().stream()
            .collect(Collectors.toMap(f -> f.getTicket().getId(), f -> f, (a, b) -> a));

        Map<String, AgentAgg> map = new LinkedHashMap<>();
        for (HelpdeskTicket t : scoped) {
            Employee agent = t.getAssignedTo();
            String key = agent != null ? agent.getEmployeeCode() : "UNASSIGNED";
            String name = agent != null ? (agent.getFirstName() + " " + agent.getLastName()).trim() : "Unassigned Queue";
            AgentAgg agg = map.computeIfAbsent(key, k -> new AgentAgg(key, name));
            if (t.getAssignedGroup() != null) {
                agg.groups.add(t.getAssignedGroup().getName());
            }
            agg.total++;
            if (ACTIVE_OPEN.contains(t.getStatus())) agg.active++;
            if (RESOLVED_OR_CLOSED.contains(t.getStatus()) && t.getResolvedAt() != null) {
                agg.resolved++;
                agg.resMins.add(effectiveResolutionMinutes(t));
            }
            if (t.isFirstResponseBreached() || t.isResolutionBreached() || isCurrentlyOverdue(t, now)) {
                agg.breached++;
            }
            TicketFeedback fb = feedbackByTicket.get(t.getId());
            if (fb != null) {
                agg.ratings.add(fb.getRating());
            }
        }

        return map.values().stream()
            .map(a -> new HelpdeskReportResponses.AgentPerformanceItem(
                a.code,
                a.name,
                a.groups.isEmpty() ? "—" : String.join(", ", a.groups),
                a.total,
                a.active,
                a.resolved,
                a.breached,
                a.resMins.isEmpty() ? 0.0 : round2(a.resMins.stream().mapToLong(Long::longValue).average().orElse(0.0)),
                a.ratings.isEmpty() ? null : round2(a.ratings.stream().mapToInt(Integer::intValue).average().orElse(0.0))
            ))
            .sorted(Comparator.comparingLong(HelpdeskReportResponses.AgentPerformanceItem::totalAssignedTickets).reversed())
            .toList();
    }

    public HelpdeskReportResponses.SatisfactionReportResponse getSatisfactionReport(LocalDate startDate, LocalDate endDate, AuthUserPrincipal principal) {
        requireSupportReportingAccess(principal);
        List<HelpdeskTicket> scoped = loadAuthorizedTickets(startDate, endDate, principal, true);
        Set<UUID> ticketIds = scoped.stream().map(HelpdeskTicket::getId).collect(Collectors.toSet());

        List<TicketFeedback> fbs = feedbackRepository.findAllByOrderBySubmittedAtDesc().stream()
            .filter(f -> ticketIds.contains(f.getTicket().getId()))
            .toList();

        double avg = fbs.isEmpty() ? 0.0 : round2(fbs.stream().mapToInt(TicketFeedback::getRating).average().orElse(0.0));
        long r5 = fbs.stream().filter(f -> f.getRating() == 5).count();
        long r4 = fbs.stream().filter(f -> f.getRating() == 4).count();
        long r3 = fbs.stream().filter(f -> f.getRating() == 3).count();
        long r2 = fbs.stream().filter(f -> f.getRating() == 2).count();
        long r1 = fbs.stream().filter(f -> f.getRating() == 1).count();

        boolean isAdmin = accessService.isAdmin(principal.getUser().getRole());
        List<TicketFeedbackResponse> items = isAdmin
            ? fbs.stream().map(mapper::toFeedbackResponse).toList()
            : List.of();

        return new HelpdeskReportResponses.SatisfactionReportResponse(fbs.size(), avg, r5, r4, r3, r2, r1, items);
    }

    public byte[] exportReportCsv(LocalDate startDate, LocalDate endDate, AuthUserPrincipal principal) {
        requireSupportReportingAccess(principal);
        List<HelpdeskTicket> scoped = loadAuthorizedTickets(startDate, endDate, principal, true);

        // Explicitly omits confidential descriptions, internal notes, and payroll financial amounts
        StringBuilder sb = new StringBuilder();
        sb.append("Ticket Number,Category,Confidentiality,Priority,Status,Requester Code,Assigned To,Support Group,First Response Breached,Resolution Breached,Created At,Resolved At\n");
        for (HelpdeskTicket t : scoped) {
            sb.append(csvCell(t.getTicketNumber())).append(',')
                .append(csvCell(t.getCategory().getName())).append(',')
                .append(csvCell(t.getConfidentialityLevel().name())).append(',')
                .append(csvCell(t.getPriority().name())).append(',')
                .append(csvCell(t.getStatus().name())).append(',')
                .append(csvCell(t.getRequester().getEmployeeCode())).append(',')
                .append(csvCell(t.getAssignedTo() != null ? t.getAssignedTo().getEmployeeCode() : "UNASSIGNED")).append(',')
                .append(csvCell(t.getAssignedGroup() != null ? t.getAssignedGroup().getName() : "Unassigned")).append(',')
                .append(t.isFirstResponseBreached()).append(',')
                .append(t.isResolutionBreached()).append(',')
                .append(csvCell(t.getCreatedAt().toString())).append(',')
                .append(csvCell(t.getResolvedAt() != null ? t.getResolvedAt().toString() : ""))
                .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void requireSupportReportingAccess(AuthUserPrincipal principal) {
        User actor = accessService.requireUser(principal);
        Employee emp = accessService.resolveCurrentEmployee(principal);
        if (!accessService.isAdmin(actor.getRole()) && accessService.resolveEmployeeGroupIds(emp).isEmpty()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Helpdesk reports require authorized support or admin access.");
        }
    }

    private List<HelpdeskTicket> loadAuthorizedTickets(
        LocalDate startDate,
        LocalDate endDate,
        AuthUserPrincipal principal,
        boolean supportViewOnly
    ) {
        User actor = accessService.requireUser(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);
        Set<UUID> groupIds = accessService.resolveEmployeeGroupIds(actorEmp);
        boolean isSupportRole = accessService.isAdmin(actor.getRole()) || !groupIds.isEmpty();

        return ticketRepository.findAll().stream()
            .filter(t -> {
                LocalDate d = t.getCreatedAt().toLocalDate();
                if (startDate != null && d.isBefore(startDate)) return false;
                if (endDate != null && d.isAfter(endDate)) return false;
                if (supportViewOnly || isSupportRole) {
                    return accessService.isAuthorizedSupportStaffForTicket(t, actor, actorEmp, groupIds)
                        || (!supportViewOnly && accessService.isRequester(t, actor, actorEmp));
                }
                return accessService.isRequester(t, actor, actorEmp);
            })
            .sorted(Comparator.comparing(HelpdeskTicket::getCreatedAt).reversed())
            .toList();
    }

    private boolean isCurrentlyOverdue(HelpdeskTicket t, OffsetDateTime now) {
        if (!ACTIVE_OPEN.contains(t.getStatus())) return false;
        if (t.getStatus() == TicketStatus.WAITING_FOR_EMPLOYEE && t.isSlaPauseOnWaiting()) return false;
        return (t.getFirstRespondedAt() == null && now.isAfter(t.getFirstResponseDueAt()))
            || now.isAfter(t.getResolutionDueAt());
    }

    private long effectiveResolutionMinutes(HelpdeskTicket t) {
        if (t.getResolvedAt() == null) return 0L;
        long grossSecs = Math.max(0L, Duration.between(t.getCreatedAt(), t.getResolvedAt()).getSeconds());
        long activeSecs = Math.max(0L, grossSecs - t.getTotalPausedSeconds());
        return activeSecs / 60L;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private String csvCell(String val) {
        String s = val == null ? "" : val;
        if (!s.isEmpty() && (s.startsWith("=") || s.startsWith("+") || s.startsWith("-") || s.startsWith("@"))) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private static final class AgentAgg {
        final String code;
        final String name;
        final Set<String> groups = new java.util.LinkedHashSet<>();
        long total;
        long active;
        long resolved;
        long breached;
        final List<Long> resMins = new ArrayList<>();
        final List<Integer> ratings = new ArrayList<>();

        AgentAgg(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }
}
