package com.hrmspro.modules.documents.repository;

import com.hrmspro.modules.documents.domain.DocumentVersion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentVersionRepository extends JpaRepository<DocumentVersion, UUID> {

    @EntityGraph(attributePaths = {"document", "uploadedBy"})
    List<DocumentVersion> findByDocument_IdOrderByVersionNumberDesc(UUID documentId);

    @EntityGraph(attributePaths = {"document", "uploadedBy"})
    Optional<DocumentVersion> findByDocument_IdAndVersionNumber(UUID documentId, int versionNumber);

    @EntityGraph(attributePaths = {"document", "uploadedBy"})
    Optional<DocumentVersion> findWithDetailsByIdAndDocument_Id(UUID versionId, UUID documentId);

    Optional<DocumentVersion> findTopByDocument_IdOrderByVersionNumberDesc(UUID documentId);
}
