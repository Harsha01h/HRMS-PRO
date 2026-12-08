package com.hrmspro.modules.documents.repository;

import com.hrmspro.modules.documents.domain.DocumentReminderLog;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentReminderLogRepository extends JpaRepository<DocumentReminderLog, UUID> {

    boolean existsByReferenceTypeAndReferenceIdAndReminderKindAndTargetDate(
        String referenceType,
        UUID referenceId,
        String reminderKind,
        LocalDate targetDate
    );
}
