package com.hrmspro.modules.notification.controller;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.notification.dto.NotificationResponse;
import com.hrmspro.modules.notification.dto.UnreadCountResponse;
import com.hrmspro.modules.notification.service.NotificationService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public PageResponse<NotificationResponse> listMyNotifications(
        @RequestParam(required = false) Boolean unreadOnly,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "15") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return notificationService.listMyNotifications(unreadOnly, page, size, principal);
    }

    @GetMapping("/unread-count")
    @PreAuthorize("isAuthenticated()")
    public UnreadCountResponse getUnreadCount(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return notificationService.getUnreadCount(principal);
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public NotificationResponse markAsRead(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return notificationService.markAsRead(id, principal);
    }

    @PatchMapping("/read-all")
    @PreAuthorize("isAuthenticated()")
    public UnreadCountResponse markAllAsRead(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return notificationService.markAllAsRead(principal);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteNotification(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        notificationService.deleteNotification(id, principal);
        return ResponseEntity.noContent().build();
    }
}
