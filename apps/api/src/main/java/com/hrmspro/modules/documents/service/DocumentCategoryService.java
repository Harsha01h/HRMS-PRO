package com.hrmspro.modules.documents.service;

import com.hrmspro.modules.documents.config.DocumentsProperties;
import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.modules.documents.dto.DocumentCategoryRequest;
import com.hrmspro.modules.documents.dto.DocumentCategoryResponse;
import com.hrmspro.modules.documents.repository.DocumentCategoryRepository;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DocumentCategoryService {

    private static final Set<String> SUPPORTED_TYPES = Set.of("PDF", "DOCX", "XLSX", "JPEG", "PNG");

    private final DocumentCategoryRepository categoryRepository;
    private final DocumentAccessService accessService;
    private final DocumentMapper mapper;
    private final DocumentsProperties properties;

    public DocumentCategoryService(
        DocumentCategoryRepository categoryRepository,
        DocumentAccessService accessService,
        DocumentMapper mapper,
        DocumentsProperties properties
    ) {
        this.categoryRepository = categoryRepository;
        this.accessService = accessService;
        this.mapper = mapper;
        this.properties = properties;
    }

    public List<DocumentCategoryResponse> listCategories(CategoryType type, boolean activeOnly) {
        List<DocumentCategory> list = activeOnly
            ? (type != null
                ? categoryRepository.findByCategoryTypeAndActiveTrueOrderByNameAsc(type)
                : categoryRepository.findByActiveTrueOrderByCategoryTypeAscNameAsc())
            : categoryRepository.findAllByOrderByCategoryTypeAscNameAsc().stream()
                .filter(c -> type == null || c.getCategoryType() == type)
                .toList();
        return list.stream().map(mapper::toCategoryResponse).toList();
    }

    @Transactional
    public DocumentCategoryResponse createCategory(DocumentCategoryRequest req, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (categoryRepository.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "Document category code '" + code + "' already exists.");
        }
        String normalizedAllowed = normalizeAllowedFileTypes(req.allowedFileTypes());
        long maxSize = validateMaxSize(req.maximumFileSize());

        DocumentCategory cat = new DocumentCategory();
        cat.setName(req.name().trim());
        cat.setCode(code);
        cat.setDescription(req.description() != null ? req.description().trim() : null);
        cat.setCategoryType(req.categoryType());
        cat.setRequired(req.required());
        cat.setRequiresVerification(req.requiresVerification());
        cat.setRequiresExpiryDate(req.requiresExpiryDate());
        cat.setAllowedFileTypes(normalizedAllowed);
        cat.setMaximumFileSize(maxSize);
        cat.setActive(req.active());
        cat.setSensitive(req.sensitive());

        return mapper.toCategoryResponse(categoryRepository.save(cat));
    }

    @Transactional
    public DocumentCategoryResponse updateCategory(UUID id, DocumentCategoryRequest req, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        DocumentCategory cat = categoryRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document category not found."));

        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (categoryRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Document category code '" + code + "' already exists.");
        }
        String normalizedAllowed = normalizeAllowedFileTypes(req.allowedFileTypes());
        long maxSize = validateMaxSize(req.maximumFileSize());

        cat.setName(req.name().trim());
        cat.setCode(code);
        cat.setDescription(req.description() != null ? req.description().trim() : null);
        cat.setCategoryType(req.categoryType());
        cat.setRequired(req.required());
        cat.setRequiresVerification(req.requiresVerification());
        cat.setRequiresExpiryDate(req.requiresExpiryDate());
        cat.setAllowedFileTypes(normalizedAllowed);
        cat.setMaximumFileSize(maxSize);
        cat.setActive(req.active());
        cat.setSensitive(req.sensitive());

        return mapper.toCategoryResponse(categoryRepository.save(cat));
    }

    private String normalizeAllowedFileTypes(String raw) {
        String joined = Arrays.stream(raw.split(","))
            .map(s -> s.trim().toUpperCase(Locale.ROOT))
            .map(s -> "JPG".equals(s) ? "JPEG" : s)
            .filter(s -> !s.isEmpty())
            .distinct()
            .peek(type -> {
                if (!SUPPORTED_TYPES.contains(type)) {
                    throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Unsupported file type '" + type + "'. Permitted values: PDF, DOCX, XLSX, JPEG, PNG."
                    );
                }
            })
            .collect(Collectors.joining(","));
        if (joined.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "At least one supported file type must be configured.");
        }
        return joined;
    }

    private long validateMaxSize(Long size) {
        if (size == null || size < 1024L || size > properties.getMaxFileSizeBytes()) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Maximum file size must be between 1 KB and " + properties.getMaxFileSizeBytes() + " bytes."
            );
        }
        return size;
    }
}
