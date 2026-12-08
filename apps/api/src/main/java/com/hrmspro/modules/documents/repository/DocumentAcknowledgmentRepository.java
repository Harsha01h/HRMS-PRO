package com.hrmspro.modules.documents.repository;

import com.hrmspro.modules.documents.domain.DocumentAcknowledgment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentAcknowledgmentRepository extends JpaRepository<DocumentAcknowledgment, UUID> {

    boolean existsByDocument_IdAndDocumentVersion_IdAndEmployee_Id(
        UUID documentId,
        UUID documentVersionId,
        UUID employeeId
    );

    @EntityGraph(attributePaths = {"document", "documentVersion", "employee", "employee.department"})
    List<DocumentAcknowledgment> findByDocument_IdOrderByAcknowledgedAtDesc(UUID documentId);

    @EntityGraph(attributePaths = {"document", "documentVersion", "employee", "employee.department"})
    List<DocumentAcknowledgment> findByDocument_IdAndDocumentVersion_IdOrderByAcknowledgedAtDesc(
        UUID documentId,
        UUID documentVersionId
    );

    @EntityGraph(attributePaths = {"document", "documentVersion", "employee"})
    List<DocumentAcknowledgment> findByEmployee_Id(UUID employeeId);
}
