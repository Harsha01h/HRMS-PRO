package com.hrmspro.modules.recruitment.service;

import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.shared.exception.ApiException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class RecruitmentPipelineValidator {

    private static final Map<RecruitmentStage, Set<RecruitmentStage>> ALLOWED_MANUAL_TRANSITIONS =
        new EnumMap<>(RecruitmentStage.class);

    static {
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.APPLIED,
            EnumSet.of(RecruitmentStage.SCREENING, RecruitmentStage.SHORTLISTED, RecruitmentStage.REJECTED, RecruitmentStage.WITHDRAWN)
        );
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.SCREENING,
            EnumSet.of(RecruitmentStage.SHORTLISTED, RecruitmentStage.REJECTED, RecruitmentStage.WITHDRAWN)
        );
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.SHORTLISTED,
            EnumSet.of(
                RecruitmentStage.INTERVIEW_SCHEDULED,
                RecruitmentStage.INTERVIEW_IN_PROGRESS,
                RecruitmentStage.SELECTED,
                RecruitmentStage.REJECTED,
                RecruitmentStage.WITHDRAWN
            )
        );
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.INTERVIEW_SCHEDULED,
            EnumSet.of(
                RecruitmentStage.INTERVIEW_IN_PROGRESS,
                RecruitmentStage.SELECTED,
                RecruitmentStage.REJECTED,
                RecruitmentStage.WITHDRAWN
            )
        );
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.INTERVIEW_IN_PROGRESS,
            EnumSet.of(
                RecruitmentStage.INTERVIEW_SCHEDULED,
                RecruitmentStage.SELECTED,
                RecruitmentStage.REJECTED,
                RecruitmentStage.WITHDRAWN
            )
        );
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.SELECTED,
            EnumSet.of(RecruitmentStage.REJECTED, RecruitmentStage.WITHDRAWN)
        );
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.OFFER_RELEASED,
            EnumSet.of(RecruitmentStage.WITHDRAWN)
        );
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.OFFER_DECLINED,
            EnumSet.of(RecruitmentStage.SELECTED, RecruitmentStage.REJECTED, RecruitmentStage.WITHDRAWN)
        );
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.OFFER_ACCEPTED,
            EnumSet.of(RecruitmentStage.WITHDRAWN)
        );
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.HIRED,
            EnumSet.noneOf(RecruitmentStage.class)
        );
        // Reopening rejected applications moves safely back to SCREENING / SHORTLISTED with mandatory audit reason.
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.REJECTED,
            EnumSet.of(RecruitmentStage.SCREENING, RecruitmentStage.SHORTLISTED)
        );
        ALLOWED_MANUAL_TRANSITIONS.put(
            RecruitmentStage.WITHDRAWN,
            EnumSet.noneOf(RecruitmentStage.class)
        );
    }

    public void validateManualTransition(
        RecruitmentStage current,
        RecruitmentStage target,
        String reason,
        Role actorRole
    ) {
        if (current == target) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Application is already in stage " + target + ".");
        }
        if (target == RecruitmentStage.HIRED) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Direct manual transition to HIRED is forbidden. Complete offer acceptance and use employee conversion."
            );
        }
        if (target == RecruitmentStage.OFFER_RELEASED || target == RecruitmentStage.OFFER_ACCEPTED || target == RecruitmentStage.OFFER_DECLINED) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Offer-related stages (" + target + ") are driven strictly by the Job Offer lifecycle."
            );
        }

        Set<RecruitmentStage> allowed = ALLOWED_MANUAL_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(RecruitmentStage.class));
        if (!allowed.contains(target)) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Invalid stage transition from " + current + " to " + target + "."
            );
        }

        if (target == RecruitmentStage.REJECTED && (reason == null || reason.isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A rejection reason is required when rejecting an application.");
        }

        if (current == RecruitmentStage.REJECTED) {
            if (actorRole != Role.SUPER_ADMIN && actorRole != Role.HR_ADMIN) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Only authorized HR/Super Admin users may reopen a rejected application.");
            }
            if (reason == null || reason.isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "An audit reason is required to reopen a rejected application.");
            }
        }
    }
}
