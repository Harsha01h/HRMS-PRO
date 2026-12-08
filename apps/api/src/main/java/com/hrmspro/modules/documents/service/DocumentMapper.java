package com.hrmspro.modules.documents.service;

import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.domain.DocumentAcknowledgment;
import com.hrmspro.modules.documents.domain.DocumentAuditLog;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.modules.documents.domain.DocumentRequest;
import com.hrmspro.modules.documents.domain.DocumentRequestStatus;
import com.hrmspro.modules.documents.domain.DocumentStatus;
import com.hrmspro.modules.documents.domain.DocumentVersion;
import com.hrmspro.modules.documents.dto.DocumentAcknowledgmentResponse;
import com.hrmspro.modules.documents.dto.DocumentAuditLogResponse;
import com.hrmspro.modules.documents.dto.DocumentCategoryResponse;
import com.hrmspro.modules.documents.dto.DocumentRequestResponse;
import com.hrmspro.modules.documents.dto.DocumentResponse;
import com.hrmspro.modules.documents.dto.DocumentVersionResponse;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.user.domain.User;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import org.springframework.stereotype.Component;

@Component
public class DocumentMapper {

    public DocumentCategoryResponse toCategoryResponse(DocumentCategory c) {
        return new DocumentCategoryResponse(
            c.getId(),
            c.getName(),
            c.getCode(),
            c.getDescription(),
            c.getCategoryType(),
            c.isRequired(),
            c.isRequiresVerification(),
            c.isRequiresExpiryDate(),
            c.getAllowedFileTypes(),
            c.getMaximumFileSize(),
            c.isActive(),
            c.isSensitive(),
            c.getCreatedAt(),
            c.getUpdatedAt()
        );
    }

    public DocumentVersionResponse toVersionResponse(DocumentVersion v) {
        return new DocumentVersionResponse(
            v.getId(),
            v.getVersionNumber(),
            v.getOriginalFileName(),
            v.getContentType(),
            v.getFileSize(),
            v.getChecksum(),
            v.getScanNote(),
            v.getUploadedBy() != null ? v.getUploadedBy().getId() : null,
            formatUserName(v.getUploadedBy()),
            v.getUploadDate(),
            v.getChangeReason()
        );
    }

    public DocumentResponse toDocumentResponse(
        Document d,
        DocumentVersion currentVer,
        LocalDate businessToday,
        boolean acknowledgedByCurrentUser,
        long acknowledgmentCount
    ) {
        Employee owner = d.getOwnerEmployee();
        boolean expired = d.getStatus() == DocumentStatus.EXPIRED
            || (d.getExpiryDate() != null
                && d.getStatus() != DocumentStatus.ARCHIVED
                && d.getExpiryDate().isBefore(businessToday));
        Long daysUntilExpiry = d.getExpiryDate() != null
            ? ChronoUnit.DAYS.between(businessToday, d.getExpiryDate())
            : null;
        DocumentStatus effectiveStatus = (expired && d.getStatus() != DocumentStatus.ARCHIVED)
            ? DocumentStatus.EXPIRED
            : d.getStatus();

        return new DocumentResponse(
            d.getId(),
            d.getDocumentCode(),
            d.getTitle(),
            d.getDescription(),
            d.getCategory().getId(),
            d.getCategory().getCode(),
            d.getCategory().getName(),
            d.getCategory().getCategoryType(),
            d.getCategory().isSensitive(),
            d.getCategory().isRequiresVerification(),
            owner != null ? owner.getId() : null,
            owner != null ? owner.getEmployeeCode() : null,
            owner != null ? (owner.getFirstName() + " " + owner.getLastName()).trim() : null,
            owner != null && owner.getDepartment() != null ? owner.getDepartment().getDepartmentName() : null,
            d.getDepartment() != null ? d.getDepartment().getId() : null,
            d.getDepartment() != null ? d.getDepartment().getDepartmentName() : null,
            d.getUploadedBy() != null ? d.getUploadedBy().getId() : null,
            formatUserName(d.getUploadedBy()),
            d.getCurrentVersion(),
            currentVer != null ? currentVer.getOriginalFileName() : null,
            currentVer != null ? currentVer.getContentType() : null,
            currentVer != null ? currentVer.getFileSize() : null,
            d.getVisibility(),
            effectiveStatus,
            d.getLastVerificationStatus(),
            expired,
            daysUntilExpiry,
            d.getIssueDate(),
            d.getExpiryDate(),
            d.getVerifiedBy() != null ? d.getVerifiedBy().getId() : null,
            formatUserName(d.getVerifiedBy()),
            d.getVerifiedAt(),
            d.getVerifiedVersionNumber(),
            d.getRejectionReason(),
            d.isPublished(),
            d.getPublishedAt(),
            d.isRequiresAcknowledgment(),
            d.getAcknowledgmentVersionRequired(),
            acknowledgedByCurrentUser,
            acknowledgmentCount,
            d.isLegalHold(),
            d.getSourceModule(),
            d.getSourceReferenceId(),
            d.getCreatedAt(),
            d.getUpdatedAt(),
            d.getArchivedAt()
        );
    }

