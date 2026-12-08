package com.hrmspro.modules.documents.service;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.documents.config.DocumentsProperties;
import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.modules.documents.domain.DocumentRequest;
import com.hrmspro.modules.documents.domain.DocumentRequestStatus;
import com.hrmspro.modules.documents.domain.DocumentVisibility;
import com.hrmspro.modules.documents.dto.DocumentActionRequest;
import com.hrmspro.modules.documents.dto.DocumentRequestCreateDto;
import com.hrmspro.modules.documents.dto.DocumentRequestResponse;
import com.hrmspro.modules.documents.repository.DocumentCategoryRepository;
import com.hrmspro.modules.documents.repository.DocumentRepository;
import com.hrmspro.modules.documents.repository.DocumentRequestRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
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
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
public class DocumentRequestService {

    private static final int MAX_PAGE_SIZE = 50;

    private final DocumentRequestRepository requestRepository;
    private final DocumentCategoryRepository categoryRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final DocumentService documentService;
    private final DocumentAccessService accessService;
    private final DocumentMapper mapper;
    private final DocumentsProperties properties;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public DocumentRequestService(
        DocumentRequestRepository requestRepository,
        DocumentCategoryRepository categoryRepository,
        EmployeeRepository employeeRepository,
        UserRepository userRepository,
        DocumentRepository documentRepository,
        DocumentService documentService,
        DocumentAccessService accessService,
        DocumentMapper mapper,
        DocumentsProperties properties,
        ApplicationEventPublisher eventPublisher,
        Clock clock
    ) {
        this.requestRepository = requestRepository;
        this.categoryRepository = categoryRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.documentRepository = documentRepository;
        this.documentService = documentService;
        this.accessService = accessService;
        this.mapper = mapper;
        this.properties = properties;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    private LocalDate businessToday() {
        return OffsetDateTime.now(clock).atZoneSameInstant(ZoneId.of(properties.getTimezone())).toLocalDate();
    }

    @Transactional
    public DocumentRequestResponse createRequest(DocumentRequestCreateDto req, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        LocalDate today = businessToday();
        if (req.dueDate().isBefore(today)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Document request due date cannot be in the past.");
        }

        Employee target = employeeRepository.findWithDetailsById(req.employeeId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Target employee not found."));
        DocumentCategory category = categoryRepository.findById(req.documentCategoryId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document category not found."));
        if (!category.isActive()) {
            throw new ApiException(HttpStatus.CONFLICT, "Document category is inactive.");
        }
        if (category.getCategoryType() != CategoryType.EMPLOYEE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Document requests must reference an EMPLOYEE document category.");
        }

        User actor = userRepository.findById(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user not found."));

        DocumentRequest dr = new DocumentRequest();
        dr.setRequestCode(generateUniqueCode());
        dr.setEmployee(target);
        dr.setDocumentCategory(category);
        dr.setTitle(req.title().trim());
        dr.setInstructions(req.instructions().trim());
        dr.setRequestedBy(actor);
        dr.setRequestedAt(OffsetDateTime.now(clock));
        dr.setDueDate(req.dueDate());
        dr.setStatus(DocumentRequestStatus.PENDING);

        DocumentRequest saved = requestRepository.save(dr);

        if (target.getUser() != null) {
            eventPublisher.publishEvent(new DocumentLifecycleEvent(
                DocumentLifecycleEvent.Kind.DOCUMENT_REQUESTED,
                saved.getId(),
                "DOCUMENT_REQUEST",
                saved.getRequestCode() + " - " + saved.getTitle(),
                "Due by " + saved.getDueDate(),
                actor.getId(),
                actor.getEmail(),
                List.of(target.getUser().getId()),
                "new"
            ));
        }
        return mapper.toRequestResponse(saved, today);
    }

    public PageResponse<DocumentRequestResponse> listRequests(
        UUID employeeId,
        DocumentRequestStatus status,
        Boolean overdueOnly,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        accessService.requireHrOrSuperAdmin(principal);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        LocalDate today = businessToday();

        Specification<DocumentRequest> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (employeeId != null) {
                preds.add(cb.equal(root.get("employee").get("id"), employeeId));
            }
            if (status != null) {
                preds.add(cb.equal(root.get("status"), status));
            }
            if (Boolean.TRUE.equals(overdueOnly)) {
                preds.add(root.get("status").in(EnumSet.of(
                    DocumentRequestStatus.PENDING,
                    DocumentRequestStatus.SUBMITTED,
                    DocumentRequestStatus.UNDER_REVIEW,
                    DocumentRequestStatus.REJECTED
                )));
                preds.add(cb.lessThan(root.get("dueDate"), today));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };

        Page<DocumentRequest> result = requestRepository.findAll(
            spec,
            PageRequest.of(boundedPage, boundedSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return PageResponse.from(result.map(r -> mapper.toRequestResponse(r, today)));
    }

    public List<DocumentRequestResponse> listMyRequests(AuthUserPrincipal principal) {
        Employee self = accessService.requireCurrentEmployee(principal);
        LocalDate today = businessToday();
        Specification<DocumentRequest> spec = (root, query, cb) -> cb.equal(root.get("employee").get("id"), self.getId());
        return requestRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "dueDate")).stream()
            .map(r -> mapper.toRequestResponse(r, today))
            .toList();
    }

    public DocumentRequestResponse getRequest(UUID id, AuthUserPrincipal principal) {
        DocumentRequest dr = requestRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document request not found."));
        assertCanAccessRequest(dr, principal);
        return mapper.toRequestResponse(dr, businessToday());
    }

    @Transactional
    public DocumentRequestResponse submitForRequest(
        UUID requestId,
        String title,
        String description,
        LocalDate issueDate,
        LocalDate expiryDate,
        String changeReason,
        MultipartFile file,
        AuthUserPrincipal principal
    ) {
        DocumentRequest dr = requestRepository.findWithDetailsById(requestId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document request not found."));
        assertCanAccessRequest(dr, principal);

        if (!EnumSet.of(DocumentRequestStatus.PENDING, DocumentRequestStatus.REJECTED).contains(dr.getStatus())) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Document request in status " + dr.getStatus() + " cannot accept new submissions."
            );
        }

        DocumentCategory cat = dr.getDocumentCategory();
        Document submittedDoc;
        if (dr.getSubmittedDocument() != null) {
            documentService.addVersion(
                dr.getSubmittedDocument().getId(),
                changeReason != null && !changeReason.isBlank() ? changeReason : "Replacement submission for " + dr.getRequestCode(),
                expiryDate,
                false,
                file,
                principal
            );
            submittedDoc = documentRepository.findWithDetailsById(dr.getSubmittedDocument().getId())
                .orElse(dr.getSubmittedDocument());
        } else {
            String docTitle = (title != null && !title.isBlank()) ? title.trim() : dr.getTitle();
            var uploaded = documentService.performUpload(
                dr.getEmployee().getId(),
                cat.getId(),
                docTitle,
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
            submittedDoc = documentRepository.findWithDetailsById(uploaded.id())
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Uploaded document missing."));
        }

        dr.setSubmittedDocument(submittedDoc);
        dr.setReviewComment(null);
        if (cat.isRequiresVerification()) {
            dr.setStatus(DocumentRequestStatus.UNDER_REVIEW);
        } else {
            dr.setStatus(DocumentRequestStatus.COMPLETED);
            dr.setCompletedAt(OffsetDateTime.now(clock));
        }

        DocumentRequest saved = requestRepository.save(dr);
        return mapper.toRequestResponse(saved, businessToday());
    }

    @Transactional
    public DocumentRequestResponse cancelRequest(UUID id, DocumentActionRequest req, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        if (req == null || req.reason() == null || req.reason().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cancellation reason is required.");
        }
        DocumentRequest dr = requestRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document request not found."));
        if (dr.getStatus() == DocumentRequestStatus.COMPLETED || dr.getStatus() == DocumentRequestStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Request in status " + dr.getStatus() + " cannot be cancelled.");
        }
        dr.setStatus(DocumentRequestStatus.CANCELLED);
        dr.setCancellationReason(req.reason().trim());
        DocumentRequest saved = requestRepository.save(dr);
        return mapper.toRequestResponse(saved, businessToday());
    }

    private void assertCanAccessRequest(DocumentRequest dr, AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        if (accessService.isAdmin(principal.getUser().getRole())) {
            return;
        }
        boolean isOwner = dr.getEmployee().getUser() != null
            && dr.getEmployee().getUser().getId().equals(principal.getUser().getId());
        if (!isOwner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot access another employee's document request.");
        }
    }

    private String generateUniqueCode() {
        int year = businessToday().getYear();
        for (int i = 0; i < 20; i++) {
            String code = String.format("DREQ-%d-%04d", year, ThreadLocalRandom.current().nextInt(1000, 9999));
            if (!requestRepository.existsByRequestCodeIgnoreCase(code)) {
                return code;
            }
        }
        return "DREQ-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
    }
}
