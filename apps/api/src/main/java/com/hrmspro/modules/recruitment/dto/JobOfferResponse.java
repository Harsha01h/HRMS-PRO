package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.recruitment.domain.OfferStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record JobOfferResponse(
    UUID id,
    UUID applicationId,
    UUID candidateId,
    String candidateCode,
    String candidateName,
    String candidateEmail,
    UUID jobOpeningId,
    String jobCode,
    String jobTitle,
    String offerNumber,
    int revisionNumber,
    String designation,
    UUID departmentId,
    String departmentName,
    EmploymentType employmentType,
    BigDecimal offeredAnnualCtc,
    BigDecimal offeredMonthlyGross,
    String currency,
    LocalDate proposedJoiningDate,
    LocalDate offerExpiryDate,
    String terms,
    OfferStatus status,
    String approvedByEmail,
    OffsetDateTime approvedAt,
    OffsetDateTime releasedAt,
    OffsetDateTime acceptedAt,
    OffsetDateTime declinedAt,
    OffsetDateTime withdrawnAt,
    String withdrawalReason,
    String decisionNotes,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
