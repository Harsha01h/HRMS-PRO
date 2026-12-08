package com.hrmspro.modules.documents.repository;

import com.hrmspro.modules.documents.domain.DocumentAuditLog;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentAuditLogRepository extends JpaRepository<DocumentAuditLog, UUID> {

    @EntityGraph(attributePaths = {"performedBy"})
    List<DocumentAuditLog> findByDocument_IdOrderByPerformedAtDesc(UUID documentId);
}
