package com.hrmspro.modules.documents.service;

import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.documents.config.DocumentsProperties;
import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.domain.DocumentAcknowledgment;
import com.hrmspro.modules.documents.domain.DocumentAuditAction;
import com.hrmspro.modules.documents.domain.DocumentAuditLog;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.modules.documents.domain.DocumentRequest;
import com.hrmspro.modules.documents.domain.DocumentRequestStatus;
import com.hrmspro.modules.documents.domain.DocumentStatus;
import com.hrmspro.modules.documents.domain.DocumentVersion;
import com.hrmspro.modules.documents.domain.DocumentVisibility;
import com.hrmspro.modules.documents.dto.DocumentAcknowledgmentResponse;
import com.hrmspro.modules.documents.dto.DocumentActionRequest;
import com.hrmspro.modules.documents.dto.DocumentAuditLogResponse;
import com.hrmspro.modules.documents.dto.DocumentDetailResponse;
import com.hrmspro.modules.documents.dto.DocumentResponse;
import com.hrmspro.modules.documents.dto.DocumentUpdateRequest;
import com.hrmspro.modules.documents.dto.DocumentVersionResponse;
import com.hrmspro.modules.documents.dto.EmployeeDocumentsOverviewResponse;
import com.hrmspro.modules.documents.repository.DocumentAcknowledgmentRepository;
import com.hrmspro.modules.documents.repository.DocumentAuditLogRepository;
import com.hrmspro.modules.documents.repository.DocumentCategoryRepository;
import com.hrmspro.modules.documents.repository.DocumentRepository;
import com.hrmspro.modules.documents.repository.DocumentRequestRepository;
import com.hrmspro.modules.documents.repository.DocumentVersionRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.payroll.domain.Payslip;
import com.hrmspro.modules.payroll.domain.PayslipStatus;
import com.hrmspro.modules.payroll.repository.PayslipRepository;
import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.JobOffer;
import com.hrmspro.modules.recruitment.domain.OfferStatus;
import com.hrmspro.modules.recruitment.repository.JobApplicationRepository;
import com.hrmspro.modules.recruitment.repository.JobOfferRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.DocumentLifecycleEvent;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
public class DocumentService {

    private static final int MAX_PAGE_SIZE = 50;

    private final DocumentRepository documentRepository;
    private final DocumentCategoryRepository categoryRepository;
    private final DocumentVersionRepository versionRepository;
    private final DocumentAuditLogRepository auditLogRepository;
    private final DocumentAcknowledgmentRepository acknowledgmentRepository;
    private final DocumentRequestRepository requestRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final DocumentStorageService storageService;
    private final DocumentAccessService accessService;
    private final DocumentMapper mapper;
    private final DocumentsProperties properties;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;
    private final ObjectProvider<JobApplicationRepository> recruitmentAppRepoProvider;
    private final ObjectProvider<JobOfferRepository> recruitmentOfferRepoProvider;
    private final ObjectProvider<PayslipRepository> payslipRepoProvider;

    public DocumentService(
        DocumentRepository documentRepository,
        DocumentCategoryRepository categoryRepository,
        DocumentVersionRepository versionRepository,
        DocumentAuditLogRepository auditLogRepository,
        DocumentAcknowledgmentRepository acknowledgmentRepository,
        DocumentRequestRepository requestRepository,
        EmployeeRepository employeeRepository,
        DepartmentRepository departmentRepository,
        UserRepository userRepository,
        DocumentStorageService storageService,
        DocumentAccessService accessService,
        DocumentMapper mapper,
        DocumentsProperties properties,
        ApplicationEventPublisher eventPublisher,
        Clock clock,
        ObjectProvider<JobApplicationRepository> recruitmentAppRepoProvider,
        ObjectProvider<JobOfferRepository> recruitmentOfferRepoProvider,
        ObjectProvider<PayslipRepository> payslipRepoProvider
    ) {
        this.documentRepository = documentRepository;
        this.categoryRepository = categoryRepository;
        this.versionRepository = versionRepository;
        this.auditLogRepository = auditLogRepository;
        this.acknowledgmentRepository = acknowledgmentRepository;
        this.requestRepository = requestRepository;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.accessService = accessService;
        this.mapper = mapper;
        this.properties = properties;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
        this.recruitmentAppRepoProvider = recruitmentAppRepoProvider;
        this.recruitmentOfferRepoProvider = recruitmentOfferRepoProvider;
        this.payslipRepoProvider = payslipRepoProvider;
    }

    public LocalDate businessToday() {
        return OffsetDateTime.now(clock).atZoneSameInstant(ZoneId.of(properties.getTimezone())).toLocalDate();
    }

    @Transactional
    public DocumentResponse uploadEmployeeOrGeneralDocument(
        UUID employeeId,
        UUID categoryId,
        String title,
        String description,
        LocalDate issueDate,
        LocalDate expiryDate,
        DocumentVisibility visibility,
        UUID departmentId,
        MultipartFile file,
        AuthUserPrincipal principal
    ) {
        accessService.requireHrOrSuperAdmin(principal);
        return performUpload(
            employeeId,
            categoryId,
            title,
            description,
            issueDate,
            expiryDate,
            visibility,
            departmentId,
            false,
            false,
            file,
            principal
        );
    }

