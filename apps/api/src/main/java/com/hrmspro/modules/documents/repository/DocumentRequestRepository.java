package com.hrmspro.modules.documents.repository;

import com.hrmspro.modules.documents.domain.DocumentRequest;
import com.hrmspro.modules.documents.domain.DocumentRequestStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.lang.Nullable;

public interface DocumentRequestRepository
    extends JpaRepository<DocumentRequest, UUID>, JpaSpecificationExecutor<DocumentRequest> {

    @Override
    @EntityGraph(attributePaths = {
        "employee",
        "employee.department",
        "employee.user",
        "documentCategory",
        "requestedBy",
        "submittedDocument"
    })
    Page<DocumentRequest> findAll(@Nullable Specification<DocumentRequest> spec, Pageable pageable);

    @EntityGraph(attributePaths = {
        "employee",
        "employee.department",
        "employee.user",
        "documentCategory",
        "requestedBy",
        "submittedDocument"
    })
    Optional<DocumentRequest> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"employee", "employee.user", "documentCategory", "requestedBy", "submittedDocument"})
    List<DocumentRequest> findBySubmittedDocument_Id(UUID documentId);

    @EntityGraph(attributePaths = {"employee", "employee.user", "documentCategory"})
    List<DocumentRequest> findByStatusIn(Collection<DocumentRequestStatus> statuses);

    boolean existsByRequestCodeIgnoreCase(String requestCode);

    long countByStatusIn(Collection<DocumentRequestStatus> statuses);

    long countByEmployee_IdAndStatusIn(UUID employeeId, Collection<DocumentRequestStatus> statuses);

    long countByStatusInAndDueDateBefore(Collection<DocumentRequestStatus> statuses, LocalDate date);
}
