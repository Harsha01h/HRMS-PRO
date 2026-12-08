package com.hrmspro.modules.notification.service;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.notification.domain.Notification;
import com.hrmspro.modules.notification.domain.NotificationType;
import com.hrmspro.modules.notification.dto.NotificationResponse;
import com.hrmspro.modules.notification.dto.UnreadCountResponse;
import com.hrmspro.modules.notification.repository.NotificationRepository;
import com.hrmspro.modules.settings.domain.UserPreference;
import com.hrmspro.modules.settings.repository.UserPreferenceRepository;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> ALLOWED_ACTION_ROUTES = Set.of(
        "/dashboard",
        "/departments",
        "/employees",
        "/attendance",
        "/leave",
        "/leave-approval",
        "/payroll",
        "/recruitment",
        "/documents",
        "/helpdesk",
        "/reports",
        "/settings",
        "/my-team",
        "/my-profile"
    );

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private UserPreferenceRepository userPreferenceRepository;

    public NotificationService(NotificationRepository notificationRepository, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.clock = clock;
    }

    public PageResponse<NotificationResponse> listMyNotifications(
        Boolean unreadOnly,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        UUID userId = requireUserId(principal);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(boundedPage, boundedSize);

        Page<Notification> results = Boolean.TRUE.equals(unreadOnly)
            ? notificationRepository.findByRecipientUser_IdAndReadOrderByCreatedAtDesc(userId, false, pageable)
            : notificationRepository.findByRecipientUser_IdOrderByCreatedAtDesc(userId, pageable);

        return PageResponse.from(results.map(this::toResponse));
    }

    public UnreadCountResponse getUnreadCount(AuthUserPrincipal principal) {
        UUID userId = requireUserId(principal);
        return new UnreadCountResponse(notificationRepository.countByRecipientUser_IdAndReadFalse(userId));
    }

    @Transactional
    public NotificationResponse markAsRead(UUID id, AuthUserPrincipal principal) {
        UUID userId = requireUserId(principal);
        Notification notification = notificationRepository.findWithRecipientById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found."));

        if (!notification.getRecipientUser().getId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to update another user's notification.");
        }

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(OffsetDateTime.now(clock));
            notification = notificationRepository.save(notification);
        }

        return toResponse(notification);
    }

    @Transactional
    public UnreadCountResponse markAllAsRead(AuthUserPrincipal principal) {
        UUID userId = requireUserId(principal);
        notificationRepository.markAllAsRead(userId, OffsetDateTime.now(clock));
        return new UnreadCountResponse(notificationRepository.countByRecipientUser_IdAndReadFalse(userId));
    }

    @Transactional
    public void deleteNotification(UUID id, AuthUserPrincipal principal) {
        UUID userId = requireUserId(principal);
        Notification notification = notificationRepository.findWithRecipientById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found."));

        if (!notification.getRecipientUser().getId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to delete another user's notification.");
        }

        notificationRepository.delete(notification);
    }

    @Transactional
    public void createNotificationIfAbsent(
        User recipient,
        String title,
        String message,
        NotificationType type,
        String relatedEntityType,
        UUID relatedEntityId,
        String actionUrl,
        String deduplicationKey
    ) {
        if (recipient == null || recipient.getId() == null) {
            return;
        }
        if (userPreferenceRepository != null && !isNotificationTypeAllowed(recipient.getId(), type)) {
            return;
        }
        String cleanKey = deduplicationKey != null && !deduplicationKey.isBlank()
            ? deduplicationKey.trim()
            : null;
        if (cleanKey != null
            && notificationRepository.existsByRecipientUser_IdAndDeduplicationKey(recipient.getId(), cleanKey)) {
            return;
        }

        Notification notification = new Notification();
        notification.setRecipientUser(recipient);
        notification.setTitle(truncate(title, 160));
        notification.setMessage(truncate(message, 600));
        notification.setNotificationType(type);
        notification.setRead(false);
        notification.setRelatedEntityType(truncate(relatedEntityType, 40));
        notification.setRelatedEntityId(relatedEntityId);
        notification.setActionUrl(validateActionUrl(actionUrl));
        notification.setDeduplicationKey(truncate(cleanKey, 160));
        notification.setCreatedAt(OffsetDateTime.now(clock));

        try {
            notificationRepository.save(notification);
        } catch (DataIntegrityViolationException ignored) {
            // Concurrent delivery of the same deduplication key is safely ignored.
        }
    }

    public String validateActionUrl(String actionUrl) {
        if (actionUrl == null || actionUrl.isBlank()) {
            return null;
        }
        String normalized = actionUrl.trim();
        if (!ALLOWED_ACTION_ROUTES.contains(normalized)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported internal notification action route: " + normalized);
        }
        return normalized;
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
            n.getId(),
            n.getTitle(),
            n.getMessage(),
            n.getNotificationType(),
            n.isRead(),
            n.getReadAt(),
            n.getRelatedEntityType(),
            n.getRelatedEntityId(),
            n.getActionUrl(),
            n.getCreatedAt()
        );
    }

    private boolean isNotificationTypeAllowed(UUID userId, NotificationType type) {
        UserPreference pref = userPreferenceRepository.findByUser_Id(userId).orElse(null);
        if (pref == null || type == null) {
            return true;
        }
        String n = type.name();
        if (n.startsWith("LEAVE_")) return pref.isNotifyLeaveEvents();
        if (n.startsWith("ATTENDANCE_")) return pref.isNotifyAttendanceEvents();
        if (n.startsWith("PAYROLL_") || n.startsWith("PAYSLIP_")) return pref.isNotifyPayrollEvents();
        if (n.startsWith("RECRUITMENT_") || n.startsWith("INTERVIEW_") || n.startsWith("OFFER_")) return pref.isNotifyRecruitmentEvents();
        if (n.startsWith("DOCUMENT_")) return pref.isNotifyDocumentEvents();
        if (n.startsWith("HELPDESK_") || n.startsWith("TICKET_")) return pref.isNotifyHelpdeskEvents();
        return true;
    }

    private UUID requireUserId(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        }
        return principal.getUser().getId();
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}
