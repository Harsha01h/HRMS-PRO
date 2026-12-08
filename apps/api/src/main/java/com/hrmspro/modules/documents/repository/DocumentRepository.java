package com.hrmspro.modules.documents.repository;

import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.domain.DocumentStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;

public interface DocumentRepository extends JpaRepository<Document, UUID>, JpaSpecificationExecutor<Document> {

    @Override
    @EntityGraph(attributePaths = {
        "category",
        "ownerEmployee",
        "ownerEmployee.department",
        "ownerEmployee.user",
        "department",
        "uploadedBy",
        "verifiedBy",
        "archivedBy"
    })
    Page<Document> findAll(@Nullable Specification<Document> spec, Pageable pageable);

    @EntityGraph(attributePaths = {
        "category",
        "ownerEmployee",
        "ownerEmployee.department",
        "ownerEmployee.user",
        "department"
    })
    List<Document> findAll(@Nullable Specification<Document> spec, Sort sort);

    @EntityGraph(attributePaths = {
        "category",
        "ownerEmployee",
        "ownerEmployee.department",
        "ownerEmployee.user",
        "department",
        "uploadedBy",
        "verifiedBy",
        "archivedBy"
    })
    Optional<Document> findWithDetailsById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Document d where d.id = :id")
    Optional<Document> findLockedById(@Param("id") UUID id);

    @EntityGraph(attributePaths = {
        "category",
        "ownerEmployee",
        "ownerEmployee.department",
        "department",
        "uploadedBy",
        "verifiedBy"
    })
    List<Document> findByOwnerEmployee_IdAndStatusNotOrderByUpdatedAtDesc(UUID employeeId, DocumentStatus status);

    @EntityGraph(attributePaths = {
        "category",
        "ownerEmployee",
        "ownerEmployee.department",
        "department",
        "uploadedBy",
        "verifiedBy"
    })
    List<Document> findByCategory_CategoryTypeAndPublishedTrueAndStatusNotOrderByPublishedAtDesc(
        CategoryType categoryType,
        DocumentStatus status
    );

    @EntityGraph(attributePaths = {"category", "ownerEmployee", "ownerEmployee.user", "department"})
    List<Document> findByExpiryDateIsNotNullAndStatusNotIn(Collection<DocumentStatus> excludedStatuses);

    boolean existsByDocumentCodeIgnoreCase(String documentCode);

    Optional<Document> findBySourceModuleAndSourceReferenceId(String sourceModule, UUID sourceReferenceId);

    long countByStatus(DocumentStatus status);

    long countByStatusNot(DocumentStatus status);

    long countByOwnerEmployee_IdAndStatus(UUID employeeId, DocumentStatus status);

    long countByOwnerEmployee_IdAndStatusNotInAndExpiryDateBetween(
        UUID employeeId,
        Collection<DocumentStatus> excluded,
        LocalDate start,
        LocalDate end
    );

    long countByStatusNotInAndExpiryDateBetween(
        Collection<DocumentStatus> excluded,
        LocalDate start,
        LocalDate end
    );
}
