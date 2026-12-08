package com.hrmspro.modules.documents.repository;

import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentCategoryRepository extends JpaRepository<DocumentCategory, UUID> {

    Optional<DocumentCategory> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);

    List<DocumentCategory> findAllByOrderByCategoryTypeAscNameAsc();

    List<DocumentCategory> findByActiveTrueOrderByCategoryTypeAscNameAsc();

    List<DocumentCategory> findByCategoryTypeAndActiveTrueOrderByNameAsc(CategoryType categoryType);

    List<DocumentCategory> findByCategoryTypeAndRequiredTrueAndActiveTrueOrderByNameAsc(CategoryType categoryType);
}
