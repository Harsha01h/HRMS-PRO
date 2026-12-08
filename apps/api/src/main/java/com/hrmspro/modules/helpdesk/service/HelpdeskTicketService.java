package com.hrmspro.modules.helpdesk.service;

import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.repository.DocumentRepository;
import com.hrmspro.modules.documents.service.DocumentAccessService;
import com.hrmspro.modules.documents.service.DocumentStorageService;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.helpdesk.config.HelpdeskProperties;
import com.hrmspro.modules.helpdesk.domain.ConfidentialityLevel;
import com.hrmspro.modules.helpdesk.domain.HelpdeskTicket;
import com.hrmspro.modules.helpdesk.domain.MessageType;
import com.hrmspro.modules.helpdesk.domain.MessageVisibility;
import com.hrmspro.modules.helpdesk.domain.RelatedEntityType;
import com.hrmspro.modules.helpdesk.domain.SLAPolicy;
import com.hrmspro.modules.helpdesk.domain.SlaCalendarType;
import com.hrmspro.modules.helpdesk.domain.SupportGroup;
import com.hrmspro.modules.helpdesk.domain.TicketAttachment;
import com.hrmspro.modules.helpdesk.domain.TicketCategory;
import com.hrmspro.modules.helpdesk.domain.TicketFeedback;
import com.hrmspro.modules.helpdesk.domain.TicketHistory;
import com.hrmspro.modules.helpdesk.domain.TicketHistoryAction;
import com.hrmspro.modules.helpdesk.domain.TicketMessage;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import com.hrmspro.modules.helpdesk.domain.TicketSequence;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import com.hrmspro.modules.helpdesk.dto.CreateTicketRequest;
import com.hrmspro.modules.helpdesk.dto.TicketAttachmentResponse;
import com.hrmspro.modules.helpdesk.dto.TicketCategoryResponse;
import com.hrmspro.modules.helpdesk.dto.TicketDetailResponse;
import com.hrmspro.modules.helpdesk.dto.TicketEscalationResponse;
import com.hrmspro.modules.helpdesk.dto.TicketFeedbackResponse;
import com.hrmspro.modules.helpdesk.dto.TicketHistoryResponse;
import com.hrmspro.modules.helpdesk.dto.TicketMessageResponse;
import com.hrmspro.modules.helpdesk.dto.TicketMutationRequests;
import com.hrmspro.modules.helpdesk.dto.TicketResponse;
import com.hrmspro.modules.helpdesk.repository.HelpdeskTicketRepository;
import com.hrmspro.modules.helpdesk.repository.SLAPolicyRepository;
import com.hrmspro.modules.helpdesk.repository.SupportGroupRepository;
import com.hrmspro.modules.helpdesk.repository.TicketAttachmentRepository;
import com.hrmspro.modules.helpdesk.repository.TicketCategoryRepository;
import com.hrmspro.modules.helpdesk.repository.TicketEscalationRepository;
import com.hrmspro.modules.helpdesk.repository.TicketFeedbackRepository;
import com.hrmspro.modules.helpdesk.repository.TicketHistoryRepository;
import com.hrmspro.modules.helpdesk.repository.TicketMessageRepository;
import com.hrmspro.modules.helpdesk.repository.TicketSequenceRepository;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.payroll.domain.PayrollRecord;
import com.hrmspro.modules.payroll.domain.Payslip;
import com.hrmspro.modules.payroll.repository.PayrollRecordRepository;
import com.hrmspro.modules.payroll.repository.PayslipRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.HelpdeskLifecycleEvent;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
public class HelpdeskTicketService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final AtomicLong FALLBACK_SEQ = new AtomicLong(1L);

    private final HelpdeskTicketRepository ticketRepository;
    private final TicketCategoryRepository categoryRepository;
    private final SupportGroupRepository groupRepository;
    private final SLAPolicyRepository slaPolicyRepository;
    private final TicketSequenceRepository sequenceRepository;
    private final TicketMessageRepository messageRepository;
    private final TicketAttachmentRepository attachmentRepository;
    private final TicketHistoryRepository historyRepository;
    private final TicketEscalationRepository escalationRepository;
    private final TicketFeedbackRepository feedbackRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final DocumentStorageService storageService;
    private final HelpdeskAccessService accessService;
    private final HelpdeskSanitizerAndWorkflowValidator validator;
    private final HelpdeskMapper mapper;
    private final HelpdeskProperties properties;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    private final ObjectProvider<AttendanceRecordRepository> attendanceRepoProvider;
    private final ObjectProvider<LeaveRequestRepository> leaveRepoProvider;
    private final ObjectProvider<PayrollRecordRepository> payrollRecordRepoProvider;
    private final ObjectProvider<PayslipRepository> payslipRepoProvider;
    private final ObjectProvider<DocumentRepository> documentRepoProvider;
    private final ObjectProvider<DocumentAccessService> documentAccessProvider;

    public HelpdeskTicketService(
        HelpdeskTicketRepository ticketRepository,
        TicketCategoryRepository categoryRepository,
        SupportGroupRepository groupRepository,
        SLAPolicyRepository slaPolicyRepository,
        TicketSequenceRepository sequenceRepository,
        TicketMessageRepository messageRepository,
        TicketAttachmentRepository attachmentRepository,
        TicketHistoryRepository historyRepository,
        TicketEscalationRepository escalationRepository,
        TicketFeedbackRepository feedbackRepository,
        EmployeeRepository employeeRepository,
        UserRepository userRepository,
        DocumentStorageService storageService,
        HelpdeskAccessService accessService,
        HelpdeskSanitizerAndWorkflowValidator validator,
        HelpdeskMapper mapper,
        HelpdeskProperties properties,
        ApplicationEventPublisher eventPublisher,
        Clock clock,
        ObjectProvider<AttendanceRecordRepository> attendanceRepoProvider,
        ObjectProvider<LeaveRequestRepository> leaveRepoProvider,
        ObjectProvider<PayrollRecordRepository> payrollRecordRepoProvider,
        ObjectProvider<PayslipRepository> payslipRepoProvider,
        ObjectProvider<DocumentRepository> documentRepoProvider,
        ObjectProvider<DocumentAccessService> documentAccessProvider
    ) {
        this.ticketRepository = ticketRepository;
        this.categoryRepository = categoryRepository;
        this.groupRepository = groupRepository;
        this.slaPolicyRepository = slaPolicyRepository;
        this.sequenceRepository = sequenceRepository;
        this.messageRepository = messageRepository;
        this.attachmentRepository = attachmentRepository;
        this.historyRepository = historyRepository;
        this.escalationRepository = escalationRepository;
        this.feedbackRepository = feedbackRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.accessService = accessService;
        this.validator = validator;
        this.mapper = mapper;
        this.properties = properties;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
        this.attendanceRepoProvider = attendanceRepoProvider;
        this.leaveRepoProvider = leaveRepoProvider;
        this.payrollRecordRepoProvider = payrollRecordRepoProvider;
        this.payslipRepoProvider = payslipRepoProvider;
        this.documentRepoProvider = documentRepoProvider;
        this.documentAccessProvider = documentAccessProvider;
    }

    @Transactional
    public TicketResponse createTicket(CreateTicketRequest req, AuthUserPrincipal principal) {
        User actor = requireManagedActor(principal);
        Employee requester = resolveRequester(req, actor, principal);
        TicketCategory category = categoryRepository.findWithDetailsById(req.categoryId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ticket category not found."));
        if (!category.isActive()) {
            throw new ApiException(HttpStatus.CONFLICT, "Selected ticket category '" + category.getName() + "' is inactive.");
        }

        String subject = validator.sanitizePlainText(req.subject());
        String description = validator.sanitizePlainText(req.description());
        if (subject.isBlank() || description.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Sanitized ticket subject and description must not be empty.");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        OffsetDateTime dupCutoff = now.minusSeconds(Math.max(1, properties.getDuplicateSubmissionWindowSeconds()));
        if (ticketRepository.existsByRequester_IdAndCategory_IdAndSubjectIgnoreCaseAndCreatedAtGreaterThanEqual(
            requester.getId(), category.getId(), subject, dupCutoff
        )) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "A matching helpdesk ticket with the same subject and category was just submitted. Please avoid duplicate submissions."
            );
        }

        validateRelatedEntityOwnership(req.relatedEntityType(), req.relatedEntityId(), requester, principal);

        TicketPriority priority = req.priority() != null ? req.priority() : category.getDefaultPriority();
        SLAPolicy slaPolicy = resolveSlaPolicy(category, priority);

        int frMinutes = slaPolicy != null ? slaPolicy.getFirstResponseMinutes() : defaultFirstResponseMinutes(priority);
        int resMinutes = slaPolicy != null ? slaPolicy.getResolutionMinutes() : defaultResolutionMinutes(priority);

        HelpdeskTicket ticket = new HelpdeskTicket();
        ticket.setTicketNumber(generateUniqueTicketNumber(now));
        ticket.setSubject(subject);
        ticket.setDescription(description);
        ticket.setCategory(category);
        ticket.setPriority(priority);
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setRequester(requester);
        ticket.setCreatedByUser(actor);
        ticket.setRelatedEntityType(req.relatedEntityType());
        ticket.setRelatedEntityId(req.relatedEntityId());
        ticket.setConfidentialityLevel(category.getConfidentialityLevel());

        // Route default support group from category if active
        SupportGroup defaultGroup = category.getDefaultSupportGroup();
        if (defaultGroup != null && defaultGroup.isActive()) {
            ticket.setAssignedGroup(defaultGroup);
        }

        // Persist SLA snapshot so future SLA edits do not corrupt in-flight ticket targets
        ticket.setSlaPolicyId(slaPolicy != null ? slaPolicy.getId() : null);
        ticket.setSlaPolicyName(slaPolicy != null ? slaPolicy.getName() : "Default " + priority.name() + " SLA");
        ticket.setSlaCalendarType(slaPolicy != null ? slaPolicy.getCalendarType() : SlaCalendarType.ELAPSED_24X7);
        ticket.setSlaPauseOnWaiting(slaPolicy == null || slaPolicy.isPauseOnWaitingForEmployee());
        ticket.setSlaEscalationEnabled(slaPolicy == null || slaPolicy.isEscalationEnabled());
        ticket.setFirstResponseMinutesTarget(frMinutes);
        ticket.setResolutionMinutesTarget(resMinutes);
        ticket.setFirstResponseDueAt(now.plusMinutes(frMinutes));
        ticket.setResolutionDueAt(now.plusMinutes(resMinutes));
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);

        HelpdeskTicket saved = ticketRepository.save(ticket);

        String auditReason = req.onBehalfOfEmployeeId() != null
            ? "Created on behalf of " + requester.getEmployeeCode()
                + (req.behalfReason() != null && !req.behalfReason().isBlank() ? ": " + validator.sanitizePlainText(req.behalfReason()) : "")
            : "Ticket created by requester";
        recordHistory(saved, TicketHistoryAction.CREATED, null, TicketStatus.OPEN.name(), actor, auditReason);

        // Automated acknowledgment event (SYSTEM_EVENT does NOT count as human firstRespondedAt!)
        TicketMessage ackMsg = new TicketMessage();
        ackMsg.setTicket(saved);
        ackMsg.setAuthor(actor);
        ackMsg.setMessageType(MessageType.SYSTEM_EVENT);
        ackMsg.setVisibility(MessageVisibility.PARTICIPANTS);
        ackMsg.setMessage(
            "Ticket " + saved.getTicketNumber() + " created under " + category.getName()
                + " (" + priority.name() + " priority)."
        );
        messageRepository.save(ackMsg);

        List<UUID> notifyTargets = new ArrayList<>();
        if (saved.getAssignedGroup() != null) {
            notifyTargets.addAll(accessService.collectGroupNotificationUserIds(saved.getAssignedGroup()));
        }
        if (saved.getConfidentialityLevel() != ConfidentialityLevel.CONFIDENTIAL_PAYROLL) {
            notifyTargets.addAll(findActiveUserIds(Role.HR_ADMIN, Role.SUPER_ADMIN));
        } else {
            notifyTargets.addAll(findActiveUserIds(Role.SUPER_ADMIN));
        }
        if (requester.getUser() != null && !requester.getUser().getId().equals(actor.getId())) {
            notifyTargets.add(requester.getUser().getId());
        }

        eventPublisher.publishEvent(new HelpdeskLifecycleEvent(
            HelpdeskLifecycleEvent.Kind.TICKET_CREATED,
            saved.getId(),
            saved.getTicketNumber(),
            isConfidentialTicket(saved) ? "New support ticket received" : saved.getSubject(),
            category.getName(),
            isConfidentialTicket(saved),
            actor.getId(),
            actor.getEmail(),
            distinctList(notifyTargets),
            "created"
        ));

        return mapper.toTicketResponse(saved, now);
    }

    public PageResponse<TicketResponse> listSupportQueue(
        String queueMode,
        TicketStatus status,
        TicketPriority priority,
        UUID categoryId,
        UUID groupId,
        Boolean overdueOnly,
        String search,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        User actor = accessService.requireUser(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);
        Set<UUID> actorGroupIds = accessService.resolveEmployeeGroupIds(actorEmp);
        boolean isAdmin = accessService.isAdmin(actor.getRole());
        if (!isAdmin && actorGroupIds.isEmpty()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Support queue access requires admin privileges or support-group membership.");
        }

        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        OffsetDateTime now = OffsetDateTime.now(clock);

        Specification<HelpdeskTicket> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (status != null) {
                preds.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                preds.add(cb.equal(root.get("priority"), priority));
            }
            if (categoryId != null) {
                preds.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (groupId != null) {
                preds.add(cb.equal(root.get("assignedGroup").get("id"), groupId));
            }
            if ("UNASSIGNED".equalsIgnoreCase(queueMode)) {
                preds.add(cb.isNull(root.get("assignedTo")));
                preds.add(root.get("status").in(EnumSet.of(TicketStatus.OPEN, TicketStatus.REOPENED)));
            } else if ("MY_ASSIGNED".equalsIgnoreCase(queueMode) && actorEmp != null) {
                preds.add(cb.equal(root.get("assignedTo").get("id"), actorEmp.getId()));
            } else if ("HIGH_PRIORITY".equalsIgnoreCase(queueMode)) {
                preds.add(root.get("priority").in(EnumSet.of(TicketPriority.HIGH, TicketPriority.URGENT)));
                preds.add(cb.not(root.get("status").in(EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CLOSED, TicketStatus.CANCELLED))));
            } else if ("OVERDUE".equalsIgnoreCase(queueMode) || Boolean.TRUE.equals(overdueOnly)) {
                preds.add(cb.not(root.get("status").in(EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CLOSED, TicketStatus.CANCELLED))));
                preds.add(cb.or(
                    cb.and(cb.isNull(root.get("firstRespondedAt")), cb.lessThan(root.get("firstResponseDueAt"), now)),
                    cb.lessThan(root.get("resolutionDueAt"), now)
                ));
            } else if ("RECENTLY_RESOLVED".equalsIgnoreCase(queueMode)) {
                preds.add(root.get("status").in(EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CLOSED)));
            }

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                preds.add(cb.or(
                    cb.like(cb.lower(root.get("ticketNumber")), pattern),
                    cb.like(cb.lower(root.get("subject")), pattern),
                    cb.like(cb.lower(root.get("category").get("name")), pattern)
                ));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(boundedPage, boundedSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<HelpdeskTicket> rawPage = ticketRepository.findAll(spec, pageable);
        List<TicketResponse> authorized = rawPage.getContent().stream()
            .filter(t -> accessService.isAuthorizedSupportStaffForTicket(t, actor, actorEmp, actorGroupIds))
            .map(t -> mapper.toTicketResponse(t, now))
            .toList();

        return new PageResponse<>(
            authorized,
            rawPage.getNumber(),
            rawPage.getSize(),
            authorized.size(),
            rawPage.getTotalPages(),
            rawPage.isFirst(),
            rawPage.isLast()
        );
    }

    public PageResponse<TicketResponse> listMyTickets(
        TicketStatus status,
        TicketPriority priority,
        UUID categoryId,
        String search,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        Employee self = accessService.requireCurrentEmployee(principal);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        OffsetDateTime now = OffsetDateTime.now(clock);

        Specification<HelpdeskTicket> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            preds.add(cb.equal(root.get("requester").get("id"), self.getId()));
            if (status != null) {
                preds.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                preds.add(cb.equal(root.get("priority"), priority));
            }
            if (categoryId != null) {
                preds.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                preds.add(cb.or(
                    cb.like(cb.lower(root.get("ticketNumber")), pattern),
                    cb.like(cb.lower(root.get("subject")), pattern)
                ));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };

        Page<HelpdeskTicket> res = ticketRepository.findAll(
            spec,
            PageRequest.of(boundedPage, boundedSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return PageResponse.from(res.map(t -> mapper.toTicketResponse(t, now)));
    }

    public PageResponse<TicketResponse> listAssignedToMe(int page, int size, AuthUserPrincipal principal) {
        return listSupportQueue("MY_ASSIGNED", null, null, null, null, false, null, page, size, principal);
    }

    public TicketDetailResponse getTicketDetail(UUID id, AuthUserPrincipal principal) {
        HelpdeskTicket ticket = ticketRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Helpdesk ticket not found."));
        accessService.assertCanViewTicket(ticket, principal);

        User actor = accessService.requireUser(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);
        Set<UUID> groupIds = accessService.resolveEmployeeGroupIds(actorEmp);
        boolean isSupport = accessService.isAuthorizedSupportStaffForTicket(ticket, actor, actorEmp, groupIds);
        boolean isRequester = accessService.isRequester(ticket, actor, actorEmp);

        OffsetDateTime now = OffsetDateTime.now(clock);
        List<TicketAttachment> allAtt = attachmentRepository.findByTicket_IdOrderByCreatedAtAsc(ticket.getId());
        List<TicketAttachmentResponse> visibleAtts = allAtt.stream()
            .filter(a -> isSupport
                || a.getMessageReference() == null
                || a.getMessageReference().getVisibility() == MessageVisibility.PARTICIPANTS)
            .map(mapper::toAttachmentResponse)
            .toList();

        List<TicketHistoryResponse> hist = isSupport
            ? historyRepository.findByTicket_IdOrderByPerformedAtDesc(ticket.getId()).stream()
                .map(mapper::toHistoryResponse)
                .toList()
            : List.of();

        List<TicketEscalationResponse> escalations = isSupport
            ? escalationRepository.findByTicket_IdOrderByEscalatedAtDesc(ticket.getId()).stream()
                .map(mapper::toEscalationResponse)
                .toList()
            : List.of();

        TicketFeedbackResponse feedback = feedbackRepository.findWithDetailsByTicket_Id(ticket.getId())
            .map(mapper::toFeedbackResponse)
            .orElse(null);

        boolean canSubmitFeedback = isRequester
            && (ticket.getStatus() == TicketStatus.RESOLVED || ticket.getStatus() == TicketStatus.CLOSED)
            && feedback == null;

        boolean canReopen = isRequester
            && ticket.getStatus() == TicketStatus.RESOLVED
            && ticket.getResolvedAt() != null
            && !now.isAfter(ticket.getResolvedAt().plusDays(Math.max(1, properties.getReopenWindowDays())));

        String relatedNav = resolveNavigationPath(ticket.getRelatedEntityType());

        return new TicketDetailResponse(
            mapper.toTicketResponse(ticket, now),
            visibleAtts,
            hist,
            escalations,
            feedback,
            isSupport,
            isRequester,
            canSubmitFeedback,
            canReopen,
            relatedNav
        );
    }

    @Transactional
    public TicketResponse assignTicket(
        UUID ticketId,
        TicketMutationRequests.AssignTicketRequest req,
        AuthUserPrincipal principal
    ) {
        HelpdeskTicket ticket = requireLockedWithDetails(ticketId);
        accessService.assertCanManageAsSupport(ticket, principal);
        User actor = requireManagedActor(principal);

        if (ticket.getStatus() == TicketStatus.CLOSED || ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Closed or cancelled tickets cannot be reassigned.");
        }

        SupportGroup targetGroup = ticket.getAssignedGroup();
        if (req.supportGroupId() != null) {
            targetGroup = groupRepository.findWithDetailsById(req.supportGroupId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Target support group not found."));
            if (!targetGroup.isActive()) {
                throw new ApiException(HttpStatus.CONFLICT, "Target support group is inactive.");
            }
            ticket.setAssignedGroup(targetGroup);
        }

        Employee prevAssignee = ticket.getAssignedTo();
        Employee newAssignee = null;
        if (req.assigneeEmployeeId() != null) {
            newAssignee = employeeRepository.findWithDetailsById(req.assigneeEmployeeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Assignee employee not found."));
            if (newAssignee.getEmploymentStatus() != EmploymentStatus.ACTIVE) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Assigned staff member must be ACTIVE.");
            }
            if (targetGroup == null || !accessService.isEmployeeMemberOfGroup(newAssignee, targetGroup)) {
                throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Assigned staff must belong to an authorized support group configured for this ticket."
                );
            }
            if ((ticket.getConfidentialityLevel() == ConfidentialityLevel.CONFIDENTIAL_PAYROLL
                || ticket.getConfidentialityLevel() == ConfidentialityLevel.RESTRICTED_HR)
                && targetGroup != null
                && !accessService.isEmployeeMemberOfGroup(newAssignee, targetGroup)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Assignee is not authorized for confidential ticket group.");
            }
            ticket.setAssignedTo(newAssignee);
        } else {
            ticket.setAssignedTo(null);
        }

        boolean isReassign = prevAssignee != null && newAssignee != null && !prevAssignee.getId().equals(newAssignee.getId());
        if (newAssignee != null && (ticket.getStatus() == TicketStatus.OPEN || ticket.getStatus() == TicketStatus.REOPENED)) {
            ticket.setStatus(TicketStatus.ASSIGNED);
        }

        HelpdeskTicket saved = ticketRepository.save(ticket);

        String prevLabel = prevAssignee != null ? prevAssignee.getEmployeeCode() : "Unassigned";
        String newLabel = newAssignee != null ? newAssignee.getEmployeeCode() : "Unassigned";
        String reason = req.reason() != null ? validator.sanitizePlainText(req.reason()) : "Assigned support ownership";

        recordHistory(
            saved,
            isReassign ? TicketHistoryAction.REASSIGNED : TicketHistoryAction.ASSIGNED,
            prevLabel,
            newLabel,
            actor,
            reason
        );

        List<UUID> targets = new ArrayList<>();
        if (newAssignee != null && newAssignee.getUser() != null) {
            targets.add(newAssignee.getUser().getId());
        }
        if (saved.getRequester().getUser() != null) {
            targets.add(saved.getRequester().getUser().getId());
        }

        eventPublisher.publishEvent(new HelpdeskLifecycleEvent(
            isReassign ? HelpdeskLifecycleEvent.Kind.TICKET_REASSIGNED : HelpdeskLifecycleEvent.Kind.TICKET_ASSIGNED,
            saved.getId(),
            saved.getTicketNumber(),
            isConfidentialTicket(saved) ? "Confidential ticket update" : saved.getSubject(),
            newAssignee != null ? "Assigned to " + newAssignee.getFirstName() + " " + newAssignee.getLastName() : "Group updated",
            isConfidentialTicket(saved),
            actor.getId(),
            actor.getEmail(),
            distinctList(targets),
            "asg:" + OffsetDateTime.now(clock).toEpochSecond()
        ));

        return mapper.toTicketResponse(saved, OffsetDateTime.now(clock));
    }

    @Transactional
    public TicketResponse changePriority(
        UUID ticketId,
        TicketMutationRequests.ChangePriorityRequest req,
        AuthUserPrincipal principal
    ) {
        HelpdeskTicket ticket = requireLockedWithDetails(ticketId);
        accessService.assertCanManageAsSupport(ticket, principal);
        User actor = requireManagedActor(principal);

        if (ticket.getStatus() == TicketStatus.CLOSED || ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot change priority on closed or cancelled ticket.");
        }
        TicketPriority prev = ticket.getPriority();
        if (prev == req.priority()) {
            return mapper.toTicketResponse(ticket, OffsetDateTime.now(clock));
        }

        ticket.setPriority(req.priority());
        SLAPolicy newSla = slaPolicyRepository.findFirstByPriorityAndActiveTrueOrderByCreatedAtAsc(req.priority()).orElse(null);
        if (newSla != null) {
            ticket.setSlaPolicyId(newSla.getId());
            ticket.setSlaPolicyName(newSla.getName());
            ticket.setFirstResponseMinutesTarget(newSla.getFirstResponseMinutes());
            ticket.setResolutionMinutesTarget(newSla.getResolutionMinutes());
            if (ticket.getFirstRespondedAt() == null) {
                ticket.setFirstResponseDueAt(ticket.getCreatedAt().plusMinutes(newSla.getFirstResponseMinutes()).plusSeconds(ticket.getTotalPausedSeconds()));
            }
            ticket.setResolutionDueAt(ticket.getCreatedAt().plusMinutes(newSla.getResolutionMinutes()).plusSeconds(ticket.getTotalPausedSeconds()));
        }

        HelpdeskTicket saved = ticketRepository.save(ticket);
        String reason = req.reason() != null ? validator.sanitizePlainText(req.reason()) : "Priority updated";
        recordHistory(saved, TicketHistoryAction.PRIORITY_CHANGED, prev.name(), req.priority().name(), actor, reason);

        List<UUID> targets = collectParticipantUserIds(saved);
        eventPublisher.publishEvent(new HelpdeskLifecycleEvent(
            HelpdeskLifecycleEvent.Kind.PRIORITY_CHANGED,
            saved.getId(),
            saved.getTicketNumber(),
            isConfidentialTicket(saved) ? "Priority changed" : saved.getSubject(),
            "Priority changed from " + prev + " to " + req.priority(),
            isConfidentialTicket(saved),
            actor.getId(),
            actor.getEmail(),
            targets,
            "pri:" + OffsetDateTime.now(clock).toEpochSecond()
        ));

        return mapper.toTicketResponse(saved, OffsetDateTime.now(clock));
    }

    @Transactional
    public TicketResponse changeStatus(
        UUID ticketId,
        TicketMutationRequests.ChangeStatusRequest req,
        AuthUserPrincipal principal
    ) {
        HelpdeskTicket ticket = requireLockedWithDetails(ticketId);
        accessService.assertCanManageAsSupport(ticket, principal);
        User actor = requireManagedActor(principal);

        if (req.status() == TicketStatus.RESOLVED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use /resolve endpoint with mandatory resolution summary to resolve ticket.");
        }
        if (req.status() == TicketStatus.CANCELLED || req.status() == TicketStatus.REOPENED || req.status() == TicketStatus.CLOSED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use the dedicated lifecycle endpoint for " + req.status() + ".");
        }

        validator.validateTransition(ticket.getStatus(), req.status());
        OffsetDateTime now = OffsetDateTime.now(clock);
        TicketStatus prev = ticket.getStatus();

        handleSlaPauseResumeTransition(ticket, prev, req.status(), now);
        ticket.setStatus(req.status());

        HelpdeskTicket saved = ticketRepository.save(ticket);
        String reason = req.reason() != null ? validator.sanitizePlainText(req.reason()) : "Status updated";
        recordHistory(saved, TicketHistoryAction.STATUS_CHANGED, prev.name(), req.status().name(), actor, reason);

        if (req.status() == TicketStatus.WAITING_FOR_EMPLOYEE && saved.getRequester().getUser() != null) {
            eventPublisher.publishEvent(new HelpdeskLifecycleEvent(
                HelpdeskLifecycleEvent.Kind.INFO_REQUESTED,
                saved.getId(),
                saved.getTicketNumber(),
                isConfidentialTicket(saved) ? "Action needed on ticket" : saved.getSubject(),
                "Support team requested additional information",
                isConfidentialTicket(saved),
                actor.getId(),
                actor.getEmail(),
                List.of(saved.getRequester().getUser().getId()),
                "wait:" + now.toEpochSecond()
            ));
        }

        return mapper.toTicketResponse(saved, now);
    }

    @Transactional
    public TicketResponse resolveTicket(
        UUID ticketId,
        TicketMutationRequests.ResolveTicketRequest req,
        AuthUserPrincipal principal
    ) {
        HelpdeskTicket ticket = requireLockedWithDetails(ticketId);
        accessService.assertCanManageAsSupport(ticket, principal);
        User actor = requireManagedActor(principal);

        String summary = validator.sanitizePlainText(req.resolutionSummary());
        if (summary.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A resolution summary is required before resolving a ticket.");
        }

        validator.validateTransition(ticket.getStatus(), TicketStatus.RESOLVED);
        OffsetDateTime now = OffsetDateTime.now(clock);
        TicketStatus prev = ticket.getStatus();

        handleSlaPauseResumeTransition(ticket, prev, TicketStatus.RESOLVED, now);
        if (ticket.getFirstRespondedAt() == null) {
            ticket.setFirstRespondedAt(now);
            ticket.setFirstResponseBreached(now.isAfter(ticket.getFirstResponseDueAt()));
        }
        ticket.setResolutionBreached(ticket.isResolutionBreached() || now.isAfter(ticket.getResolutionDueAt()));
        ticket.setStatus(TicketStatus.RESOLVED);
        ticket.setResolvedAt(now);
        ticket.setResolutionSummary(summary);

        HelpdeskTicket saved = ticketRepository.save(ticket);
        recordHistory(saved, TicketHistoryAction.RESOLVED, prev.name(), TicketStatus.RESOLVED.name(), actor, summary);

        if (saved.getRequester().getUser() != null) {
            eventPublisher.publishEvent(new HelpdeskLifecycleEvent(
                HelpdeskLifecycleEvent.Kind.TICKET_RESOLVED,
                saved.getId(),
                saved.getTicketNumber(),
                isConfidentialTicket(saved) ? "Support ticket resolved" : saved.getSubject(),
                "Please confirm resolution or submit feedback",
                isConfidentialTicket(saved),
                actor.getId(),
                actor.getEmail(),
                List.of(saved.getRequester().getUser().getId()),
                "res:" + saved.getReopenCount()
            ));
            eventPublisher.publishEvent(new HelpdeskLifecycleEvent(
                HelpdeskLifecycleEvent.Kind.FEEDBACK_REQUESTED,
                saved.getId(),
                saved.getTicketNumber(),
                saved.getTicketNumber(),
                "Rate your support experience",
                isConfidentialTicket(saved),
                actor.getId(),
                actor.getEmail(),
                List.of(saved.getRequester().getUser().getId()),
                "fb:" + saved.getReopenCount()
            ));
        }

        return mapper.toTicketResponse(saved, now);
    }

    @Transactional
    public TicketResponse closeTicket(
        UUID ticketId,
        TicketMutationRequests.ActionReasonRequest req,
        AuthUserPrincipal principal
    ) {
        HelpdeskTicket ticket = requireLockedWithDetails(ticketId);
        User actor = requireManagedActor(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);
        Set<UUID> groupIds = accessService.resolveEmployeeGroupIds(actorEmp);
        boolean isRequester = accessService.isRequester(ticket, actor, actorEmp);
        boolean isSupport = accessService.isAuthorizedSupportStaffForTicket(ticket, actor, actorEmp, groupIds);

        if (!isRequester && !isSupport) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized to close this ticket.");
        }
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Ticket is already closed.");
        }
        if (ticket.getStatus() != TicketStatus.RESOLVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Tickets must be RESOLVED before closing.");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        ticket.setStatus(TicketStatus.CLOSED);
        ticket.setClosedAt(now);
        HelpdeskTicket saved = ticketRepository.save(ticket);

        String reason = req != null && req.reason() != null && !req.reason().isBlank()
            ? validator.sanitizePlainText(req.reason())
            : (isRequester ? "Resolution confirmed by requester" : "Closed by support");
        recordHistory(saved, TicketHistoryAction.CLOSED, TicketStatus.RESOLVED.name(), TicketStatus.CLOSED.name(), actor, reason);

        eventPublisher.publishEvent(new HelpdeskLifecycleEvent(
            HelpdeskLifecycleEvent.Kind.TICKET_CLOSED,
            saved.getId(),
            saved.getTicketNumber(),
            isConfidentialTicket(saved) ? "Ticket closed" : saved.getSubject(),
            reason,
            isConfidentialTicket(saved),
            actor.getId(),
            actor.getEmail(),
            collectParticipantUserIds(saved),
            "closed"
        ));

        return mapper.toTicketResponse(saved, now);
    }

    @Transactional
    public TicketResponse reopenTicket(
        UUID ticketId,
        TicketMutationRequests.ActionReasonRequest req,
        AuthUserPrincipal principal
    ) {
        HelpdeskTicket ticket = requireLockedWithDetails(ticketId);
        User actor = requireManagedActor(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);
        Set<UUID> groupIds = accessService.resolveEmployeeGroupIds(actorEmp);
        boolean isRequester = accessService.isRequester(ticket, actor, actorEmp);
        boolean isAdmin = accessService.isAdmin(actor.getRole());

        if (!isRequester && !isAdmin && !accessService.isAuthorizedSupportStaffForTicket(ticket, actor, actorEmp, groupIds)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized to reopen this ticket.");
        }
        if (req == null || req.reason() == null || validator.sanitizePlainText(req.reason()).isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A reopening reason is required.");
        }
        validator.validateTransition(ticket.getStatus(), TicketStatus.REOPENED);

        OffsetDateTime now = OffsetDateTime.now(clock);
        int windowDays = Math.max(1, properties.getReopenWindowDays());
        if (ticket.getResolvedAt() != null && now.isAfter(ticket.getResolvedAt().plusDays(windowDays)) && !isAdmin) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Reopen window of " + windowDays + " day(s) after resolution has expired."
            );
        }

        // Preserve previous resolution summary & SLA breach history in TicketHistory, resume ticket work cleanly
        String prevSummarySnapshot = ticket.getResolutionSummary() != null ? "Prev resolution: " + ticket.getResolutionSummary() : null;
        ticket.setStatus(TicketStatus.REOPENED);
        ticket.setReopenedAt(now);
        ticket.setReopenCount(ticket.getReopenCount() + 1);
        // Extend resolution deadline proportionally to ticket SLA minutes from reopen without erasing prior breach flags
        ticket.setResolutionDueAt(now.plusMinutes(ticket.getResolutionMinutesTarget()));

        HelpdeskTicket saved = ticketRepository.save(ticket);
        String reason = validator.sanitizePlainText(req.reason());
        recordHistory(
            saved,
            TicketHistoryAction.REOPENED,
            prevSummarySnapshot != null ? prevSummarySnapshot : TicketStatus.RESOLVED.name(),
            TicketStatus.REOPENED.name(),
            actor,
            reason
        );

        eventPublisher.publishEvent(new HelpdeskLifecycleEvent(
            HelpdeskLifecycleEvent.Kind.TICKET_REOPENED,
            saved.getId(),
            saved.getTicketNumber(),
            isConfidentialTicket(saved) ? "Ticket reopened" : saved.getSubject(),
            reason,
            isConfidentialTicket(saved),
            actor.getId(),
            actor.getEmail(),
            collectParticipantUserIds(saved),
            "reopen:" + saved.getReopenCount()
        ));

        return mapper.toTicketResponse(saved, now);
    }

    @Transactional
    public TicketResponse cancelTicket(
        UUID ticketId,
        TicketMutationRequests.ActionReasonRequest req,
        AuthUserPrincipal principal
    ) {
        HelpdeskTicket ticket = requireLockedWithDetails(ticketId);
        User actor = requireManagedActor(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);
        boolean isRequester = accessService.isRequester(ticket, actor, actorEmp);
        boolean isAdmin = accessService.isAdmin(actor.getRole());

        if (!isRequester && !isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the requester or authorized admin may cancel this ticket.");
        }
        if (req == null || req.reason() == null || validator.sanitizePlainText(req.reason()).isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A cancellation reason is required.");
        }
        validator.validateTransition(ticket.getStatus(), TicketStatus.CANCELLED);

        TicketStatus prev = ticket.getStatus();
        String reason = validator.sanitizePlainText(req.reason());
        ticket.setStatus(TicketStatus.CANCELLED);
        ticket.setCancellationReason(reason);
        ticket.setWaitingStartedAt(null);
        HelpdeskTicket saved = ticketRepository.save(ticket);

        recordHistory(saved, TicketHistoryAction.CANCELLED, prev.name(), TicketStatus.CANCELLED.name(), actor, reason);
        return mapper.toTicketResponse(saved, OffsetDateTime.now(clock));
    }

    public PageResponse<TicketMessageResponse> getMessages(UUID ticketId, int page, int size, AuthUserPrincipal principal) {
        HelpdeskTicket ticket = ticketRepository.findWithDetailsById(ticketId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Helpdesk ticket not found."));
        accessService.assertCanViewTicket(ticket, principal);

        User actor = accessService.requireUser(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);
        Set<UUID> groupIds = accessService.resolveEmployeeGroupIds(actorEmp);
        boolean isSupport = accessService.isAuthorizedSupportStaffForTicket(ticket, actor, actorEmp, groupIds);

        Set<MessageVisibility> visibilities = isSupport
            ? EnumSet.of(MessageVisibility.PARTICIPANTS, MessageVisibility.SUPPORT_ONLY)
            : EnumSet.of(MessageVisibility.PARTICIPANTS);

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
        Page<TicketMessage> msgs = messageRepository.findByTicket_IdAndVisibilityInOrderByCreatedAtAsc(ticket.getId(), visibilities, pageable);
        return PageResponse.from(msgs.map(mapper::toMessageResponse));
    }

    @Transactional
    public TicketMessageResponse postParticipantReply(
        UUID ticketId,
        TicketMutationRequests.PostMessageRequest req,
        AuthUserPrincipal principal
    ) {
        HelpdeskTicket ticket = requireLockedWithDetails(ticketId);
        accessService.assertCanViewTicket(ticket, principal);

        if (ticket.getStatus() == TicketStatus.CLOSED || ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot post replies on a closed or cancelled ticket.");
        }

        String sanitized = validator.sanitizePlainText(req.message());
        if (sanitized.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reply message must not be empty.");
        }

        User actor = requireManagedActor(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);
        Set<UUID> groupIds = accessService.resolveEmployeeGroupIds(actorEmp);
        boolean isSupport = accessService.isAuthorizedSupportStaffForTicket(ticket, actor, actorEmp, groupIds);
        boolean isRequester = accessService.isRequester(ticket, actor, actorEmp);
        OffsetDateTime now = OffsetDateTime.now(clock);

        TicketMessage msg = new TicketMessage();
        msg.setTicket(ticket);
        msg.setAuthor(actor);
        msg.setMessage(sanitized);
        msg.setMessageType(MessageType.REPLY);
        msg.setVisibility(MessageVisibility.PARTICIPANTS);
        TicketMessage savedMsg = messageRepository.save(msg);

        boolean requesterReplied = isRequester && !isSupport;
        if (requesterReplied) {
            if (ticket.getStatus() == TicketStatus.WAITING_FOR_EMPLOYEE) {
                handleSlaPauseResumeTransition(ticket, TicketStatus.WAITING_FOR_EMPLOYEE, TicketStatus.IN_PROGRESS, now);
                ticket.setStatus(TicketStatus.IN_PROGRESS);
                recordHistory(ticket, TicketHistoryAction.STATUS_CHANGED, TicketStatus.WAITING_FOR_EMPLOYEE.name(), TicketStatus.IN_PROGRESS.name(), actor, "Employee replied to inquiry");
            }
            ticketRepository.save(ticket);
            eventPublisher.publishEvent(new HelpdeskLifecycleEvent(
                HelpdeskLifecycleEvent.Kind.EMPLOYEE_REPLY_RECEIVED,
                ticket.getId(),
                ticket.getTicketNumber(),
                isConfidentialTicket(ticket) ? "Requester replied" : ticket.getSubject(),
                "Employee added a new reply",
                isConfidentialTicket(ticket),
                actor.getId(),
                actor.getEmail(),
                collectSupportUserIds(ticket),
                "rep:" + savedMsg.getId()
            ));
        } else {
            // Human support reply qualifies as First Response!
            if (ticket.getFirstRespondedAt() == null) {
                ticket.setFirstRespondedAt(now);
                ticket.setFirstResponseBreached(now.isAfter(ticket.getFirstResponseDueAt()));
            }
            if (req.requestAdditionalInfo() && EnumSet.of(TicketStatus.OPEN, TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.REOPENED).contains(ticket.getStatus())) {
                TicketStatus prev = ticket.getStatus();
                handleSlaPauseResumeTransition(ticket, prev, TicketStatus.WAITING_FOR_EMPLOYEE, now);
                ticket.setStatus(TicketStatus.WAITING_FOR_EMPLOYEE);
                recordHistory(ticket, TicketHistoryAction.STATUS_CHANGED, prev.name(), TicketStatus.WAITING_FOR_EMPLOYEE.name(), actor, "Support requested additional information");
            } else if (ticket.getStatus() == TicketStatus.OPEN || ticket.getStatus() == TicketStatus.ASSIGNED || ticket.getStatus() == TicketStatus.REOPENED) {
                TicketStatus prev = ticket.getStatus();
                ticket.setStatus(TicketStatus.IN_PROGRESS);
                recordHistory(ticket, TicketHistoryAction.STATUS_CHANGED, prev.name(), TicketStatus.IN_PROGRESS.name(), actor, "Support responded to ticket");
            }
            ticketRepository.save(ticket);
            if (ticket.getRequester().getUser() != null) {
                eventPublisher.publishEvent(new HelpdeskLifecycleEvent(
                    req.requestAdditionalInfo() ? HelpdeskLifecycleEvent.Kind.INFO_REQUESTED : HelpdeskLifecycleEvent.Kind.SUPPORT_REPLY_RECEIVED,
                    ticket.getId(),
                    ticket.getTicketNumber(),
                    isConfidentialTicket(ticket) ? "Support response received" : ticket.getSubject(),
                    req.requestAdditionalInfo() ? "Additional information requested on your ticket" : "Support team replied to your ticket",
                    isConfidentialTicket(ticket),
                    actor.getId(),
                    actor.getEmail(),
                    List.of(ticket.getRequester().getUser().getId()),
                    "rep:" + savedMsg.getId()
                ));
            }
        }

        return mapper.toMessageResponse(savedMsg);
    }

    @Transactional
    public TicketMessageResponse postInternalNote(
        UUID ticketId,
        TicketMutationRequests.PostMessageRequest req,
        AuthUserPrincipal principal
    ) {
        HelpdeskTicket ticket = ticketRepository.findWithDetailsById(ticketId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Helpdesk ticket not found."));
        accessService.assertCanManageAsSupport(ticket, principal);

        String sanitized = validator.sanitizePlainText(req.message());
        if (sanitized.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Internal note must not be empty.");
        }
        User actor = requireManagedActor(principal);

        TicketMessage note = new TicketMessage();
        note.setTicket(ticket);
        note.setAuthor(actor);
        note.setMessage(sanitized);
        note.setMessageType(MessageType.INTERNAL_NOTE);
        note.setVisibility(MessageVisibility.SUPPORT_ONLY);

        // Internal notes NEVER count as first response and NEVER trigger employee notifications!
        return mapper.toMessageResponse(messageRepository.save(note));
    }

    @Transactional
    public TicketAttachmentResponse uploadAttachment(
        UUID ticketId,
        UUID messageId,
        MultipartFile file,
        AuthUserPrincipal principal
    ) {
        HelpdeskTicket ticket = ticketRepository.findWithDetailsById(ticketId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Helpdesk ticket not found."));
        accessService.assertCanViewTicket(ticket, principal);

        User actor = requireManagedActor(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);
        Set<UUID> groupIds = accessService.resolveEmployeeGroupIds(actorEmp);
        boolean isSupport = accessService.isAuthorizedSupportStaffForTicket(ticket, actor, actorEmp, groupIds);

        TicketMessage msgRef = null;
        if (messageId != null) {
            msgRef = messageRepository.findById(messageId)
                .filter(m -> m.getTicket().getId().equals(ticket.getId()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Referenced ticket message not found."));
            if (msgRef.getVisibility() == MessageVisibility.SUPPORT_ONLY && !isSupport) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Cannot attach files to internal support notes.");
            }
        }

        DocumentStorageService.StoredDocumentFile stored = storageService.storeHelpdeskAttachment(file, properties.getMaxAttachmentSizeBytes());

        TicketAttachment att = new TicketAttachment();
        att.setTicket(ticket);
        att.setMessageReference(msgRef);
        att.setUploadedBy(actor);
        att.setOriginalFileName(stored.originalFileName());
        att.setStorageReference(stored.internalStorageKey());
        att.setContentType(stored.contentType());
        att.setFileSize(stored.fileSize());
        att.setChecksum(stored.checksum());
        att.setScanNote(stored.scanNote());

        return mapper.toAttachmentResponse(attachmentRepository.save(att));
    }

    public List<TicketAttachmentResponse> listAttachments(UUID ticketId, AuthUserPrincipal principal) {
        HelpdeskTicket ticket = ticketRepository.findWithDetailsById(ticketId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Helpdesk ticket not found."));
        accessService.assertCanViewTicket(ticket, principal);

        User actor = accessService.requireUser(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);
        Set<UUID> groupIds = accessService.resolveEmployeeGroupIds(actorEmp);
        boolean isSupport = accessService.isAuthorizedSupportStaffForTicket(ticket, actor, actorEmp, groupIds);

        return attachmentRepository.findByTicket_IdOrderByCreatedAtAsc(ticket.getId()).stream()
            .filter(a -> isSupport
                || a.getMessageReference() == null
                || a.getMessageReference().getVisibility() == MessageVisibility.PARTICIPANTS)
            .map(mapper::toAttachmentResponse)
            .toList();
    }

    public AttachmentDownloadPayload downloadAttachment(UUID ticketId, UUID attachmentId, AuthUserPrincipal principal) {
        HelpdeskTicket ticket = ticketRepository.findWithDetailsById(ticketId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Helpdesk ticket not found."));
        accessService.assertCanViewTicket(ticket, principal);

        TicketAttachment att = attachmentRepository.findWithDetailsByIdAndTicket_Id(attachmentId, ticketId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Attachment not found."));

        User actor = accessService.requireUser(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);
        Set<UUID> groupIds = accessService.resolveEmployeeGroupIds(actorEmp);
        boolean isSupport = accessService.isAuthorizedSupportStaffForTicket(ticket, actor, actorEmp, groupIds);

        if (att.getMessageReference() != null
            && att.getMessageReference().getVisibility() == MessageVisibility.SUPPORT_ONLY
            && !isSupport) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Internal note attachments are restricted to authorized support staff.");
        }

        Resource resource = storageService.loadAsResource(att.getStorageReference());
        return new AttachmentDownloadPayload(att.getOriginalFileName(), att.getContentType(), att.getFileSize(), resource);
    }

    public List<TicketHistoryResponse> getTicketHistory(UUID ticketId, AuthUserPrincipal principal) {
        HelpdeskTicket ticket = ticketRepository.findWithDetailsById(ticketId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Helpdesk ticket not found."));
        accessService.assertCanManageAsSupport(ticket, principal);
        return historyRepository.findByTicket_IdOrderByPerformedAtDesc(ticket.getId()).stream()
            .map(mapper::toHistoryResponse)
            .toList();
    }

    @Transactional
    public TicketFeedbackResponse submitFeedback(
        UUID ticketId,
        TicketMutationRequests.SubmitFeedbackRequest req,
        AuthUserPrincipal principal
    ) {
        HelpdeskTicket ticket = ticketRepository.findWithDetailsById(ticketId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Helpdesk ticket not found."));
        User actor = requireManagedActor(principal);
        Employee actorEmp = accessService.resolveCurrentEmployee(principal);

        if (!accessService.isRequester(ticket, actor, actorEmp)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the requesting employee may submit ticket satisfaction feedback.");
        }
        if (ticket.getStatus() != TicketStatus.RESOLVED && ticket.getStatus() != TicketStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Feedback can be submitted only after ticket resolution or closure.");
        }
        if (feedbackRepository.existsByTicket_Id(ticket.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "Satisfaction feedback has already been submitted for this ticket.");
        }

        TicketFeedback fb = new TicketFeedback();
        fb.setTicket(ticket);
        fb.setSubmittedBy(actor);
        fb.setRating(req.rating());
        fb.setComments(req.comments() != null ? validator.sanitizePlainText(req.comments()) : null);
        fb.setSubmittedAt(OffsetDateTime.now(clock));

        TicketFeedback saved = feedbackRepository.save(fb);
        recordHistory(
            ticket,
            TicketHistoryAction.FEEDBACK_SUBMITTED,
            null,
            "Rating " + req.rating() + "/5",
            actor,
            "Satisfaction rating submitted by requester"
        );
        return mapper.toFeedbackResponse(saved);
    }

    public TicketFeedbackResponse getFeedback(UUID ticketId, AuthUserPrincipal principal) {
        HelpdeskTicket ticket = ticketRepository.findWithDetailsById(ticketId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Helpdesk ticket not found."));
        accessService.assertCanViewTicket(ticket, principal);
        TicketFeedback fb = feedbackRepository.findWithDetailsByTicket_Id(ticket.getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No feedback submitted for this ticket yet."));
        return mapper.toFeedbackResponse(fb);
    }

    private void handleSlaPauseResumeTransition(HelpdeskTicket ticket, TicketStatus from, TicketStatus to, OffsetDateTime now) {
        if (!ticket.isSlaPauseOnWaiting()) {
            return;
        }
        if (to == TicketStatus.WAITING_FOR_EMPLOYEE && from != TicketStatus.WAITING_FOR_EMPLOYEE) {
            ticket.setWaitingStartedAt(now);
        } else if (from == TicketStatus.WAITING_FOR_EMPLOYEE && to != TicketStatus.WAITING_FOR_EMPLOYEE && ticket.getWaitingStartedAt() != null) {
            long pausedSecs = Math.max(0L, Duration.between(ticket.getWaitingStartedAt(), now).getSeconds());
            ticket.setTotalPausedSeconds(ticket.getTotalPausedSeconds() + pausedSecs);
            if (ticket.getFirstRespondedAt() == null) {
                ticket.setFirstResponseDueAt(ticket.getFirstResponseDueAt().plusSeconds(pausedSecs));
            }
            ticket.setResolutionDueAt(ticket.getResolutionDueAt().plusSeconds(pausedSecs));
            ticket.setWaitingStartedAt(null);
        }
    }

    private Employee resolveRequester(CreateTicketRequest req, User actor, AuthUserPrincipal principal) {
        if (req.onBehalfOfEmployeeId() != null) {
            accessService.requireAdminRole(principal);
            return employeeRepository.findWithDetailsById(req.onBehalfOfEmployeeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Target employee not found."));
        }
        return accessService.requireCurrentEmployee(principal);
    }

    private void validateRelatedEntityOwnership(
        RelatedEntityType type,
        UUID refId,
        Employee requester,
        AuthUserPrincipal principal
    ) {
        if (type == null && refId == null) {
            return;
        }
        if (type == null || refId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Both relatedEntityType and relatedEntityId must be specified together.");
        }

        switch (type) {
            case ATTENDANCE_RECORD -> {
                AttendanceRecordRepository repo = attendanceRepoProvider.getIfAvailable();
                if (repo != null) {
                    AttendanceRecord rec = repo.findWithDetailsById(refId)
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Referenced attendance record not found."));
                    if (!rec.getEmployee().getId().equals(requester.getId())) {
                        throw new ApiException(HttpStatus.FORBIDDEN, "You may only reference your own attendance records.");
                    }
                }
            }
            case LEAVE_REQUEST -> {
                LeaveRequestRepository repo = leaveRepoProvider.getIfAvailable();
                if (repo != null) {
                    LeaveRequest lr = repo.findWithDetailsById(refId)
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Referenced leave request not found."));
                    if (!lr.getEmployee().getId().equals(requester.getId())) {
                        throw new ApiException(HttpStatus.FORBIDDEN, "You may only reference your own leave requests.");
                    }
                }
            }
            case PAYROLL_RECORD -> {
                PayrollRecordRepository repo = payrollRecordRepoProvider.getIfAvailable();
                if (repo != null) {
                    PayrollRecord pr = repo.findWithDetailsById(refId)
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Referenced payroll record not found."));
                    if (!pr.getEmployee().getId().equals(requester.getId())) {
                        throw new ApiException(HttpStatus.FORBIDDEN, "You may only reference your own payroll records.");
                    }
                }
            }
            case PAYSLIP -> {
                PayslipRepository repo = payslipRepoProvider.getIfAvailable();
                if (repo != null) {
                    Payslip ps = repo.findWithDetailsById(refId)
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Referenced payslip not found."));
                    if (!ps.getEmployee().getId().equals(requester.getId())) {
                        throw new ApiException(HttpStatus.FORBIDDEN, "You may only reference your own payslips.");
                    }
                }
            }
            case DOCUMENT -> {
                DocumentRepository repo = documentRepoProvider.getIfAvailable();
                DocumentAccessService docAccess = documentAccessProvider.getIfAvailable();
                if (repo != null) {
                    Document doc = repo.findWithDetailsById(refId)
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Referenced document not found."));
                    boolean ownsDoc = doc.getOwnerEmployee() != null && doc.getOwnerEmployee().getId().equals(requester.getId());
                    boolean allowedDoc = docAccess != null && docAccess.canViewDocument(doc, principal, requester);
                    if (!ownsDoc && !allowedDoc) {
                        throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to reference this document.");
                    }
                }
            }
        }
    }

    private SLAPolicy resolveSlaPolicy(TicketCategory category, TicketPriority priority) {
        if (category.getSlaPolicy() != null && category.getSlaPolicy().isActive() && category.getSlaPolicy().getPriority() == priority) {
            return category.getSlaPolicy();
        }
        SLAPolicy byPriority = slaPolicyRepository.findFirstByPriorityAndActiveTrueOrderByCreatedAtAsc(priority).orElse(null);
        return byPriority != null ? byPriority : category.getSlaPolicy();
    }

    private int defaultFirstResponseMinutes(TicketPriority p) {
        return switch (p) {
            case LOW -> 24 * 60;
            case MEDIUM -> 8 * 60;
            case HIGH -> 2 * 60;
            case URGENT -> 30;
        };
    }

    private int defaultResolutionMinutes(TicketPriority p) {
        return switch (p) {
            case LOW -> 72 * 60;
            case MEDIUM -> 48 * 60;
            case HIGH -> 24 * 60;
            case URGENT -> 4 * 60;
        };
    }

    private HelpdeskTicket requireLockedWithDetails(UUID id) {
        HelpdeskTicket locked = ticketRepository.findLockedById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Helpdesk ticket not found."));
        return ticketRepository.findWithDetailsById(locked.getId()).orElse(locked);
    }

    private User requireManagedActor(AuthUserPrincipal principal) {
        User u = accessService.requireUser(principal);
        return userRepository.findById(u.getId()).orElse(u);
    }

    private void recordHistory(HelpdeskTicket ticket, TicketHistoryAction action, String prev, String next, User actor, String reason) {
        TicketHistory h = new TicketHistory();
        h.setTicket(ticket);
        h.setAction(action);
        h.setPreviousValue(prev);
        h.setNewValue(next);
        h.setPerformedBy(actor);
        h.setReason(reason);
        h.setPerformedAt(OffsetDateTime.now(clock));
        historyRepository.save(h);
    }

    private String generateUniqueTicketNumber(OffsetDateTime now) {
        int year = now.atZoneSameInstant(ZoneId.of(properties.getTimezone())).getYear();
        TicketSequence seq = sequenceRepository.findLockedByYear(year).orElse(null);
        long num;
        if (seq != null) {
            num = seq.getNextSeq();
            seq.setNextSeq(num + 1L);
            sequenceRepository.save(seq);
        } else {
            TicketSequence created = new TicketSequence();
            created.setSeqYear(year);
            created.setNextSeq(2L);
            sequenceRepository.save(created);
            num = FALLBACK_SEQ.getAndIncrement();
        }
        String candidate = String.format("HD-%d-%06d", year, num);
        while (ticketRepository.existsByTicketNumberIgnoreCase(candidate)) {
            num = FALLBACK_SEQ.incrementAndGet();
            candidate = String.format("HD-%d-%06d", year, num);
        }
        return candidate;
    }

    private List<UUID> collectParticipantUserIds(HelpdeskTicket ticket) {
        Set<UUID> ids = new LinkedHashSet<>();
        if (ticket.getRequester().getUser() != null) {
            ids.add(ticket.getRequester().getUser().getId());
        }
        ids.addAll(collectSupportUserIds(ticket));
        return List.copyOf(ids);
    }

    private List<UUID> collectSupportUserIds(HelpdeskTicket ticket) {
        Set<UUID> ids = new LinkedHashSet<>();
        if (ticket.getAssignedTo() != null && ticket.getAssignedTo().getUser() != null) {
            ids.add(ticket.getAssignedTo().getUser().getId());
        }
        if (ticket.getAssignedGroup() != null) {
            ids.addAll(accessService.collectGroupNotificationUserIds(ticket.getAssignedGroup()));
        }
        return List.copyOf(ids);
    }

    private boolean isConfidentialTicket(HelpdeskTicket ticket) {
        return ticket.getConfidentialityLevel() == ConfidentialityLevel.CONFIDENTIAL_PAYROLL
            || ticket.getConfidentialityLevel() == ConfidentialityLevel.RESTRICTED_HR;
    }

    private String resolveNavigationPath(RelatedEntityType type) {
        if (type == null) return null;
        return switch (type) {
            case ATTENDANCE_RECORD -> "/attendance";
            case LEAVE_REQUEST -> "/leave-approval";
            case PAYROLL_RECORD, PAYSLIP -> "/payroll";
            case DOCUMENT -> "/documents";
        };
    }

    private List<UUID> findActiveUserIds(Role... roles) {
        return userRepository.findByRoleInAndStatus(List.of(roles), AccountStatus.ACTIVE).stream()
            .map(User::getId)
            .toList();
    }

    private List<UUID> distinctList(List<UUID> list) {
        return List.copyOf(new LinkedHashSet<>(list));
    }

    public record AttachmentDownloadPayload(
        String fileName,
        String contentType,
        long fileSize,
        Resource resource
    ) {
    }
}
