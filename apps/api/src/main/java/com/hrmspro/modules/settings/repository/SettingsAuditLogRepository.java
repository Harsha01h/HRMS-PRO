package com.hrmspro.modules.settings.repository;

import com.hrmspro.modules.settings.domain.SettingsAuditLog;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettingsAuditLogRepository extends JpaRepository<SettingsAuditLog, UUID> {
    Page<SettingsAuditLog> findAllByOrderByPerformedAtDesc(Pageable pageable);

    Page<SettingsAuditLog> findBySectionIgnoreCaseOrderByPerformedAtDesc(String section, Pageable pageable);
}
