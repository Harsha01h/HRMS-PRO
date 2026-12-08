package com.hrmspro.modules.documents.controller;

import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.dto.DocumentCategoryRequest;
import com.hrmspro.modules.documents.dto.DocumentCategoryResponse;
import com.hrmspro.modules.documents.service.DocumentCategoryService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/document-categories")
@SecurityRequirement(name = "bearerAuth")
public class DocumentCategoryController {

    private final DocumentCategoryService categoryService;

    public DocumentCategoryController(DocumentCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<DocumentCategoryResponse> listCategories(
        @RequestParam(required = false) CategoryType type,
        @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return categoryService.listCategories(type, activeOnly);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<DocumentCategoryResponse> createCategory(
        @Valid @RequestBody DocumentCategoryRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.createCategory(request, principal));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public DocumentCategoryResponse updateCategory(
        @PathVariable UUID id,
        @Valid @RequestBody DocumentCategoryRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return categoryService.updateCategory(id, request, principal);
    }
}