    public DocumentAuditLogResponse toAuditResponse(DocumentAuditLog log) {
        return new DocumentAuditLogResponse(
            log.getId(),
            log.getAction().name(),
            log.getPerformedBy() != null ? log.getPerformedBy().getId() : null,
            formatUserName(log.getPerformedBy()),
            log.getPerformedAt(),
            log.getReason(),
            log.getRelevantMetadata()
        );
    }

    public DocumentAcknowledgmentResponse toAcknowledgmentResponse(DocumentAcknowledgment ack) {
        Employee emp = ack.getEmployee();
        return new DocumentAcknowledgmentResponse(
            ack.getId(),
            ack.getDocument().getId(),
            ack.getDocumentVersion().getVersionNumber(),
            emp.getId(),
            emp.getEmployeeCode(),
            (emp.getFirstName() + " " + emp.getLastName()).trim(),
            emp.getDepartment() != null ? emp.getDepartment().getDepartmentName() : "Unassigned",
            ack.getAcknowledgedAt()
        );
    }

    public DocumentRequestResponse toRequestResponse(DocumentRequest r, LocalDate businessToday) {
        Employee emp = r.getEmployee();
        boolean terminal = EnumSet.of(DocumentRequestStatus.COMPLETED, DocumentRequestStatus.CANCELLED).contains(r.getStatus());
        boolean overdue = !terminal && r.getDueDate().isBefore(businessToday);
        long daysUntilDue = ChronoUnit.DAYS.between(businessToday, r.getDueDate());

        return new DocumentRequestResponse(
            r.getId(),
            r.getRequestCode(),
            emp.getId(),
            emp.getEmployeeCode(),
            (emp.getFirstName() + " " + emp.getLastName()).trim(),
            emp.getDepartment() != null ? emp.getDepartment().getDepartmentName() : "Unassigned",
            r.getDocumentCategory().getId(),
            r.getDocumentCategory().getCode(),
            r.getDocumentCategory().getName(),
            r.getTitle(),
            r.getInstructions(),
            r.getRequestedBy() != null ? r.getRequestedBy().getId() : null,
            formatUserName(r.getRequestedBy()),
            r.getRequestedAt(),
            r.getDueDate(),
            overdue,
            daysUntilDue,
            r.getSubmittedDocument() != null ? r.getSubmittedDocument().getId() : null,
            r.getSubmittedDocument() != null ? r.getSubmittedDocument().getDocumentCode() : null,
            r.getSubmittedDocument() != null ? r.getSubmittedDocument().getTitle() : null,
            r.getStatus(),
            r.getReviewComment(),
            r.getCancellationReason(),
            r.getCompletedAt(),
            r.getCreatedAt(),
            r.getUpdatedAt()
        );
    }

    private String formatUserName(User user) {
        if (user == null) {
            return null;
        }
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }
}
