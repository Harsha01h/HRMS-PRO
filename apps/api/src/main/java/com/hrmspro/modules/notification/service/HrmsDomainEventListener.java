package com.hrmspro.modules.notification.service;

import com.hrmspro.modules.dashboard.domain.ActivityEvent;
import com.hrmspro.modules.dashboard.domain.ActivityEventType;
import com.hrmspro.modules.dashboard.repository.ActivityEventRepository;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.notification.domain.NotificationType;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.AttendanceCorrectedEvent;
import com.hrmspro.shared.events.DepartmentUpdatedEvent;
import com.hrmspro.shared.events.DocumentLifecycleEvent;
import com.hrmspro.shared.events.EmployeeCreatedEvent;
import com.hrmspro.shared.events.HelpdeskLifecycleEvent;
import com.hrmspro.shared.events.EmployeeStatusChangedEvent;
import com.hrmspro.shared.events.LeaveLifecycleEvent;
import com.hrmspro.shared.events.PayrollLifecycleEvent;
import com.hrmspro.shared.events.RecruitmentLifecycleEvent;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class HrmsDomainEventListener {

    private final NotificationService notificationService;
    private final ActivityEventRepository activityEventRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final Clock clock;

    public HrmsDomainEventListener(
        NotificationService notificationService,
        ActivityEventRepository activityEventRepository,
        UserRepository userRepository,
        EmployeeRepository employeeRepository,
        Clock clock
    ) {
        this.notificationService = notificationService;
        this.activityEventRepository = activityEventRepository;
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onEmployeeCreated(EmployeeCreatedEvent event) {
        UUID deptId = resolveDepartmentId(event.employeeId());
        recordActivity(
            ActivityEventType.EMPLOYEE_CREATED,
            "New employee onboarded",
            event.employeeName() + " (" + event.employeeCode() + ") joined "
                + (event.departmentName() != null ? event.departmentName() : "the organization") + ".",
            event.actorUserId(),
            event.actorName(),
            event.employeeId(),
            deptId,
            "EMPLOYEE",
            event.employeeId(),
            "/employees",
            "act:emp-created:" + event.idempotencyKey()
        );

        for (User admin : findActiveHrAdmins()) {
            if (event.actorUserId() != null && event.actorUserId().equals(admin.getId())) {
                continue;
            }
            notificationService.createNotificationIfAbsent(
                admin,
                "New employee added",
                event.employeeName() + " (" + event.employeeCode() + ") was added to "
                    + (event.departmentName() != null ? event.departmentName() : "Unassigned") + ".",
                NotificationType.EMPLOYEE_CREATED,
                "EMPLOYEE",
                event.employeeId(),
                "/employees",
                "notif:emp-created:" + event.idempotencyKey()
            );
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onEmployeeStatusChanged(EmployeeStatusChangedEvent event) {
        UUID deptId = resolveDepartmentId(event.employeeId());
        recordActivity(
            ActivityEventType.EMPLOYEE_STATUS_CHANGED,
            "Employee status updated",
            event.employeeName() + " (" + event.employeeCode() + ") moved from "
                + event.previousStatus() + " to " + event.newStatus() + ".",
            event.actorUserId(),
            event.actorName(),
            event.employeeId(),
            deptId,
            "EMPLOYEE",
            event.employeeId(),
            "/employees",
            "act:emp-status:" + event.idempotencyKey()
        );

        if (event.employeeUserId() != null && !"INACTIVE".equals(event.newStatus())
            && !"TERMINATED".equals(event.newStatus())) {
            userRepository.findById(event.employeeUserId()).ifPresent(empUser ->
                notificationService.createNotificationIfAbsent(
                    empUser,
                    "Employment status updated",
                    "Your employment status was updated to " + event.newStatus() + ".",
                    NotificationType.EMPLOYEE_STATUS_CHANGED,
                    "EMPLOYEE",
                    event.employeeId(),
                    "/my-profile",
                    "notif:emp-status:" + event.idempotencyKey()
                )
            );
        }

        for (User admin : findActiveHrAdmins()) {
            if (event.actorUserId() != null && event.actorUserId().equals(admin.getId())) {
                continue;
            }
            notificationService.createNotificationIfAbsent(
                admin,
                "Employee status changed",
                event.employeeName() + " (" + event.employeeCode() + ") is now " + event.newStatus() + ".",
                NotificationType.EMPLOYEE_STATUS_CHANGED,
                "EMPLOYEE",
                event.employeeId(),
                "/employees",
                "notif:emp-status-hr:" + event.idempotencyKey()
            );
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onDepartmentUpdated(DepartmentUpdatedEvent event) {
        ActivityEventType type = event.created()
            ? ActivityEventType.DEPARTMENT_CREATED
            : ActivityEventType.DEPARTMENT_UPDATED;
        String title = event.created() ? "Department created" : "Department updated";
        String desc = event.departmentName() + " (" + event.departmentCode() + ") "
            + (event.created()
                ? "was created."
                : event.headChanged() ? "updated leadership assignment." : "details were updated.");

        recordActivity(
            type,
            title,
            desc,
            event.actorUserId(),
            event.actorName(),
            null,
            event.departmentId(),
            "DEPARTMENT",
            event.departmentId(),
            "/departments",
            "act:dept:" + event.idempotencyKey()
        );

        if (event.headChanged()) {
            if (event.newHeadUserId() != null) {
                userRepository.findById(event.newHeadUserId()).ifPresent(newHead ->
                    notificationService.createNotificationIfAbsent(
                        newHead,
                        "Department head assignment",
                        "You were assigned as head of " + event.departmentName() + " (" + event.departmentCode() + ").",
                        NotificationType.DEPARTMENT_UPDATED,
                        "DEPARTMENT",
                        event.departmentId(),
                        "/departments",
                        "notif:dept-new-head:" + event.idempotencyKey()
                    )
                );
            }
            if (event.previousHeadUserId() != null && !event.previousHeadUserId().equals(event.newHeadUserId())) {
                userRepository.findById(event.previousHeadUserId()).ifPresent(prevHead ->
                    notificationService.createNotificationIfAbsent(
                        prevHead,
                        "Department leadership change",
                        "Department head assignment for " + event.departmentName() + " (" + event.departmentCode() + ") was updated.",
                        NotificationType.DEPARTMENT_UPDATED,
                        "DEPARTMENT",
                        event.departmentId(),
                        "/departments",
                        "notif:dept-prev-head:" + event.idempotencyKey()
                    )
                );
            }
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAttendanceCorrected(AttendanceCorrectedEvent event) {
        UUID deptId = resolveDepartmentId(event.employeeId());
        recordActivity(
            ActivityEventType.ATTENDANCE_CORRECTED,
            "Attendance regularized",
            event.employeeName() + " (" + event.employeeCode() + ") attendance for "
                + event.attendanceDate() + " was updated to " + event.status() + ".",
            event.actorUserId(),
            event.actorName(),
            event.employeeId(),
            deptId,
            "ATTENDANCE",
            event.recordId(),
            "/attendance",
            "act:att-corr:" + event.idempotencyKey()
        );

        if (event.employeeUserId() != null) {
            userRepository.findById(event.employeeUserId()).ifPresent(empUser ->
                notificationService.createNotificationIfAbsent(
                    empUser,
                    "Attendance record updated",
                    "HR regularized your attendance for " + event.attendanceDate() + " to " + event.status() + ".",
                    NotificationType.ATTENDANCE_CORRECTED,
                    "ATTENDANCE",
                    event.recordId(),
                    "/attendance",
                    "notif:att-corr:" + event.idempotencyKey()
                )
            );
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onLeaveLifecycle(LeaveLifecycleEvent event) {
        UUID deptId = resolveDepartmentId(event.employeeId());
        String dateSpan = event.startDate().equals(event.endDate())
            ? event.startDate().toString()
            : event.startDate() + " to " + event.endDate();

        switch (event.action()) {
            case REQUESTED -> {
                recordActivity(
                    ActivityEventType.LEAVE_REQUESTED,
                    "Leave request submitted",
                    event.employeeName() + " (" + event.employeeCode() + ") submitted a "
                        + event.leaveTypeName() + " request for " + dateSpan + ".",
                    event.actorUserId(),
                    event.actorName(),
                    event.employeeId(),
                    deptId,
                    "LEAVE",
                    event.leaveRequestId(),
                    "/leave",
                    "act:leave-req:" + event.idempotencyKey()
                );

                for (User reviewer : resolveAuthorizedLeaveReviewers(event)) {
                    String route = reviewer.getRole() == Role.SENIOR_MANAGER ? "/leave-approval" : "/leave";
                    notificationService.createNotificationIfAbsent(
                        reviewer,
                        "Leave approval pending",
                        event.employeeName() + " (" + event.employeeCode() + ") requested "
                            + event.leaveTypeName() + " for " + dateSpan + ".",
                        NotificationType.LEAVE_REQUESTED,
                        "LEAVE",
                        event.leaveRequestId(),
                        route,
                        "notif:leave-req:" + event.idempotencyKey()
                    );
                }
            }
            case APPROVED -> {
                recordActivity(
                    ActivityEventType.LEAVE_APPROVED,
                    "Leave request approved",
                    event.leaveTypeName() + " for " + event.employeeName() + " (" + dateSpan + ") was approved.",
                    event.actorUserId(),
                    event.actorName(),
                    event.employeeId(),
                    deptId,
                    "LEAVE",
                    event.leaveRequestId(),
                    "/leave",
                    "act:leave-app:" + event.idempotencyKey()
                );

                notifyLeaveOwner(
                    event,
                    "Leave request approved",
                    "Your " + event.leaveTypeName() + " request for " + dateSpan + " was approved.",
                    NotificationType.LEAVE_APPROVED,
                    "notif:leave-app:" + event.idempotencyKey()
                );
            }
            case REJECTED -> {
                recordActivity(
                    ActivityEventType.LEAVE_REJECTED,
                    "Leave request rejected",
                    event.leaveTypeName() + " for " + event.employeeName() + " (" + dateSpan + ") was declined.",
                    event.actorUserId(),
                    event.actorName(),
                    event.employeeId(),
                    deptId,
                    "LEAVE",
                    event.leaveRequestId(),
                    "/leave",
                    "act:leave-rej:" + event.idempotencyKey()
                );

                notifyLeaveOwner(
                    event,
                    "Leave request declined",
                    "Your " + event.leaveTypeName() + " request for " + dateSpan + " was rejected. Open Leave history to review comments.",
                    NotificationType.LEAVE_REJECTED,
                    "notif:leave-rej:" + event.idempotencyKey()
                );
            }
            case CANCELLED -> {
                recordActivity(
                    ActivityEventType.LEAVE_CANCELLED,
                    "Leave request cancelled",
                    event.leaveTypeName() + " for " + event.employeeName() + " (" + dateSpan + ") was cancelled.",
                    event.actorUserId(),
                    event.actorName(),
                    event.employeeId(),
                    deptId,
                    "LEAVE",
                    event.leaveRequestId(),
                    "/leave",
                    "act:leave-can:" + event.idempotencyKey()
                );

                if (event.actorUserId() != null && event.actorUserId().equals(event.employeeUserId())) {
                    for (User reviewer : resolveAuthorizedLeaveReviewers(event)) {
                        String route = reviewer.getRole() == Role.SENIOR_MANAGER ? "/leave-approval" : "/leave";
                        notificationService.createNotificationIfAbsent(
                            reviewer,
                            "Leave request cancelled",
                            event.employeeName() + " cancelled their " + event.leaveTypeName() + " request (" + dateSpan + ").",
                            NotificationType.LEAVE_CANCELLED,
                            "LEAVE",
                            event.leaveRequestId(),
                            route,
                            "notif:leave-can-rev:" + event.idempotencyKey()
                        );
                    }
                } else {
                    notifyLeaveOwner(
                        event,
                        "Leave request cancelled",
                        "Your " + event.leaveTypeName() + " request (" + dateSpan + ") was cancelled.",
                        NotificationType.LEAVE_CANCELLED,
                        "notif:leave-can-emp:" + event.idempotencyKey()
                    );
                }
            }
        }
    }

    private void notifyLeaveOwner(
        LeaveLifecycleEvent event,
        String title,
        String message,
        NotificationType type,
        String dedupKey
    ) {
        if (event.employeeUserId() == null) {
            return;
        }
        userRepository.findById(event.employeeUserId()).ifPresent(empUser -> {
            String route = empUser.getRole() == Role.SENIOR_MANAGER ? "/leave-approval" : "/leave";
            notificationService.createNotificationIfAbsent(
                empUser,
                title,
                message,
                type,
                "LEAVE",
                event.leaveRequestId(),
                route,
                dedupKey
            );
        });
    }

    private List<User> resolveAuthorizedLeaveReviewers(LeaveLifecycleEvent event) {
        Map<UUID, User> reviewers = new LinkedHashMap<>();

        if (event.reportingManagerUserId() != null
            && !event.reportingManagerUserId().equals(event.employeeUserId())) {
            userRepository.findById(event.reportingManagerUserId())
                .filter(u -> u.getStatus() == AccountStatus.ACTIVE)
                .ifPresent(u -> reviewers.put(u.getId(), u));
        }

        if (event.departmentHeadUserId() != null
            && !event.departmentHeadUserId().equals(event.employeeUserId())) {
            userRepository.findById(event.departmentHeadUserId())
                .filter(u -> u.getStatus() == AccountStatus.ACTIVE)
                .ifPresent(u -> reviewers.put(u.getId(), u));
        }

        if (reviewers.isEmpty()) {
            for (User hr : findActiveHrAdmins()) {
                if (!hr.getId().equals(event.employeeUserId())) {
                    reviewers.put(hr.getId(), hr);
                }
            }
        }

        return List.copyOf(reviewers.values());
    }

    private List<User> findActiveHrAdmins() {
        return userRepository.findByRoleInAndStatus(List.of(Role.HR_ADMIN), AccountStatus.ACTIVE);
    }

    private UUID resolveDepartmentId(UUID employeeId) {
        if (employeeId == null) {
            return null;
        }
        return employeeRepository.findWithDetailsById(employeeId)
            .map(e -> e.getDepartment() != null ? e.getDepartment().getId() : null)
            .orElse(null);
    }

    private void recordActivity(
        ActivityEventType type,
        String title,
        String description,
        UUID actorUserId,
        String actorName,
        UUID targetEmployeeId,
        UUID departmentId,
        String entityType,
        UUID entityId,
        String actionUrl,
        String deduplicationKey
    ) {
        if (deduplicationKey != null && activityEventRepository.existsByDeduplicationKey(deduplicationKey)) {
            return;
        }
        ActivityEvent event = new ActivityEvent();
        event.setEventType(type);
        event.setTitle(title);
        event.setDescription(description);
        event.setActorUserId(actorUserId);
        event.setActorName(actorName);
        event.setTargetEmployeeId(targetEmployeeId);
        event.setDepartmentId(departmentId);
        event.setRelatedEntityType(entityType);
        event.setRelatedEntityId(entityId);
        event.setActionUrl(actionUrl);
        event.setDeduplicationKey(deduplicationKey);
        event.setOccurredAt(OffsetDateTime.now(clock));
        activityEventRepository.save(event);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPayrollLifecycle(PayrollLifecycleEvent event) {
        String period = String.format("%02d/%d", event.payrollMonth(), event.payrollYear());
        String dedupBase = event.kind().name().toLowerCase() + ":" + event.payrollRunId();

        if (event.kind() == PayrollLifecycleEvent.Kind.CALCULATED) {
            recordActivity(
                ActivityEventType.PAYROLL_CALCULATED,
                "Payroll run calculated",
                "Payroll run for " + period + " has been calculated and awaits Super Admin approval.",
                event.actorUserId(),
                event.actorEmail(),
                null,
                null,
                "PAYROLL_RUN",
                event.payrollRunId(),
                "/payroll",
                "act:payroll:" + dedupBase
            );
            notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "Payroll review required",
                "Payroll run for " + period + " is calculated and ready for Super Admin approval.",
                NotificationType.PAYROLL_REVIEW_REQUIRED,
                "PAYROLL_RUN",
                event.payrollRunId(),
                "/payroll",
                "notif:payroll:" + dedupBase
            );
        } else if (event.kind() == PayrollLifecycleEvent.Kind.APPROVED) {
            recordActivity(
                ActivityEventType.PAYROLL_APPROVED,
                "Payroll run approved",
                "Payroll run for " + period + " was approved and is ready for finalization.",
                event.actorUserId(),
                event.actorEmail(),
                null,
                null,
                "PAYROLL_RUN",
                event.payrollRunId(),
                "/payroll",
                "act:payroll:" + dedupBase
            );
            notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "Payroll run approved",
                "Payroll run for " + period + " has been approved.",
                NotificationType.PAYROLL_APPROVED,
                "PAYROLL_RUN",
                event.payrollRunId(),
                "/payroll",
                "notif:payroll:" + dedupBase
            );
        } else if (event.kind() == PayrollLifecycleEvent.Kind.FINALIZED) {
            recordActivity(
                ActivityEventType.PAYROLL_FINALIZED,
                "Payroll run finalized",
                "Payroll run for " + period + " has been finalized and locked.",
                event.actorUserId(),
                event.actorEmail(),
                null,
                null,
                "PAYROLL_RUN",
                event.payrollRunId(),
                "/payroll",
                "act:payroll:" + dedupBase
            );
            notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "Payroll finalized",
                "Payroll run for " + period + " has been finalized and locked.",
                NotificationType.PAYROLL_FINALIZED,
                "PAYROLL_RUN",
                event.payrollRunId(),
                "/payroll",
                "notif:payroll:" + dedupBase
            );
        } else if (event.kind() == PayrollLifecycleEvent.Kind.PAYSLIPS_PUBLISHED) {
            notifyUsersByIds(
                event.recipientUserIds(),
                null,
                "Payslip available",
                "Your payslip for " + period + " has been published.",
                NotificationType.PAYSLIP_PUBLISHED,
                "PAYROLL_RUN",
                event.payrollRunId(),
                "/payroll",
                "notif:payslip:" + dedupBase
            );
        } else if (event.kind() == PayrollLifecycleEvent.Kind.FAILED) {
            notifyUsersByIds(
                event.recipientUserIds(),
                null,
                "Payroll processing failed",
                "Payroll processing for " + period + " failed and requires attention.",
                NotificationType.PAYROLL_FAILED,
                "PAYROLL_RUN",
                event.payrollRunId(),
                "/payroll",
                "notif:payroll:" + dedupBase
            );
        }
    }

    private void notifyUsersByIds(
        List<UUID> recipientUserIds,
        UUID excludedActorId,
        String title,
        String message,
        NotificationType type,
        String entityType,
        UUID entityId,
        String actionUrl,
        String dedupKeyPrefix
    ) {
        if (recipientUserIds == null || recipientUserIds.isEmpty()) {
            return;
        }
        for (User recipient : userRepository.findAllById(recipientUserIds)) {
            if (recipient.getStatus() != AccountStatus.ACTIVE) {
                continue;
            }
            if (excludedActorId != null && excludedActorId.equals(recipient.getId())) {
                continue;
            }
            notificationService.createNotificationIfAbsent(
                recipient,
                title,
                message,
                type,
                entityType,
                entityId,
                actionUrl,
                dedupKeyPrefix + ":" + recipient.getId()
            );
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onRecruitmentLifecycle(RecruitmentLifecycleEvent event) {
        String dedupBase = event.kind().name().toLowerCase() + ":" + event.entityId();
        String ctx = event.titleContext() != null ? event.titleContext() : "Recruitment update";

        switch (event.kind()) {
            case INTERVIEW_SCHEDULED -> {
                recordActivity(
                    ActivityEventType.INTERVIEW_SCHEDULED,
                    "Interview scheduled",
                    "Interview scheduled for " + ctx + ".",
                    event.actorUserId(),
                    event.actorEmail(),
                    null,
                    null,
                    event.entityType(),
                    event.entityId(),
                    "/recruitment",
                    "act:rec:" + dedupBase
                );
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "Interview assigned & scheduled",
                    "You have been assigned to " + ctx + ".",
                    NotificationType.INTERVIEW_SCHEDULED,
                    event.entityType(),
                    event.entityId(),
                    "/recruitment",
                    "notif:rec:" + dedupBase
                );
            }
            case INTERVIEW_RESCHEDULED -> notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "Interview rescheduled",
                "An assigned interview (" + ctx + ") was rescheduled.",
                NotificationType.INTERVIEW_RESCHEDULED,
                event.entityType(),
                event.entityId(),
                "/recruitment",
                "notif:rec:" + dedupBase + ":" + OffsetDateTime.now(clock).toEpochSecond()
            );
            case INTERVIEW_CANCELLED -> notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "Interview cancelled",
                "An assigned interview (" + ctx + ") has been cancelled.",
                NotificationType.INTERVIEW_CANCELLED,
                event.entityType(),
                event.entityId(),
                "/recruitment",
                "notif:rec:" + dedupBase
            );
            case INTERVIEW_FEEDBACK_PENDING -> notifyUsersByIds(
                event.recipientUserIds(),
                null,
                "Interview feedback pending",
                "Please submit your interview scorecard for " + ctx + ".",
                NotificationType.INTERVIEW_FEEDBACK_PENDING,
                event.entityType(),
                event.entityId(),
                "/recruitment",
                "notif:rec:" + dedupBase
            );
            case OFFER_APPROVAL_REQUESTED -> notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "Offer approval requested",
                "Employment offer " + ctx + " requires review and approval.",
                NotificationType.OFFER_APPROVAL_REQUESTED,
                event.entityType(),
                event.entityId(),
                "/recruitment",
                "notif:rec:" + dedupBase
            );
            case OFFER_APPROVED -> {
                recordActivity(
                    ActivityEventType.OFFER_APPROVED,
                    "Job offer approved",
                    "Offer " + ctx + " has been approved for release.",
                    event.actorUserId(),
                    event.actorEmail(),
                    null,
                    null,
                    event.entityType(),
                    event.entityId(),
                    "/recruitment",
                    "act:rec:" + dedupBase
                );
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "Offer approved",
                    "Offer " + ctx + " has been approved.",
                    NotificationType.OFFER_APPROVED,
                    event.entityType(),
                    event.entityId(),
                    "/recruitment",
                    "notif:rec:" + dedupBase
                );
            }
            case OFFER_ACCEPTED -> notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "Candidate accepted offer",
                "Acceptance recorded for offer " + ctx + ". Ready for onboarding conversion.",
                NotificationType.OFFER_ACCEPTED,
                event.entityType(),
                event.entityId(),
                "/recruitment",
                "notif:rec:" + dedupBase
            );
            case CANDIDATE_HIRED -> {
                recordActivity(
                    ActivityEventType.CANDIDATE_HIRED,
                    "Candidate hired",
                    "Candidate onboarded: " + ctx + ".",
                    event.actorUserId(),
                    event.actorEmail(),
                    null,
                    null,
                    event.entityType(),
                    event.entityId(),
                    "/recruitment",
                    "act:rec:" + dedupBase
                );
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "Candidate successfully hired",
                    "Candidate onboarded as employee (" + ctx + ").",
                    NotificationType.CANDIDATE_HIRED,
                    event.entityType(),
                    event.entityId(),
                    "/recruitment",
                    "notif:rec:" + dedupBase
                );
            }
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onDocumentLifecycle(DocumentLifecycleEvent event) {
        String suffix = event.dedupSuffix() != null ? ":" + event.dedupSuffix() : "";
        String dedupBase = event.kind().name().toLowerCase() + ":" + event.entityId() + suffix;
        String ctx = event.titleContext() != null ? event.titleContext() : "Document update";

        switch (event.kind()) {
            case DOCUMENT_UPLOADED_FOR_VERIFICATION -> {
                recordActivity(
                    ActivityEventType.DOCUMENT_UPLOADED,
                    "Document pending verification",
                    ctx + " uploaded for verification.",
                    event.actorUserId(),
                    event.actorEmail(),
                    null,
                    null,
                    event.entityType(),
                    event.entityId(),
                    "/documents",
                    "act:doc:" + dedupBase
                );
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "Document uploaded for verification",
                    ctx + " requires HR verification review.",
                    NotificationType.DOCUMENT_UPLOADED_FOR_VERIFICATION,
                    event.entityType(),
                    event.entityId(),
                    "/documents",
                    "notif:doc:" + dedupBase
                );
            }
            case DOCUMENT_VERIFIED -> {
                recordActivity(
                    ActivityEventType.DOCUMENT_VERIFIED,
                    "Document verified",
                    ctx + " verified by HR.",
                    event.actorUserId(),
                    event.actorEmail(),
                    null,
                    null,
                    event.entityType(),
                    event.entityId(),
                    "/documents",
                    "act:doc:" + dedupBase
                );
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "Document verified",
                    ctx + " has been verified (" + (event.detailNote() != null ? event.detailNote() : "approved") + ").",
                    NotificationType.DOCUMENT_VERIFIED,
                    event.entityType(),
                    event.entityId(),
                    "/documents",
                    "notif:doc:" + dedupBase
                );
            }
            case DOCUMENT_REJECTED -> {
                recordActivity(
                    ActivityEventType.DOCUMENT_REJECTED,
                    "Document rejected",
                    ctx + " requires replacement upload.",
                    event.actorUserId(),
                    event.actorEmail(),
                    null,
                    null,
                    event.entityType(),
                    event.entityId(),
                    "/documents",
                    "act:doc:" + dedupBase
                );
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "Document rejected",
                    ctx + " was rejected. Reason: " + (event.detailNote() != null ? event.detailNote() : "Review comments available in Documents."),
                    NotificationType.DOCUMENT_REJECTED,
                    event.entityType(),
                    event.entityId(),
                    "/documents",
                    "notif:doc:" + dedupBase
                );
            }
            case DOCUMENT_ARCHIVED -> recordActivity(
                ActivityEventType.DOCUMENT_ARCHIVED,
                "Document archived",
                ctx + " moved to archive.",
                event.actorUserId(),
                event.actorEmail(),
                null,
                null,
                event.entityType(),
                event.entityId(),
                "/documents",
                "act:doc:" + dedupBase
            );
            case DOCUMENT_REQUESTED -> notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "Document requested",
                "Please submit requested document: " + ctx + (event.detailNote() != null ? " (" + event.detailNote() + ")" : "."),
                NotificationType.DOCUMENT_REQUESTED,
                event.entityType(),
                event.entityId(),
                "/documents",
                "notif:doc:" + dedupBase
            );
            case DOCUMENT_REQUEST_DUE_SOON -> notifyUsersByIds(
                event.recipientUserIds(),
                null,
                "Document request due soon",
                "Reminder: " + ctx + (event.detailNote() != null ? " — " + event.detailNote() : "."),
                NotificationType.DOCUMENT_REQUEST_DUE_SOON,
                event.entityType(),
                event.entityId(),
                "/documents",
                "notif:doc:" + dedupBase
            );
            case DOCUMENT_REQUEST_OVERDUE -> notifyUsersByIds(
                event.recipientUserIds(),
                null,
                "Document request overdue",
                "Overdue request: " + ctx + (event.detailNote() != null ? " (" + event.detailNote() + ")" : "."),
                NotificationType.DOCUMENT_REQUEST_OVERDUE,
                event.entityType(),
                event.entityId(),
                "/documents",
                "notif:doc:" + dedupBase
            );
            case DOCUMENT_EXPIRING_SOON -> notifyUsersByIds(
                event.recipientUserIds(),
                null,
                "Document expiring soon",
                ctx + " — " + (event.detailNote() != null ? event.detailNote() : "renewal required soon."),
                NotificationType.DOCUMENT_EXPIRING_SOON,
                event.entityType(),
                event.entityId(),
                "/documents",
                "notif:doc:" + dedupBase
            );
            case DOCUMENT_EXPIRED -> notifyUsersByIds(
                event.recipientUserIds(),
                null,
                "Document expired",
                ctx + " has expired (" + (event.detailNote() != null ? event.detailNote() : "please upload renewed document") + ").",
                NotificationType.DOCUMENT_EXPIRED,
                event.entityType(),
                event.entityId(),
                "/documents",
                "notif:doc:" + dedupBase
            );
            case POLICY_PUBLISHED -> {
                recordActivity(
                    ActivityEventType.POLICY_PUBLISHED,
                    "Company policy published",
                    ctx + " published to library.",
                    event.actorUserId(),
                    event.actorEmail(),
                    null,
                    null,
                    event.entityType(),
                    event.entityId(),
                    "/documents",
                    "act:doc:" + dedupBase
                );
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "New company policy published",
                    ctx + " is now available in the Company Document Library.",
                    NotificationType.POLICY_PUBLISHED,
                    event.entityType(),
                    event.entityId(),
                    "/documents",
                    "notif:doc:" + dedupBase
                );
            }
            case POLICY_ACKNOWLEDGMENT_REQUIRED -> {
                recordActivity(
                    ActivityEventType.POLICY_PUBLISHED,
                    "Policy acknowledgment requested",
                    ctx + " requires employee acknowledgment.",
                    event.actorUserId(),
                    event.actorEmail(),
                    null,
                    null,
                    event.entityType(),
                    event.entityId(),
                    "/documents",
                    "act:doc:" + dedupBase
                );
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "Policy acknowledgment required",
                    "Please review and acknowledge " + ctx + " in Documents.",
                    NotificationType.POLICY_ACKNOWLEDGMENT_REQUIRED,
                    event.entityType(),
                    event.entityId(),
                    "/documents",
                    "notif:doc:" + dedupBase
                );
            }
            case POLICY_ACKNOWLEDGED -> recordActivity(
                ActivityEventType.POLICY_ACKNOWLEDGED,
                "Policy acknowledged",
                ctx + " acknowledged.",
                event.actorUserId(),
                event.actorEmail(),
                null,
                null,
                event.entityType(),
                event.entityId(),
                "/documents",
                "act:doc:" + dedupBase
            );
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onHelpdeskLifecycle(HelpdeskLifecycleEvent event) {
        String suffix = event.dedupSuffix() != null ? ":" + event.dedupSuffix() : "";
        String dedupBase = event.kind().name().toLowerCase() + ":" + event.ticketId() + suffix;
        String safeCtx = event.confidential()
            ? event.ticketNumber()
            : event.ticketNumber() + " (" + event.subjectContext() + ")";

        switch (event.kind()) {
            case TICKET_CREATED -> {
                if (!event.confidential()) {
                    recordActivity(
                        ActivityEventType.HELPDESK_TICKET_CREATED,
                        "Helpdesk ticket created",
                        safeCtx + " opened.",
                        event.actorUserId(),
                        event.actorEmail(),
                        null,
                        null,
                        "HELPDESK_TICKET",
                        event.ticketId(),
                        "/helpdesk",
                        "act:hd:" + dedupBase
                    );
                }
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "New support ticket " + event.ticketNumber(),
                    safeCtx + (event.detailNote() != null ? " • " + event.detailNote() : ""),
                    NotificationType.HELPDESK_TICKET_CREATED,
                    "HELPDESK_TICKET",
                    event.ticketId(),
                    "/helpdesk",
                    "notif:hd:" + dedupBase
                );
            }
            case TICKET_ASSIGNED, TICKET_REASSIGNED -> {
                if (!event.confidential()) {
                    recordActivity(
                        ActivityEventType.HELPDESK_TICKET_ASSIGNED,
                        "Helpdesk ticket assigned",
                        safeCtx + " assigned.",
                        event.actorUserId(),
                        event.actorEmail(),
                        null,
                        null,
                        "HELPDESK_TICKET",
                        event.ticketId(),
                        "/helpdesk",
                        "act:hd:" + dedupBase
                    );
                }
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    event.kind() == HelpdeskLifecycleEvent.Kind.TICKET_REASSIGNED ? "Ticket reassigned" : "Ticket assigned",
                    safeCtx + (event.detailNote() != null ? " — " + event.detailNote() : ""),
                    event.kind() == HelpdeskLifecycleEvent.Kind.TICKET_REASSIGNED ? NotificationType.HELPDESK_TICKET_REASSIGNED : NotificationType.HELPDESK_TICKET_ASSIGNED,
                    "HELPDESK_TICKET",
                    event.ticketId(),
                    "/helpdesk",
                    "notif:hd:" + dedupBase
                );
            }
            case SUPPORT_REPLY_RECEIVED, EMPLOYEE_REPLY_RECEIVED -> notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "New reply on " + event.ticketNumber(),
                safeCtx + (event.detailNote() != null ? " — " + event.detailNote() : ""),
                NotificationType.HELPDESK_REPLY_RECEIVED,
                "HELPDESK_TICKET",
                event.ticketId(),
                "/helpdesk",
                "notif:hd:" + dedupBase
            );
            case INFO_REQUESTED -> notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "Additional information requested (" + event.ticketNumber() + ")",
                safeCtx + " requires your response in Helpdesk.",
                NotificationType.HELPDESK_INFO_REQUESTED,
                "HELPDESK_TICKET",
                event.ticketId(),
                "/helpdesk",
                "notif:hd:" + dedupBase
            );
            case PRIORITY_CHANGED -> notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "Ticket priority updated (" + event.ticketNumber() + ")",
                safeCtx + (event.detailNote() != null ? " — " + event.detailNote() : ""),
                NotificationType.HELPDESK_PRIORITY_CHANGED,
                "HELPDESK_TICKET",
                event.ticketId(),
                "/helpdesk",
                "notif:hd:" + dedupBase
            );
            case SLA_APPROACHING -> notifyUsersByIds(
                event.recipientUserIds(),
                null,
                "SLA deadline approaching (" + event.ticketNumber() + ")",
                safeCtx + (event.detailNote() != null ? " — " + event.detailNote() : ""),
                NotificationType.HELPDESK_SLA_APPROACHING,
                "HELPDESK_TICKET",
                event.ticketId(),
                "/helpdesk",
                "notif:hd:" + dedupBase
            );
            case SLA_BREACHED -> notifyUsersByIds(
                event.recipientUserIds(),
                null,
                "SLA breached (" + event.ticketNumber() + ")",
                safeCtx + (event.detailNote() != null ? " — " + event.detailNote() : ""),
                NotificationType.HELPDESK_SLA_BREACHED,
                "HELPDESK_TICKET",
                event.ticketId(),
                "/helpdesk",
                "notif:hd:" + dedupBase
            );
            case TICKET_ESCALATED -> {
                if (!event.confidential()) {
                    recordActivity(
                        ActivityEventType.HELPDESK_ESCALATED,
                        "Helpdesk ticket escalated",
                        safeCtx + " escalated due to SLA breach.",
                        null,
                        null,
                        null,
                        null,
                        "HELPDESK_TICKET",
                        event.ticketId(),
                        "/helpdesk",
                        "act:hd:" + dedupBase
                    );
                }
                notifyUsersByIds(
                    event.recipientUserIds(),
                    null,
                    "Ticket escalated (" + event.ticketNumber() + ")",
                    safeCtx + (event.detailNote() != null ? " — " + event.detailNote() : ""),
                    NotificationType.HELPDESK_ESCALATED,
                    "HELPDESK_TICKET",
                    event.ticketId(),
                    "/helpdesk",
                    "notif:hd:" + dedupBase
                );
            }
            case TICKET_RESOLVED -> {
                if (!event.confidential()) {
                    recordActivity(
                        ActivityEventType.HELPDESK_TICKET_RESOLVED,
                        "Helpdesk ticket resolved",
                        safeCtx + " marked resolved.",
                        event.actorUserId(),
                        event.actorEmail(),
                        null,
                        null,
                        "HELPDESK_TICKET",
                        event.ticketId(),
                        "/helpdesk",
                        "act:hd:" + dedupBase
                    );
                }
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "Ticket resolved (" + event.ticketNumber() + ")",
                    safeCtx + " has been resolved. Confirm closure or reopen if needed.",
                    NotificationType.HELPDESK_TICKET_RESOLVED,
                    "HELPDESK_TICKET",
                    event.ticketId(),
                    "/helpdesk",
                    "notif:hd:" + dedupBase
                );
            }
            case TICKET_CLOSED -> {
                if (!event.confidential()) {
                    recordActivity(
                        ActivityEventType.HELPDESK_TICKET_CLOSED,
                        "Helpdesk ticket closed",
                        safeCtx + " closed.",
                        event.actorUserId(),
                        event.actorEmail(),
                        null,
                        null,
                        "HELPDESK_TICKET",
                        event.ticketId(),
                        "/helpdesk",
                        "act:hd:" + dedupBase
                    );
                }
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "Ticket closed (" + event.ticketNumber() + ")",
                    safeCtx + " has been closed.",
                    NotificationType.HELPDESK_TICKET_CLOSED,
                    "HELPDESK_TICKET",
                    event.ticketId(),
                    "/helpdesk",
                    "notif:hd:" + dedupBase
                );
            }
            case TICKET_REOPENED -> {
                if (!event.confidential()) {
                    recordActivity(
                        ActivityEventType.HELPDESK_TICKET_REOPENED,
                        "Helpdesk ticket reopened",
                        safeCtx + " reopened by requester.",
                        event.actorUserId(),
                        event.actorEmail(),
                        null,
                        null,
                        "HELPDESK_TICKET",
                        event.ticketId(),
                        "/helpdesk",
                        "act:hd:" + dedupBase
                    );
                }
                notifyUsersByIds(
                    event.recipientUserIds(),
                    event.actorUserId(),
                    "Ticket reopened (" + event.ticketNumber() + ")",
                    safeCtx + " was reopened.",
                    NotificationType.HELPDESK_TICKET_REOPENED,
                    "HELPDESK_TICKET",
                    event.ticketId(),
                    "/helpdesk",
                    "notif:hd:" + dedupBase
                );
            }
            case FEEDBACK_REQUESTED -> notifyUsersByIds(
                event.recipientUserIds(),
                event.actorUserId(),
                "Feedback requested (" + event.ticketNumber() + ")",
                "Please rate your support experience for " + event.ticketNumber() + ".",
                NotificationType.HELPDESK_FEEDBACK_REQUESTED,
                "HELPDESK_TICKET",
                event.ticketId(),
                "/helpdesk",
                "notif:hd:" + dedupBase
            );
        }
    }
}
