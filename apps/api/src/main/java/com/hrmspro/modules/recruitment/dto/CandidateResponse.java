package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.CandidateSource;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CandidateResponse(
    UUID id,
    String candidateCode,
    String firstName,
    String lastName,
    String fullName,
    String email,
    String phone,
    String currentLocation,
    String currentCompany,
    String currentDesignation,
    BigDecimal totalExperience,
    BigDecimal relevantExperience,
    String skills,
    String qualifications,
    Integer noticePeriodDays,
    BigDecimal expectedSalary,
    String currency,
    CandidateSource source,
    boolean hasResume,
    String resumeOriginalFilename,
    String resumeContentType,
    Long resumeSizeBytes,
    OffsetDateTime resumeUploadedAt,
    String resumeScanNote,
    boolean archived,
    OffsetDateTime archivedAt,
    String archiveReason,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
