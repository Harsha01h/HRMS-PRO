package com.hrmspro.modules.notification.repository;

import com.hrmspro.modules.notification.domain.Notification;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    @EntityGraph(attributePaths = {"recipientUser"})
    Optional<Notification> findWithRecipientById(UUID id);

    Page<Notification> findByRecipientUser_IdOrderByCreatedAtDesc(UUID recipientUserId, Pageable pageable);

    Page<Notification> findByRecipientUser_IdAndReadOrderByCreatedAtDesc(
        UUID recipientUserId,
        boolean read,
        Pageable pageable
    );

    long countByRecipientUser_IdAndReadFalse(UUID recipientUserId);

    boolean existsByRecipientUser_IdAndDeduplicationKey(UUID recipientUserId, String deduplicationKey);

    @Modifying
    @Query("""
        update Notification n
        set n.read = true, n.readAt = :readAt
        where n.recipientUser.id = :recipientUserId and n.read = false
        """)
    int markAllAsRead(
        @Param("recipientUserId") UUID recipientUserId,
        @Param("readAt") OffsetDateTime readAt
    );
}
