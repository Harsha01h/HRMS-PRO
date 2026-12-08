package com.hrmspro.modules.documents.service;

import com.hrmspro.modules.documents.config.DocumentsProperties;
import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.domain.DocumentReminderLog;
import com.hrmspro.modules.documents.domain.DocumentRequest;
import com.hrmspro.modules.documents.domain.DocumentRequestStatus;
import com.hrmspro.modules.documents.domain.DocumentStatus;
import com.hrmspro.modules.documents.repository.DocumentReminderLogRepository;
import com.hrmspro.modules.documents.repository.DocumentRepository;
import com.hrmspro.modules.documents.repository.DocumentRequestRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.DocumentLifecycleEvent;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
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
public class DocumentExpirySchedulerService {

    private final DocumentRepository documentRepository;
    private final DocumentRequestRepository requestRepository;
    private final DocumentReminderLogRepository reminderLogRepository;
    private final UserRepository userRepository;
    private final DocumentsProperties properties;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public DocumentExpirySchedulerService(
        DocumentRepository documentRepository,
        DocumentRequestRepository requestRepository,
        DocumentReminderLogRepository reminderLogRepository,
        UserRepository userRepository,
        DocumentsProperties properties,
        ApplicationEventPublisher eventPublisher,
        Clock clock
    ) {
        this.documentRepository = documentRepository;
        this.requestRepository = requestRepository;
        this.reminderLogRepository = reminderLogRepository;
        this.userRepository = userRepository;
        this.properties = properties;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Scheduled(cron = "0 15 6 * * *", zone = "${app.documents.timezone:Asia/Kolkata}")
    @Transactional
    public void scheduledDailyCheck() {
        LocalDate businessToday = OffsetDateTime.now(clock)
            .atZoneSameInstant(ZoneId.of(properties.getTimezone()))
            .toLocalDate();
        processRemindersAndExpirations(businessToday);
    }

    @Transactional
    public ReminderRunSummary processRemindersAndExpirations(LocalDate businessDate) {
        int markedExpired = 0;
        int expiryRemindersSent = 0;
        int requestRemindersSent = 0;

        List<Integer> thresholds = properties.getReminderDays().stream()
            .filter(d -> d != null && d > 0)
            .sorted(Comparator.naturalOrder())
            .toList();

        List<UUID> hrIds = properties.isNotifyHrOnExpiry()
            ? userRepository.findByRoleInAndStatus(List.of(Role.HR_ADMIN, Role.SUPER_ADMIN), AccountStatus.ACTIVE)
                .stream()
                .map(User::getId)
                .toList()
            : List.of();

        List<Document> candidateDocs = documentRepository.findByExpiryDateIsNotNullAndStatusNotIn(
            EnumSet.of(DocumentStatus.ARCHIVED, DocumentStatus.DRAFT)
        );

        for (Document doc : candidateDocs) {
            LocalDate expiryDate = doc.getExpiryDate();
            if (expiryDate == null) {
                continue;
            }
            long daysRemaining = ChronoUnit.DAYS.between(businessDate, expiryDate);

            if (daysRemaining < 0) {
                if (doc.getStatus() != DocumentStatus.EXPIRED) {
                    // Preserve lastVerificationStatus, verifiedBy, verifiedAt, verifiedVersionNumber
                    doc.setStatus(DocumentStatus.EXPIRED);
                    documentRepository.save(doc);
                    markedExpired++;
                }
                if (recordReminderIfAbsent("DOCUMENT_EXPIRY", doc.getId(), "EXPIRED", expiryDate)) {
                    Set<UUID> recipients = new LinkedHashSet<>(hrIds);
                    if (doc.getOwnerEmployee() != null && doc.getOwnerEmployee().getUser() != null) {
                        recipients.add(doc.getOwnerEmployee().getUser().getId());
                    }
                    if (!recipients.isEmpty()) {
                        eventPublisher.publishEvent(new DocumentLifecycleEvent(
                            DocumentLifecycleEvent.Kind.DOCUMENT_EXPIRED,
                            doc.getId(),
                            "DOCUMENT",
                            doc.getDocumentCode() + " - " + doc.getTitle(),
                            "Expired on " + expiryDate,
                            null,
                            null,
                            new ArrayList<>(recipients),
                            "exp:" + expiryDate
                        ));
                        expiryRemindersSent++;
                    }
                }
            } else {
                // Find the tightest matching threshold bucket (e.g., 7, 30, 60)
                Integer matchedThreshold = null;
                for (Integer t : thresholds) {
                    if (daysRemaining <= t) {
                        matchedThreshold = t;
                        break;
                    }
                }
                if (matchedThreshold != null) {
                    String reminderKind = "EXPIRING_" + matchedThreshold + "D";
                    if (recordReminderIfAbsent("DOCUMENT_EXPIRY", doc.getId(), reminderKind, expiryDate)) {
                        Set<UUID> recipients = new LinkedHashSet<>(hrIds);
                        if (doc.getOwnerEmployee() != null && doc.getOwnerEmployee().getUser() != null) {
                            recipients.add(doc.getOwnerEmployee().getUser().getId());
                        }
                        if (!recipients.isEmpty()) {
                            eventPublisher.publishEvent(new DocumentLifecycleEvent(
                                DocumentLifecycleEvent.Kind.DOCUMENT_EXPIRING_SOON,
                                doc.getId(),
                                "DOCUMENT",
                                doc.getDocumentCode() + " - " + doc.getTitle(),
                                "Expires in " + daysRemaining + " day(s) on " + expiryDate,
                                null,
                                null,
                                new ArrayList<>(recipients),
                                reminderKind + ":" + expiryDate
                            ));
                            expiryRemindersSent++;
                        }
                    }
                }
            }
        }

        List<DocumentRequest> openRequests = requestRepository.findByStatusIn(
            EnumSet.of(DocumentRequestStatus.PENDING, DocumentRequestStatus.REJECTED, DocumentRequestStatus.UNDER_REVIEW)
        );
        for (DocumentRequest req : openRequests) {
            if (req.getDueDate() == null || req.getEmployee().getUser() == null) {
                continue;
            }
            long daysUntilDue = ChronoUnit.DAYS.between(businessDate, req.getDueDate());
            if (daysUntilDue < 0) {
                if (recordReminderIfAbsent("DOCUMENT_REQUEST", req.getId(), "REQUEST_OVERDUE", req.getDueDate())) {
                    Set<UUID> recipients = new LinkedHashSet<>(hrIds);
                    recipients.add(req.getEmployee().getUser().getId());
                    eventPublisher.publishEvent(new DocumentLifecycleEvent(
                        DocumentLifecycleEvent.Kind.DOCUMENT_REQUEST_OVERDUE,
                        req.getId(),
                        "DOCUMENT_REQUEST",
                        req.getRequestCode() + " - " + req.getTitle(),
                        "Overdue since " + req.getDueDate(),
                        null,
                        null,
                        new ArrayList<>(recipients),
                        "overdue:" + req.getDueDate()
                    ));
                    requestRemindersSent++;
                }
            } else if (daysUntilDue <= 3 && req.getStatus() == DocumentRequestStatus.PENDING) {
                if (recordReminderIfAbsent("DOCUMENT_REQUEST", req.getId(), "REQUEST_DUE_SOON", req.getDueDate())) {
                    eventPublisher.publishEvent(new DocumentLifecycleEvent(
                        DocumentLifecycleEvent.Kind.DOCUMENT_REQUEST_DUE_SOON,
                        req.getId(),
                        "DOCUMENT_REQUEST",
                        req.getRequestCode() + " - " + req.getTitle(),
                        "Due in " + daysUntilDue + " day(s) on " + req.getDueDate(),
                        null,
                        null,
                        List.of(req.getEmployee().getUser().getId()),
                        "due:" + req.getDueDate()
                    ));
                    requestRemindersSent++;
                }
            }
        }

        return new ReminderRunSummary(markedExpired, expiryRemindersSent, requestRemindersSent);
    }

    private boolean recordReminderIfAbsent(String type, UUID refId, String kind, LocalDate targetDate) {
        if (reminderLogRepository.existsByReferenceTypeAndReferenceIdAndReminderKindAndTargetDate(type, refId, kind, targetDate)) {
            return false;
        }
        try {
            DocumentReminderLog log = new DocumentReminderLog();
            log.setReferenceType(type);
            log.setReferenceId(refId);
            log.setReminderKind(kind);
            log.setTargetDate(targetDate);
            log.setSentAt(OffsetDateTime.now(clock));
            reminderLogRepository.saveAndFlush(log);
            return true;
        } catch (DataIntegrityViolationException ex) {
            return false;
        }
    }

    public record ReminderRunSummary(
        int markedExpiredCount,
        int expiryRemindersDispatched,
        int requestRemindersDispatched
    ) {
    }
}