    @Transactional
    public DocumentResponse uploadMyDocument(
        UUID categoryId,
        String title,
        String description,
        LocalDate issueDate,
        LocalDate expiryDate,
        MultipartFile file,
        AuthUserPrincipal principal
    ) {
        Employee self = accessService.requireCurrentEmployee(principal);
        DocumentCategory category = requireActiveCategory(categoryId);
        if (category.getCategoryType() != CategoryType.EMPLOYEE) {
            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "Employees may only upload documents into Employee Document categories."
            );
        }
        return performUpload(
            self.getId(),
            categoryId,
            title,
            description,
            issueDate,
            expiryDate,
            DocumentVisibility.OWNER_AND_AUTHORIZED_HR,
            null,
            false,
            false,
            file,
            principal
        );
    }

    @Transactional
    public DocumentResponse uploadCompanyDocument(
        UUID categoryId,
        String title,
        String description,
        LocalDate issueDate,
        LocalDate expiryDate,
        DocumentVisibility visibility,
        UUID departmentId,
        boolean requiresAcknowledgment,
        boolean publishImmediately,
        MultipartFile file,
        AuthUserPrincipal principal
    ) {
        accessService.requireHrOrSuperAdmin(principal);
        DocumentCategory category = requireActiveCategory(categoryId);
        if (category.getCategoryType() != CategoryType.COMPANY) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected category is not a COMPANY document category.");
        }
        DocumentVisibility resolvedVisibility = visibility != null ? visibility : DocumentVisibility.COMPANY_WIDE;
        return performUpload(
            null,
            categoryId,
            title,
            description,
            issueDate,
            expiryDate,
            resolvedVisibility,
            departmentId,
            requiresAcknowledgment,
            publishImmediately,
            file,
            principal
        );
    }

    @Transactional
    public DocumentResponse performUpload(
        UUID employeeId,
        UUID categoryId,
        String title,
        String description,
        LocalDate issueDate,
        LocalDate expiryDate,
        DocumentVisibility requestedVisibility,
        UUID departmentId,
        boolean requiresAcknowledgment,
        boolean publishImmediately,
        MultipartFile file,
        AuthUserPrincipal principal
    ) {
        if (title == null || title.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Document title is required.");
        }
        User actor = requireActor(principal);
        DocumentCategory category = requireActiveCategory(categoryId);

        if (category.isRequiresExpiryDate() && expiryDate == null) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Expiry date is required for category '" + category.getName() + "'."
            );
        }
        if (issueDate != null && expiryDate != null && expiryDate.isBefore(issueDate)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Expiry date cannot be earlier than issue date.");
        }

        Employee owner = null;
        if (category.getCategoryType() == CategoryType.EMPLOYEE || category.getCategoryType() == CategoryType.PAYROLL) {
            if (employeeId == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Target employee is required for this document category.");
            }
            owner = employeeRepository.findWithDetailsById(employeeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Target employee not found."));
        } else if (employeeId != null) {
            owner = employeeRepository.findWithDetailsById(employeeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Target employee not found."));
        }

        DocumentVisibility visibility = resolveInitialVisibility(category, requestedVisibility);
        accessService.validateVisibilityRule(category, visibility);

        Department dept = null;
        if (departmentId != null) {
            dept = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Target department not found."));
        } else if (visibility == DocumentVisibility.AUTHORIZED_DEPARTMENT && owner != null) {
            dept = owner.getDepartment();
        }
        if (visibility == DocumentVisibility.AUTHORIZED_DEPARTMENT && dept == null) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Department must be specified when visibility is AUTHORIZED_DEPARTMENT."
            );
        }

        DocumentStorageService.StoredDocumentFile stored = storageService.store(file, category);

        Document doc = new Document();
        doc.setDocumentCode(generateUniqueDocCode());
        doc.setTitle(title.trim());
        doc.setDescription(description != null && !description.isBlank() ? description.trim() : null);
        doc.setCategory(category);
        doc.setOwnerEmployee(owner);
        doc.setDepartment(dept);
        doc.setUploadedBy(actor);
        doc.setCurrentVersion(1);
        doc.setVisibility(visibility);
        doc.setIssueDate(issueDate);
        doc.setExpiryDate(expiryDate);
        doc.setRequiresAcknowledgment(category.getCategoryType() == CategoryType.COMPANY && requiresAcknowledgment);

        if (category.getCategoryType() == CategoryType.COMPANY) {
            if (publishImmediately) {
                doc.setStatus(DocumentStatus.VERIFIED);
                doc.setLastVerificationStatus(DocumentStatus.VERIFIED);
                doc.setPublished(true);
                doc.setPublishedAt(OffsetDateTime.now(clock));
                doc.setVerifiedBy(actor);
                doc.setVerifiedAt(OffsetDateTime.now(clock));
                doc.setVerifiedVersionNumber(1);
                if (doc.isRequiresAcknowledgment()) {
                    doc.setAcknowledgmentVersionRequired(1);
                }
            } else {
                doc.setStatus(DocumentStatus.DRAFT);
                doc.setPublished(false);
            }
        } else if (category.isRequiresVerification()) {
            doc.setStatus(DocumentStatus.PENDING_VERIFICATION);
            doc.setLastVerificationStatus(DocumentStatus.PENDING_VERIFICATION);
        } else {
            doc.setStatus(DocumentStatus.VERIFIED);
            doc.setLastVerificationStatus(DocumentStatus.VERIFIED);
            doc.setVerifiedBy(actor);
            doc.setVerifiedAt(OffsetDateTime.now(clock));
            doc.setVerifiedVersionNumber(1);
        }

        Document saved = documentRepository.save(doc);

        DocumentVersion v1 = new DocumentVersion();
        v1.setDocument(saved);
        v1.setVersionNumber(1);
        v1.setOriginalFileName(stored.originalFileName());
        v1.setInternalStorageKey(stored.internalStorageKey());
        v1.setContentType(stored.contentType());
        v1.setFileSize(stored.fileSize());
        v1.setChecksum(stored.checksum());
        v1.setScanNote(stored.scanNote());
        v1.setUploadedBy(actor);
        v1.setUploadDate(OffsetDateTime.now(clock));
        v1.setChangeReason("Initial upload");
        DocumentVersion savedV1 = versionRepository.save(v1);

        recordAudit(
            saved,
            DocumentAuditAction.UPLOADED,
            actor,
            "Initial upload (v1)",
            "fileName=" + stored.originalFileName() + ",size=" + stored.fileSize() + ",sha256Prefix=" + stored.checksum().substring(0, 12)
        );

        if (saved.getStatus() == DocumentStatus.PENDING_VERIFICATION) {
            List<UUID> hrRecipients = findActiveUserIds(Role.HR_ADMIN, Role.SUPER_ADMIN);
            eventPublisher.publishEvent(new DocumentLifecycleEvent(
                DocumentLifecycleEvent.Kind.DOCUMENT_UPLOADED_FOR_VERIFICATION,
                saved.getId(),
                "DOCUMENT",
                saved.getDocumentCode() + " - " + saved.getTitle(),
                category.getName(),
                actor.getId(),
                actor.getEmail(),
                hrRecipients,
                "v1"
            ));
        }

        if (saved.getCategory().getCategoryType() == CategoryType.COMPANY && saved.isPublished()) {
            recordAudit(saved, DocumentAuditAction.PUBLISHED, actor, "Published on upload", "version=1");
            publishCompanyPolicyNotifications(saved, actor, false);
        }

        return mapper.toDocumentResponse(saved, savedV1, businessToday(), false, 0L);
    }

    public PageResponse<DocumentResponse> listDocuments(
        UUID employeeId,
        UUID departmentId,
        UUID categoryId,
        CategoryType categoryType,
        DocumentStatus status,
        Boolean expiringWithinDays30,
        Boolean includeArchived,
        String search,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        accessService.requireHrOrSuperAdmin(principal);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        LocalDate today = businessToday();

        Specification<Document> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (employeeId != null) {
                predicates.add(cb.equal(root.get("ownerEmployee").get("id"), employeeId));
            }
            if (departmentId != null) {
                predicates.add(cb.or(
                    cb.equal(root.get("department").get("id"), departmentId),
                    cb.equal(root.get("ownerEmployee").get("department").get("id"), departmentId)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (categoryType != null) {
                predicates.add(cb.equal(root.get("category").get("categoryType"), categoryType));
            }
            if (status != null) {
                if (status == DocumentStatus.EXPIRED) {
                    predicates.add(cb.or(
                        cb.equal(root.get("status"), DocumentStatus.EXPIRED),
                        cb.and(
                            cb.notEqual(root.get("status"), DocumentStatus.ARCHIVED),
                            cb.lessThan(root.get("expiryDate"), today)
                        )
                    ));
                } else {
                    predicates.add(cb.equal(root.get("status"), status));
                }
            } else if (!Boolean.TRUE.equals(includeArchived)) {
                predicates.add(cb.notEqual(root.get("status"), DocumentStatus.ARCHIVED));
            }
            if (Boolean.TRUE.equals(expiringWithinDays30)) {
                predicates.add(cb.notEqual(root.get("status"), DocumentStatus.ARCHIVED));
                predicates.add(cb.between(root.get("expiryDate"), today, today.plusDays(30)));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("documentCode")), pattern),
                    cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(root.get("category").get("name")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(boundedPage, boundedSize, Sort.by(Sort.Direction.DESC, "updatedAt"));
        Page<Document> result = documentRepository.findAll(spec, pageable);
        Employee viewer = accessService.resolveCurrentEmployee(principal);
        return PageResponse.from(result.map(doc -> enrichResponse(doc, viewer, today)));
    }

    public List<DocumentResponse> listMyDocuments(AuthUserPrincipal principal) {
        Employee self = accessService.requireCurrentEmployee(principal);
        LocalDate today = businessToday();
        return documentRepository.findByOwnerEmployee_IdAndStatusNotOrderByUpdatedAtDesc(self.getId(), DocumentStatus.ARCHIVED)
            .stream()
            .filter(d -> accessService.canViewDocument(d, principal, self))
            .map(d -> enrichResponse(d, self, today))
            .toList();
    }

    public List<DocumentResponse> listCompanyLibrary(
        UUID categoryId,
        String search,
        boolean includeDraftAndArchived,
        AuthUserPrincipal principal
    ) {
        Employee viewer = accessService.resolveCurrentEmployee(principal);
        boolean admin = accessService.isAdmin(principal.getUser().getRole());
        LocalDate today = businessToday();
        String q = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";

        List<Document> candidates;
        if (admin && includeDraftAndArchived) {
            candidates = documentRepository.findAll((root, query, cb) -> cb.equal(root.get("category").get("categoryType"), CategoryType.COMPANY),
                Sort.by(Sort.Direction.DESC, "updatedAt"));
        } else {
            candidates = documentRepository.findByCategory_CategoryTypeAndPublishedTrueAndStatusNotOrderByPublishedAtDesc(
                CategoryType.COMPANY,
                DocumentStatus.ARCHIVED
            );
        }

        return candidates.stream()
            .filter(d -> accessService.canViewDocument(d, principal, viewer))
            .filter(d -> categoryId == null || d.getCategory().getId().equals(categoryId))
            .filter(d -> q.isEmpty()
                || d.getTitle().toLowerCase(Locale.ROOT).contains(q)
                || d.getDocumentCode().toLowerCase(Locale.ROOT).contains(q)
                || d.getCategory().getName().toLowerCase(Locale.ROOT).contains(q))
            .map(d -> enrichResponse(d, viewer, today))
            .toList();
    }

    public DocumentDetailResponse getDocumentDetail(UUID id, AuthUserPrincipal principal) {
        Document doc = documentRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        accessService.assertCanViewDocument(doc, principal);

        Employee viewer = accessService.resolveCurrentEmployee(principal);
        LocalDate today = businessToday();
        List<DocumentVersion> versions = versionRepository.findByDocument_IdOrderByVersionNumberDesc(doc.getId());
        List<DocumentVersionResponse> versionDtos = versions.stream().map(mapper::toVersionResponse).toList();
        List<DocumentAuditLogResponse> auditDtos = accessService.canViewAuditLog(doc, principal)
            ? auditLogRepository.findByDocument_IdOrderByPerformedAtDesc(doc.getId()).stream()
                .map(mapper::toAuditResponse)
                .toList()
            : List.of();
        List<DocumentAcknowledgmentResponse> ackDtos = accessService.isAdmin(principal.getUser().getRole())
            ? acknowledgmentRepository.findByDocument_IdOrderByAcknowledgedAtDesc(doc.getId()).stream()
                .map(mapper::toAcknowledgmentResponse)
                .toList()
            : List.of();

        return new DocumentDetailResponse(enrichResponse(doc, viewer, today), versionDtos, auditDtos, ackDtos);
    }

    @Transactional
    public DocumentResponse updateMetadata(UUID id, DocumentUpdateRequest req, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        Document locked = documentRepository.findLockedById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        Document doc = documentRepository.findWithDetailsById(locked.getId()).orElse(locked);

        if (doc.getStatus() == DocumentStatus.ARCHIVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Archived document cannot be modified until restored.");
        }
        if (req.issueDate() != null && req.expiryDate() != null && req.expiryDate().isBefore(req.issueDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Expiry date cannot be earlier than issue date.");
        }
        if (doc.getCategory().isRequiresExpiryDate() && req.expiryDate() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Expiry date is required for this category.");
        }

        User actor = requireActor(principal);
        DocumentVisibility oldVisibility = doc.getVisibility();
        doc.setTitle(req.title().trim());
        doc.setDescription(req.description() != null && !req.description().isBlank() ? req.description().trim() : null);
        doc.setIssueDate(req.issueDate());
        doc.setExpiryDate(req.expiryDate());

        // Re-evaluate expiry if expiryDate was extended into the future while previously EXPIRED
        LocalDate today = businessToday();
        if (doc.getStatus() == DocumentStatus.EXPIRED && (req.expiryDate() == null || !req.expiryDate().isBefore(today))) {
            doc.setStatus(doc.getLastVerificationStatus() != null ? doc.getLastVerificationStatus() : DocumentStatus.VERIFIED);
        } else if (req.expiryDate() != null && req.expiryDate().isBefore(today)) {
            doc.setStatus(DocumentStatus.EXPIRED);
        }

        if (req.visibility() != null) {
            accessService.validateVisibilityRule(doc.getCategory(), req.visibility());
            doc.setVisibility(req.visibility());
        }
        if (req.departmentId() != null) {
            Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Department not found."));
            doc.setDepartment(dept);
        }
        if (doc.getVisibility() == DocumentVisibility.AUTHORIZED_DEPARTMENT && doc.getDepartment() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Department must be specified for department-scoped visibility.");
        }
        if (req.requiresAcknowledgment() != null && doc.getCategory().getCategoryType() == CategoryType.COMPANY) {
            doc.setRequiresAcknowledgment(req.requiresAcknowledgment());
            if (req.requiresAcknowledgment() && doc.getAcknowledgmentVersionRequired() == null) {
                doc.setAcknowledgmentVersionRequired(doc.getCurrentVersion());
            }
        }
        if (req.legalHold() != null && principal.getUser().getRole() == Role.SUPER_ADMIN) {
            doc.setLegalHold(req.legalHold());
        }

        Document saved = documentRepository.save(doc);
        if (oldVisibility != saved.getVisibility()) {
            recordAudit(saved, DocumentAuditAction.VISIBILITY_CHANGED, actor, "Visibility updated",
                "from=" + oldVisibility + ",to=" + saved.getVisibility());
        } else {
            recordAudit(saved, DocumentAuditAction.METADATA_UPDATED, actor, "Metadata updated", "title=" + saved.getTitle());
        }
        return enrichResponse(saved, accessService.resolveCurrentEmployee(principal), today);
    }

    @Transactional
    public DocumentVersionResponse addVersion(
        UUID documentId,
        String changeReason,
        LocalDate newExpiryDate,
        boolean requireNewAcknowledgment,
        MultipartFile file,
        AuthUserPrincipal principal
    ) {
        Document locked = documentRepository.findLockedById(documentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        Document doc = documentRepository.findWithDetailsById(locked.getId()).orElse(locked);

        if (!accessService.canAddVersion(doc, principal)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized to upload a new version for this document.");
        }
        if (doc.getStatus() == DocumentStatus.ARCHIVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot add versions to an archived document.");
        }

        User actor = requireActor(principal);
        DocumentStorageService.StoredDocumentFile stored = storageService.store(file, doc.getCategory());
        int nextVersion = doc.getCurrentVersion() + 1;

        DocumentVersion ver = new DocumentVersion();
        ver.setDocument(doc);
        ver.setVersionNumber(nextVersion);
        ver.setOriginalFileName(stored.originalFileName());
        ver.setInternalStorageKey(stored.internalStorageKey());
        ver.setContentType(stored.contentType());
        ver.setFileSize(stored.fileSize());
        ver.setChecksum(stored.checksum());
        ver.setScanNote(stored.scanNote());
        ver.setUploadedBy(actor);
        ver.setUploadDate(OffsetDateTime.now(clock));
        ver.setChangeReason(changeReason != null && !changeReason.isBlank() ? changeReason.trim() : "Updated version v" + nextVersion);

        DocumentVersion savedVer = versionRepository.save(ver);
        doc.setCurrentVersion(nextVersion);

        if (newExpiryDate != null) {
            if (doc.getIssueDate() != null && newExpiryDate.isBefore(doc.getIssueDate())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Expiry date cannot be earlier than issue date.");
            }
            doc.setExpiryDate(newExpiryDate);
        }

        if (doc.getCategory().getCategoryType() == CategoryType.COMPANY) {
            if (doc.isRequiresAcknowledgment() && requireNewAcknowledgment) {
                doc.setAcknowledgmentVersionRequired(nextVersion);
            }
        } else if (doc.getCategory().isRequiresVerification()) {
            // New uploaded employee version never inherits verification status from an older version.
            doc.setStatus(DocumentStatus.PENDING_VERIFICATION);
            doc.setLastVerificationStatus(DocumentStatus.PENDING_VERIFICATION);
            doc.setRejectionReason(null);
        } else {
            doc.setStatus(DocumentStatus.VERIFIED);
            doc.setLastVerificationStatus(DocumentStatus.VERIFIED);
            doc.setVerifiedBy(actor);
            doc.setVerifiedAt(OffsetDateTime.now(clock));
            doc.setVerifiedVersionNumber(nextVersion);
        }

        documentRepository.save(doc);

        // If this document fulfills a rejected/pending DocumentRequest, move request to UNDER_REVIEW
        List<DocumentRequest> linkedReqs = requestRepository.findBySubmittedDocument_Id(doc.getId());
        for (DocumentRequest linked : linkedReqs) {
            if (linked.getStatus() == DocumentRequestStatus.REJECTED || linked.getStatus() == DocumentRequestStatus.PENDING) {
                linked.setStatus(doc.getCategory().isRequiresVerification()
                    ? DocumentRequestStatus.UNDER_REVIEW
                    : DocumentRequestStatus.COMPLETED);
                linked.setReviewComment(null);
                if (linked.getStatus() == DocumentRequestStatus.COMPLETED) {
                    linked.setCompletedAt(OffsetDateTime.now(clock));
                }
                requestRepository.save(linked);
            }
        }

        recordAudit(
            doc,
            DocumentAuditAction.VERSION_ADDED,
            actor,
            ver.getChangeReason(),
            "version=" + nextVersion + ",fileName=" + stored.originalFileName()
        );

        if (doc.getStatus() == DocumentStatus.PENDING_VERIFICATION) {
            eventPublisher.publishEvent(new DocumentLifecycleEvent(
                DocumentLifecycleEvent.Kind.DOCUMENT_UPLOADED_FOR_VERIFICATION,
                doc.getId(),
                "DOCUMENT",
                doc.getDocumentCode() + " - " + doc.getTitle(),
                "Version v" + nextVersion + " uploaded for review",
                actor.getId(),
                actor.getEmail(),
                findActiveUserIds(Role.HR_ADMIN, Role.SUPER_ADMIN),
                "v" + nextVersion
            ));
        }

        if (doc.getCategory().getCategoryType() == CategoryType.COMPANY && doc.isPublished() && doc.isRequiresAcknowledgment() && requireNewAcknowledgment) {
            publishCompanyPolicyNotifications(doc, actor, true);
        }

        return mapper.toVersionResponse(savedVer);
    }

    public List<DocumentVersionResponse> listVersions(UUID documentId, AuthUserPrincipal principal) {
        Document doc = documentRepository.findWithDetailsById(documentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        accessService.assertCanViewDocument(doc, principal);
        return versionRepository.findByDocument_IdOrderByVersionNumberDesc(documentId).stream()
            .map(mapper::toVersionResponse)
            .toList();
    }

    @Transactional
    public DocumentResponse verifyDocument(UUID documentId, DocumentActionRequest req, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        Document locked = documentRepository.findLockedById(documentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        Document doc = documentRepository.findWithDetailsById(locked.getId()).orElse(locked);

        if (doc.getStatus() == DocumentStatus.ARCHIVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot verify an archived document.");
        }
        if (doc.getVerifiedVersionNumber() != null
            && doc.getVerifiedVersionNumber() == doc.getCurrentVersion()
            && doc.getLastVerificationStatus() == DocumentStatus.VERIFIED) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Current version v" + doc.getCurrentVersion() + " is already verified."
            );
        }

        User reviewer = requireActor(principal);
        LocalDate today = businessToday();
        boolean alreadyExpired = doc.getExpiryDate() != null && doc.getExpiryDate().isBefore(today);

        doc.setLastVerificationStatus(DocumentStatus.VERIFIED);
        doc.setStatus(alreadyExpired ? DocumentStatus.EXPIRED : DocumentStatus.VERIFIED);
        doc.setVerifiedBy(reviewer);
        doc.setVerifiedAt(OffsetDateTime.now(clock));
        doc.setVerifiedVersionNumber(doc.getCurrentVersion());
        doc.setRejectionReason(null);
        Document saved = documentRepository.save(doc);

        // Transactionally complete any DocumentRequest linked to this document
        List<DocumentRequest> linkedReqs = requestRepository.findBySubmittedDocument_Id(doc.getId());
        for (DocumentRequest reqItem : linkedReqs) {
            if (reqItem.getStatus() != DocumentRequestStatus.CANCELLED && reqItem.getStatus() != DocumentRequestStatus.COMPLETED) {
                reqItem.setStatus(DocumentRequestStatus.COMPLETED);
                reqItem.setCompletedAt(OffsetDateTime.now(clock));
                reqItem.setReviewComment(req != null && req.reason() != null && !req.reason().isBlank() ? req.reason().trim() : "Verified by HR");
                requestRepository.save(reqItem);
            }
        }

        recordAudit(
            saved,
            DocumentAuditAction.VERIFIED,
            reviewer,
            req != null && req.reason() != null ? req.reason().trim() : "Verified current version v" + doc.getCurrentVersion(),
            "version=" + doc.getCurrentVersion()
        );

        notifyOwnerUser(
            saved,
            reviewer,
            DocumentLifecycleEvent.Kind.DOCUMENT_VERIFIED,
            saved.getDocumentCode() + " (" + saved.getTitle() + ")",
            "Verified version v" + doc.getCurrentVersion(),
            "ver:" + saved.getCurrentVersion()
        );

        return enrichResponse(saved, accessService.resolveCurrentEmployee(principal), today);
    }

    @Transactional
    public DocumentResponse rejectDocument(UUID documentId, DocumentActionRequest req, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        if (req == null || req.reason() == null || req.reason().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A meaningful rejection reason is required.");
        }

        Document locked = documentRepository.findLockedById(documentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        Document doc = documentRepository.findWithDetailsById(locked.getId()).orElse(locked);

        if (doc.getStatus() == DocumentStatus.ARCHIVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot reject an archived document.");
        }

        User reviewer = requireActor(principal);
        String reason = req.reason().trim();
        doc.setStatus(DocumentStatus.REJECTED);
        doc.setLastVerificationStatus(DocumentStatus.REJECTED);
        doc.setVerifiedBy(reviewer);
        doc.setVerifiedAt(OffsetDateTime.now(clock));
        doc.setVerifiedVersionNumber(doc.getCurrentVersion());
        doc.setRejectionReason(reason);
        Document saved = documentRepository.save(doc);

        List<DocumentRequest> linkedReqs = requestRepository.findBySubmittedDocument_Id(doc.getId());
        for (DocumentRequest reqItem : linkedReqs) {
            if (reqItem.getStatus() != DocumentRequestStatus.CANCELLED && reqItem.getStatus() != DocumentRequestStatus.COMPLETED) {
                reqItem.setStatus(DocumentRequestStatus.REJECTED);
                reqItem.setReviewComment(reason);
                requestRepository.save(reqItem);
            }
        }

        recordAudit(saved, DocumentAuditAction.REJECTED, reviewer, reason, "version=" + doc.getCurrentVersion());
        notifyOwnerUser(
            saved,
            reviewer,
            DocumentLifecycleEvent.Kind.DOCUMENT_REJECTED,
            saved.getDocumentCode() + " (" + saved.getTitle() + ")",
            reason,
            "rej:" + saved.getCurrentVersion() + ":" + OffsetDateTime.now(clock).toEpochSecond()
        );

        return enrichResponse(saved, accessService.resolveCurrentEmployee(principal), businessToday());
    }

    @Transactional
    public DocumentResponse publishCompanyDocument(UUID documentId, DocumentActionRequest req, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        Document locked = documentRepository.findLockedById(documentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        Document doc = documentRepository.findWithDetailsById(locked.getId()).orElse(locked);

        if (doc.getCategory().getCategoryType() != CategoryType.COMPANY) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only COMPANY category documents can be published to the library.");
        }
        if (doc.getStatus() == DocumentStatus.ARCHIVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Restore archived document before publishing.");
        }

        User actor = requireActor(principal);
        doc.setPublished(true);
        doc.setPublishedAt(OffsetDateTime.now(clock));
        doc.setStatus(DocumentStatus.VERIFIED);
        doc.setLastVerificationStatus(DocumentStatus.VERIFIED);
        doc.setVerifiedBy(actor);
        doc.setVerifiedAt(OffsetDateTime.now(clock));
        doc.setVerifiedVersionNumber(doc.getCurrentVersion());

        boolean requireNewAck = doc.isRequiresAcknowledgment()
            && (doc.getAcknowledgmentVersionRequired() == null
                || (req != null && Boolean.TRUE.equals(req.requireNewAcknowledgment())));
        if (requireNewAck) {
            doc.setAcknowledgmentVersionRequired(doc.getCurrentVersion());
        }

        Document saved = documentRepository.save(doc);
        recordAudit(
            saved,
            DocumentAuditAction.PUBLISHED,
            actor,
            req != null && req.reason() != null ? req.reason().trim() : "Published to company document library",
            "version=" + doc.getCurrentVersion() + ",requireAck=" + doc.isRequiresAcknowledgment()
        );
        publishCompanyPolicyNotifications(saved, actor, requireNewAck);
        return enrichResponse(saved, accessService.resolveCurrentEmployee(principal), businessToday());
    }

    @Transactional
    public DocumentAcknowledgmentResponse acknowledgeDocument(UUID documentId, AuthUserPrincipal principal) {
        Employee emp = accessService.requireCurrentEmployee(principal);
        Document doc = documentRepository.findWithDetailsById(documentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        accessService.assertCanViewDocument(doc, principal);

        if (doc.getCategory().getCategoryType() != CategoryType.COMPANY || !doc.isPublished() || doc.getStatus() == DocumentStatus.ARCHIVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only active published company documents can be acknowledged.");
        }

        DocumentVersion currentVer = versionRepository.findByDocument_IdAndVersionNumber(doc.getId(), doc.getCurrentVersion())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Current document version missing."));

        if (acknowledgmentRepository.existsByDocument_IdAndDocumentVersion_IdAndEmployee_Id(doc.getId(), currentVer.getId(), emp.getId())) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "You have already acknowledged version v" + currentVer.getVersionNumber() + " of this document."
            );
        }

        DocumentAcknowledgment ack = new DocumentAcknowledgment();
        ack.setDocument(doc);
        ack.setDocumentVersion(currentVer);
        ack.setEmployee(emp);
        ack.setAcknowledgedAt(OffsetDateTime.now(clock));

        DocumentAcknowledgment savedAck;
        try {
            savedAck = acknowledgmentRepository.saveAndFlush(ack);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "Duplicate acknowledgment rejected.");
        }

        User actor = requireActor(principal);
        recordAudit(doc, DocumentAuditAction.ACKNOWLEDGED, actor, "Policy acknowledged", "version=" + currentVer.getVersionNumber());
        eventPublisher.publishEvent(new DocumentLifecycleEvent(
            DocumentLifecycleEvent.Kind.POLICY_ACKNOWLEDGED,
            doc.getId(),
            "DOCUMENT",
            doc.getDocumentCode() + " v" + currentVer.getVersionNumber(),
            emp.getEmployeeCode() + " acknowledged policy",
            actor.getId(),
            actor.getEmail(),
            List.of(),
            "ack:" + currentVer.getVersionNumber() + ":" + emp.getId()
        ));

        return mapper.toAcknowledgmentResponse(savedAck);
    }

    public List<DocumentAcknowledgmentResponse> listAcknowledgments(UUID documentId, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        if (!documentRepository.existsById(documentId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Document not found.");
        }
        return acknowledgmentRepository.findByDocument_IdOrderByAcknowledgedAtDesc(documentId).stream()
            .map(mapper::toAcknowledgmentResponse)
            .toList();
    }

    @Transactional
    public DocumentResponse archiveDocument(UUID documentId, DocumentActionRequest req, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        Document locked = documentRepository.findLockedById(documentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        Document doc = documentRepository.findWithDetailsById(locked.getId()).orElse(locked);

        if (doc.getStatus() == DocumentStatus.ARCHIVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Document is already archived.");
        }

        User actor = requireActor(principal);
        doc.setPreviousStatusBeforeArchive(doc.getStatus());
        doc.setStatus(DocumentStatus.ARCHIVED);
        doc.setArchivedAt(OffsetDateTime.now(clock));
        doc.setArchivedBy(actor);
        Document saved = documentRepository.save(doc);

        String reason = req != null && req.reason() != null && !req.reason().isBlank() ? req.reason().trim() : "Archived by HR";
        recordAudit(saved, DocumentAuditAction.ARCHIVED, actor, reason, "previousStatus=" + saved.getPreviousStatusBeforeArchive());
        eventPublisher.publishEvent(new DocumentLifecycleEvent(
            DocumentLifecycleEvent.Kind.DOCUMENT_ARCHIVED,
            saved.getId(),
            "DOCUMENT",
            saved.getDocumentCode() + " - " + saved.getTitle(),
            reason,
            actor.getId(),
            actor.getEmail(),
            List.of(),
            "arch:" + saved.getUpdatedAt().toEpochSecond()
        ));

        return enrichResponse(saved, accessService.resolveCurrentEmployee(principal), businessToday());
    }

    @Transactional
    public DocumentResponse restoreDocument(UUID documentId, DocumentActionRequest req, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        Document locked = documentRepository.findLockedById(documentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        Document doc = documentRepository.findWithDetailsById(locked.getId()).orElse(locked);

        if (doc.getStatus() != DocumentStatus.ARCHIVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only archived documents can be restored.");
        }

        User actor = requireActor(principal);
        LocalDate today = businessToday();
        DocumentStatus restoredStatus = doc.getPreviousStatusBeforeArchive() != null
            ? doc.getPreviousStatusBeforeArchive()
            : (doc.getCategory().getCategoryType() == CategoryType.COMPANY && !doc.isPublished()
                ? DocumentStatus.DRAFT
                : (doc.getLastVerificationStatus() != null ? doc.getLastVerificationStatus() : DocumentStatus.PENDING_VERIFICATION));
        if (doc.getExpiryDate() != null && doc.getExpiryDate().isBefore(today)) {
            restoredStatus = DocumentStatus.EXPIRED;
        }
        doc.setStatus(restoredStatus);
        doc.setArchivedAt(null);
        doc.setArchivedBy(null);
        doc.setPreviousStatusBeforeArchive(null);
        Document saved = documentRepository.save(doc);

        String reason = req != null && req.reason() != null && !req.reason().isBlank() ? req.reason().trim() : "Restored from archive";
        recordAudit(saved, DocumentAuditAction.RESTORED, actor, reason, "restoredStatus=" + restoredStatus);
        return enrichResponse(saved, accessService.resolveCurrentEmployee(principal), today);
    }

    @Transactional(readOnly = false)
    public DocumentDownloadPayload downloadCurrentVersion(UUID documentId, AuthUserPrincipal principal) {
        Document doc = documentRepository.findWithDetailsById(documentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        accessService.assertCanViewDocument(doc, principal);

        DocumentVersion ver = versionRepository.findByDocument_IdAndVersionNumber(doc.getId(), doc.getCurrentVersion())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Current document version file not found."));
        return streamVersionAndAudit(doc, ver, requireActor(principal));
    }

    @Transactional(readOnly = false)
    public DocumentDownloadPayload downloadSpecificVersion(UUID documentId, UUID versionId, AuthUserPrincipal principal) {
        Document doc = documentRepository.findWithDetailsById(documentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found."));
        accessService.assertCanViewDocument(doc, principal);

        DocumentVersion ver = versionRepository.findWithDetailsByIdAndDocument_Id(versionId, documentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document version not found."));
        return streamVersionAndAudit(doc, ver, requireActor(principal));
    }

    public List<DocumentAuditLogResponse> getAuditLogs(UUID documentId, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        if (!documentRepository.existsById(documentId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Document not found.");
        }
        return auditLogRepository.findByDocument_IdOrderByPerformedAtDesc(documentId).stream()
            .map(mapper::toAuditResponse)
            .toList();
    }

    public EmployeeDocumentsOverviewResponse getEmployeeOverview(UUID employeeId, AuthUserPrincipal principal) {
        Employee target = employeeRepository.findWithDetailsById(employeeId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found."));
        Employee viewer = accessService.resolveCurrentEmployee(principal);
        User actor = requireActor(principal);
        boolean isAdmin = accessService.isAdmin(actor.getRole());
        boolean isSelf = viewer != null && viewer.getId().equals(target.getId());

        if (!isAdmin && !isSelf) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to view this employee's document portfolio.");
        }

        LocalDate today = businessToday();
        List<Document> empDocs = documentRepository.findByOwnerEmployee_IdAndStatusNotOrderByUpdatedAtDesc(target.getId(), DocumentStatus.ARCHIVED)
            .stream()
            .filter(d -> accessService.canViewDocument(d, principal, viewer))
            .toList();
        List<DocumentResponse> docDtos = empDocs.stream().map(d -> enrichResponse(d, viewer, today)).toList();

        int verifiedCount = (int) docDtos.stream().filter(d -> d.status() == DocumentStatus.VERIFIED).count();
        int pendingCount = (int) docDtos.stream().filter(d -> d.status() == DocumentStatus.PENDING_VERIFICATION).count();
        int rejectedCount = (int) docDtos.stream().filter(d -> d.status() == DocumentStatus.REJECTED).count();
        int expiringSoonCount = (int) docDtos.stream().filter(d -> !d.expired() && d.daysUntilExpiry() != null && d.daysUntilExpiry() <= 30).count();

        Set<UUID> verifiedCatIds = docDtos.stream()
            .filter(d -> d.status() == DocumentStatus.VERIFIED)
            .map(DocumentResponse::categoryId)
            .collect(Collectors.toSet());
        List<String> missingCategories = categoryRepository.findByCategoryTypeAndRequiredTrueAndActiveTrueOrderByNameAsc(CategoryType.EMPLOYEE)
            .stream()
            .filter(cat -> !verifiedCatIds.contains(cat.getId()))
            .map(DocumentCategory::getName)
            .toList();

        int pendingRequestsCount = (int) requestRepository.countByEmployee_IdAndStatusIn(
            target.getId(),
            EnumSet.of(DocumentRequestStatus.PENDING, DocumentRequestStatus.SUBMITTED, DocumentRequestStatus.UNDER_REVIEW, DocumentRequestStatus.REJECTED)
        );

        // Recruitment integration (Module 8): surface resume and approved/accepted offers safely
        List<EmployeeDocumentsOverviewResponse.LinkedExternalDocumentItem> recruitmentItems = new ArrayList<>();
        JobApplicationRepository jobAppRepo = recruitmentAppRepoProvider.getIfAvailable();
        JobOfferRepository offerRepo = recruitmentOfferRepoProvider.getIfAvailable();
        if (jobAppRepo != null) {
            List<JobApplication> hiredApps = jobAppRepo.findAll((root, query, cb) -> cb.equal(root.get("hiredEmployee").get("id"), target.getId()));
            for (JobApplication app : hiredApps) {
                if (isAdmin && app.getCandidate() != null && app.getCandidate().getResumeStorageKey() != null) {
                    recruitmentItems.add(new EmployeeDocumentsOverviewResponse.LinkedExternalDocumentItem(
                        "RECRUITMENT_RESUME",
                        app.getCandidate().getId(),
                        app.getCandidate().getCandidateCode(),
                        "Candidate Resume - " + app.getCandidate().getResumeOriginalFilename(),
                        "Candidate Resume",
                        "LINKED_ON_HIRE",
                        app.getApplicationDate() != null ? app.getApplicationDate().toString() : "",
                        "/recruitment/candidates/" + app.getCandidate().getId() + "/resume"
                    ));
                }
                if (offerRepo != null) {
                    for (JobOffer offer : offerRepo.findByJobApplication_IdOrderByRevisionNumberDesc(app.getId())) {
                        if (EnumSet.of(OfferStatus.APPROVED, OfferStatus.RELEASED, OfferStatus.ACCEPTED).contains(offer.getStatus())) {
                            // Offer compensation PDF stays strictly HR/SUPER_ADMIN here unless downloaded through self-service when explicitly authorized
                            if (isAdmin) {
                                recruitmentItems.add(new EmployeeDocumentsOverviewResponse.LinkedExternalDocumentItem(
                                    "RECRUITMENT_OFFER",
                                    offer.getId(),
                                    offer.getOfferNumber(),
                                    "Offer Letter - " + offer.getDesignation(),
                                    "Approved Offer Letter",
                                    offer.getStatus().name(),
                                    offer.getProposedJoiningDate() != null ? offer.getProposedJoiningDate().toString() : "",
                                    "/recruitment/offers/" + offer.getId() + "/download"
                                ));
                            }
                        }
                    }
                }
            }
        }

        // Payroll integration (Module 7): surface published payslips strictly to self or HR/SUPER_ADMIN via existing payslip download endpoints
        List<EmployeeDocumentsOverviewResponse.LinkedExternalDocumentItem> payrollItems = new ArrayList<>();
        PayslipRepository payslipRepo = payslipRepoProvider.getIfAvailable();
        if (payslipRepo != null && (isSelf || isAdmin)) {
            Page<Payslip> payslips = payslipRepo.findByEmployee_IdAndStatusOrderByPayrollYearDescPayrollMonthDesc(
                target.getId(),
                PayslipStatus.PUBLISHED,
                PageRequest.of(0, 6)
            );
            for (Payslip ps : payslips) {
                payrollItems.add(new EmployeeDocumentsOverviewResponse.LinkedExternalDocumentItem(
                    "PAYROLL_PAYSLIP",
                    ps.getId(),
                    ps.getPayslipNumber(),
                    "Payslip " + String.format("%02d/%d", ps.getPayrollMonth(), ps.getPayrollYear()),
                    "Published Payslip",
                    ps.getStatus().name(),
                    ps.getPublishedAt() != null ? ps.getPublishedAt().toLocalDate().toString() : "",
                    isSelf ? "/payroll/my/payslips/" + ps.getId() + "/pdf" : "/payroll/payslips/" + ps.getId() + "/pdf"
                ));
            }
        }

        return new EmployeeDocumentsOverviewResponse(
            target.getId(),
            target.getEmployeeCode(),
            (target.getFirstName() + " " + target.getLastName()).trim(),
            verifiedCount,
            pendingCount,
            rejectedCount,
            expiringSoonCount,
            pendingRequestsCount,
            missingCategories,
            docDtos,
            recruitmentItems,
            payrollItems
        );
    }

    public DocumentResponse enrichResponse(Document doc, Employee viewer, LocalDate today) {
        DocumentVersion currentVer = versionRepository.findByDocument_IdAndVersionNumber(doc.getId(), doc.getCurrentVersion()).orElse(null);
        boolean ackByViewer = false;
        long ackCount = 0L;
        if (doc.getCategory().getCategoryType() == CategoryType.COMPANY && doc.isRequiresAcknowledgment()) {
            Integer requiredVerNum = doc.getAcknowledgmentVersionRequired() != null
                ? doc.getAcknowledgmentVersionRequired()
                : doc.getCurrentVersion();
            DocumentVersion reqVer = versionRepository.findByDocument_IdAndVersionNumber(doc.getId(), requiredVerNum).orElse(currentVer);
            if (reqVer != null) {
                ackCount = acknowledgmentRepository.findByDocument_IdAndDocumentVersion_IdOrderByAcknowledgedAtDesc(doc.getId(), reqVer.getId()).size();
                if (viewer != null) {
                    ackByViewer = acknowledgmentRepository.existsByDocument_IdAndDocumentVersion_IdAndEmployee_Id(doc.getId(), reqVer.getId(), viewer.getId());
                }
            }
        }
        return mapper.toDocumentResponse(doc, currentVer, today, ackByViewer, ackCount);
    }

    private DocumentDownloadPayload streamVersionAndAudit(Document doc, DocumentVersion ver, User actor) {
        Resource resource = storageService.loadAsResource(ver.getInternalStorageKey());
        recordAudit(
            doc,
            DocumentAuditAction.DOWNLOADED,
            actor,
            "Downloaded version v" + ver.getVersionNumber(),
            "fileName=" + ver.getOriginalFileName()
        );
        return new DocumentDownloadPayload(ver.getOriginalFileName(), ver.getContentType(), ver.getFileSize(), resource);
    }

    private DocumentCategory requireActiveCategory(UUID categoryId) {
        DocumentCategory cat = categoryRepository.findById(categoryId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document category not found."));
        if (!cat.isActive()) {
            throw new ApiException(HttpStatus.CONFLICT, "Document category '" + cat.getName() + "' is currently inactive.");
        }
        return cat;
    }

    private DocumentVisibility resolveInitialVisibility(DocumentCategory category, DocumentVisibility requested) {
        if (requested != null) {
            return requested;
        }
        return switch (category.getCategoryType()) {
            case COMPANY -> DocumentVisibility.COMPANY_WIDE;
            case PAYROLL -> DocumentVisibility.OWNER_AND_AUTHORIZED_HR;
            default -> DocumentVisibility.OWNER_AND_AUTHORIZED_HR;
        };
    }

    private User requireActor(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        return userRepository.findById(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user not found."));
    }

    private void recordAudit(Document doc, DocumentAuditAction action, User actor, String reason, String metadata) {
        DocumentAuditLog log = new DocumentAuditLog();
        log.setDocument(doc);
        log.setAction(action);
        log.setPerformedBy(actor);
        log.setPerformedAt(OffsetDateTime.now(clock));
        log.setReason(reason);
        log.setRelevantMetadata(metadata);
        auditLogRepository.save(log);
    }

    private void notifyOwnerUser(
        Document doc,
        User actor,
        DocumentLifecycleEvent.Kind kind,
        String titleContext,
        String detailNote,
        String dedupSuffix
    ) {
        if (doc.getOwnerEmployee() == null || doc.getOwnerEmployee().getUser() == null) {
            return;
        }
        eventPublisher.publishEvent(new DocumentLifecycleEvent(
            kind,
            doc.getId(),
            "DOCUMENT",
            titleContext,
            detailNote,
            actor.getId(),
            actor.getEmail(),
            List.of(doc.getOwnerEmployee().getUser().getId()),
            dedupSuffix
        ));
    }

    private void publishCompanyPolicyNotifications(Document doc, User actor, boolean ackRequired) {
        List<User> activeUsers = userRepository.findByRoleInAndStatus(
            EnumSet.of(Role.SUPER_ADMIN, Role.HR_ADMIN, Role.SENIOR_MANAGER, Role.EMPLOYEE),
            AccountStatus.ACTIVE
        );
        List<UUID> targets = new ArrayList<>();
        for (User u : activeUsers) {
            if (doc.getVisibility() == DocumentVisibility.COMPANY_WIDE) {
                targets.add(u.getId());
            } else if (doc.getVisibility() == DocumentVisibility.AUTHORIZED_DEPARTMENT && doc.getDepartment() != null) {
                if (u.getDepartment() != null && u.getDepartment().equalsIgnoreCase(doc.getDepartment().getDepartmentName())) {
                    targets.add(u.getId());
                }
            }
        }
        if (targets.isEmpty()) {
            return;
        }
        eventPublisher.publishEvent(new DocumentLifecycleEvent(
            ackRequired ? DocumentLifecycleEvent.Kind.POLICY_ACKNOWLEDGMENT_REQUIRED : DocumentLifecycleEvent.Kind.POLICY_PUBLISHED,
            doc.getId(),
            "DOCUMENT",
            doc.getDocumentCode() + " - " + doc.getTitle() + " (v" + doc.getCurrentVersion() + ")",
            ackRequired ? "Acknowledgment required for published policy update" : "New company policy published",
            actor.getId(),
            actor.getEmail(),
            targets,
            "pub:v" + doc.getCurrentVersion()
        ));
    }

    private List<UUID> findActiveUserIds(Role... roles) {
        return userRepository.findByRoleInAndStatus(List.of(roles), AccountStatus.ACTIVE).stream()
            .map(User::getId)
            .toList();
    }

    private String generateUniqueDocCode() {
        int year = businessToday().getYear();
        for (int i = 0; i < 20; i++) {
            String candidate = String.format("DOC-%d-%04d", year, ThreadLocalRandom.current().nextInt(1000, 9999));
            if (!documentRepository.existsByDocumentCodeIgnoreCase(candidate)) {
                return candidate;
            }
        }
        return "DOC-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
    }

    public record DocumentDownloadPayload(
        String fileName,
        String contentType,
        long fileSize,
        Resource resource
    ) {
    }
}
