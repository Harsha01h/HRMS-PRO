package com.hrmspro.modules.documents.controller;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.documents.domain.DocumentRequestStatus;
import com.hrmspro.modules.documents.dto.DocumentActionRequest;
import com.hrmspro.modules.documents.dto.DocumentRequestCreateDto;
import com.hrmspro.modules.documents.dto.DocumentRequestResponse;
import com.hrmspro.modules.documents.service.DocumentRequestService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/document-requests")
@SecurityRequirement(name = "bearerAuth")
public class DocumentRequestController {

    private final DocumentRequestService requestService;

    public DocumentRequestController(DocumentRequestService requestService) {
        this.requestService = requestService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<DocumentRequestResponse> createRequest(
        @Valid @RequestBody DocumentRequestCreateDto request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.createRequest(request, principal));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PageResponse<DocumentRequestResponse> listRequests(
        @RequestParam(required = false) UUID employeeId,
        @RequestParam(required = false) DocumentRequestStatus status,
        @RequestParam(required = false) Boolean overdueOnly,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return requestService.listRequests(employeeId, status, overdueOnly, page, size, principal);
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public List<DocumentRequestResponse> listMyRequests(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return requestService.listMyRequests(principal);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public DocumentRequestResponse getRequest(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return requestService.getRequest(id, principal);
    }

    @PostMapping(value = "/{id}/submit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public DocumentRequestResponse submitRequest(
        @PathVariable UUID id,
        @RequestParam(required = false) String title,
        @RequestParam(required = false) String description,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate issueDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate,
        @RequestParam(required = false) String changeReason,
        @RequestParam("file") MultipartFile file,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return requestService.submitForRequest(id, title, description, issueDate, expiryDate, changeReason, file, principal);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public DocumentRequestResponse cancelRequest(
        @PathVariable UUID id,
        @Valid @RequestBody DocumentActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return requestService.cancelRequest(id, request, principal);
    }
}
