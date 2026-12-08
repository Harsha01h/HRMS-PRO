package com.hrmspro.modules.recruitment.service;

import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.recruitment.domain.Candidate;
import com.hrmspro.modules.recruitment.domain.Interview;
import com.hrmspro.modules.recruitment.domain.InterviewFeedback;
import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.JobOffer;
import com.hrmspro.modules.recruitment.domain.JobOpening;
import com.hrmspro.modules.recruitment.domain.RecruitmentStageHistory;
import com.hrmspro.modules.recruitment.dto.CandidateResponse;
import com.hrmspro.modules.recruitment.dto.InterviewFeedbackResponse;
import com.hrmspro.modules.recruitment.dto.InterviewResponse;
import com.hrmspro.modules.recruitment.dto.JobApplicationResponse;
import com.hrmspro.modules.recruitment.dto.JobOfferResponse;
import com.hrmspro.modules.recruitment.dto.JobOpeningResponse;
import com.hrmspro.modules.recruitment.dto.RecruitmentStageHistoryResponse;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RecruitmentMapper {

    public JobOpeningResponse toJobResponse(JobOpening j, long applicationCount, boolean includeSalaryRange) {
        return new JobOpeningResponse(
            j.getId(),
            j.getJobCode(),
            j.getJobTitle(),
            j.getDepartment().getId(),
            j.getDepartment().getDepartmentName(),
            j.getDesignation(),
            j.getEmploymentType(),
            j.getWorkLocation(),
            j.getWorkMode(),
            j.getNumberOfVacancies(),
            j.getFilledVacancies(),
            Math.max(0, j.getNumberOfVacancies() - j.getFilledVacancies()),
            j.getMinimumExperience(),
            j.getMaximumExperience(),
            j.getRequiredSkills(),
            j.getQualifications(),
            j.getJobDescription(),
            j.getResponsibilities(),
            includeSalaryRange ? j.getSalaryRangeMinimum() : null,
            includeSalaryRange ? j.getSalaryRangeMaximum() : null,
            j.getCurrency(),
            j.getHiringManager() != null ? j.getHiringManager().getId() : null,
            formatEmpName(j.getHiringManager()),
            j.getRecruiter() != null ? j.getRecruiter().getId() : null,
            formatEmpName(j.getRecruiter()),
            j.getApplicationDeadline(),
            j.getStatus(),
            j.getPublishedAt(),
            j.getClosedAt(),
            j.getStatusReason(),
            applicationCount,
            j.getCreatedBy() != null ? j.getCreatedBy().getEmail() : null,
            j.getCreatedAt(),
            j.getUpdatedAt()
        );
    }

    public CandidateResponse toCandidateResponse(Candidate c, boolean includeConfidentialFields) {
        return new CandidateResponse(
            c.getId(),
            c.getCandidateCode(),
            c.getFirstName(),
            c.getLastName(),
            (c.getFirstName() + " " + c.getLastName()).trim(),
            includeConfidentialFields ? c.getEmail() : null,
            includeConfidentialFields ? c.getPhone() : null,
            c.getCurrentLocation(),
            c.getCurrentCompany(),
            c.getCurrentDesignation(),
            c.getTotalExperience(),
            c.getRelevantExperience(),
            c.getSkills(),
            c.getQualifications(),
            c.getNoticePeriodDays(),
            includeConfidentialFields ? c.getExpectedSalary() : null,
            includeConfidentialFields ? c.getCurrency() : null,
            c.getSource(),
            c.getResumeStorageKey() != null && !c.getResumeStorageKey().isBlank(),
            includeConfidentialFields ? c.getResumeOriginalFilename() : null,
            includeConfidentialFields ? c.getResumeContentType() : null,
            includeConfidentialFields ? c.getResumeSizeBytes() : null,
            includeConfidentialFields ? c.getResumeUploadedAt() : null,
            includeConfidentialFields ? c.getResumeScanNote() : null,
            c.isArchived(),
            c.getArchivedAt(),
            c.getArchiveReason(),
            c.getCreatedAt(),
            c.getUpdatedAt()
        );
    }

    public JobApplicationResponse toApplicationResponse(JobApplication a, boolean includeSensitiveCandidateInfo) {
        Candidate c = a.getCandidate();
        JobOpening j = a.getJobOpening();
        return new JobApplicationResponse(
            a.getId(),
            c.getId(),
            c.getCandidateCode(),
            (c.getFirstName() + " " + c.getLastName()).trim(),
            includeSensitiveCandidateInfo ? c.getEmail() : null,
            c.getRelevantExperience(),
            c.getSkills(),
            c.getResumeStorageKey() != null && !c.getResumeStorageKey().isBlank(),
            j.getId(),
            j.getJobCode(),
            j.getJobTitle(),
            j.getDepartment().getId(),
            j.getDepartment().getDepartmentName(),
            a.getApplicationDate(),
            a.getCurrentStage(),
            a.getAssignedRecruiter() != null ? a.getAssignedRecruiter().getId() : null,
            formatEmpName(a.getAssignedRecruiter()),
            a.getScreeningNotes(),
            a.getRejectionReason(),
            a.getHiredEmployee() != null ? a.getHiredEmployee().getId() : null,
            a.getHiredEmployee() != null ? a.getHiredEmployee().getEmployeeCode() : null,
            a.getHiredAt(),
            a.getCreatedAt(),
            a.getUpdatedAt()
        );
    }

    public RecruitmentStageHistoryResponse toStageHistoryResponse(RecruitmentStageHistory h) {
        return new RecruitmentStageHistoryResponse(
            h.getId(),
            h.getPreviousStage(),
            h.getNewStage(),
            h.getChangedBy() != null ? h.getChangedBy().getEmail() : null,
            h.getChangedBy() != null
                ? (h.getChangedBy().getFirstName() + " " + h.getChangedBy().getLastName()).trim()
                : "System",
            h.getReason(),
            h.getChangedAt()
        );
    }

    public InterviewResponse toInterviewResponse(Interview i, int feedbackCount) {
        List<InterviewResponse.InterviewerSummary> interviewers = i.getInterviewers().stream()
            .map(emp -> new InterviewResponse.InterviewerSummary(
                emp.getId(),
                emp.getEmployeeCode(),
                (emp.getFirstName() + " " + emp.getLastName()).trim(),
                emp.getDesignation()
            ))
            .toList();
        Candidate c = i.getJobApplication().getCandidate();
        JobOpening j = i.getJobApplication().getJobOpening();
        return new InterviewResponse(
            i.getId(),
            i.getJobApplication().getId(),
            c.getId(),
            c.getCandidateCode(),
            (c.getFirstName() + " " + c.getLastName()).trim(),
            j.getId(),
            j.getJobCode(),
            j.getJobTitle(),
            i.getInterviewRound(),
            i.getInterviewType(),
            i.getScheduledStart(),
            i.getScheduledEnd(),
            interviewers,
            i.getMeetingLink(),
            i.getLocation(),
            i.getInstructions(),
            i.getStatus(),
            i.getCancellationReason(),
            i.getRescheduleReason(),
            feedbackCount,
            i.getCreatedAt(),
            i.getUpdatedAt()
        );
    }

    public InterviewFeedbackResponse toFeedbackResponse(InterviewFeedback f) {
        Employee emp = f.getInterviewer();
        return new InterviewFeedbackResponse(
            f.getId(),
            f.getInterview().getId(),
            emp.getId(),
            emp.getEmployeeCode(),
            (emp.getFirstName() + " " + emp.getLastName()).trim(),
            f.getTechnicalRating(),
            f.getCommunicationRating(),
            f.getRelevantExperienceRating(),
            f.getRoleSuitabilityRating(),
            f.getOverallRating(),
            f.getStrengths(),
            f.getImprovementAreas(),
            f.getComments(),
            f.getRecommendation(),
            f.getSubmittedAt()
        );
    }

    public JobOfferResponse toOfferResponse(JobOffer o) {
        Candidate c = o.getJobApplication().getCandidate();
        JobOpening j = o.getJobApplication().getJobOpening();
        return new JobOfferResponse(
            o.getId(),
            o.getJobApplication().getId(),
            c.getId(),
            c.getCandidateCode(),
            (c.getFirstName() + " " + c.getLastName()).trim(),
            c.getEmail(),
            j.getId(),
            j.getJobCode(),
            j.getJobTitle(),
            o.getOfferNumber(),
            o.getRevisionNumber(),
            o.getDesignation(),
            o.getDepartment().getId(),
            o.getDepartment().getDepartmentName(),
            o.getEmploymentType(),
            o.getOfferedAnnualCtc(),
            o.getOfferedMonthlyGross(),
            o.getCurrency(),
            o.getProposedJoiningDate(),
            o.getOfferExpiryDate(),
            o.getTerms(),
            o.getStatus(),
            o.getApprovedBy() != null ? o.getApprovedBy().getEmail() : null,
            o.getApprovedAt(),
            o.getReleasedAt(),
            o.getAcceptedAt(),
            o.getDeclinedAt(),
            o.getWithdrawnAt(),
            o.getWithdrawalReason(),
            o.getDecisionNotes(),
            o.getCreatedAt(),
            o.getUpdatedAt()
        );
    }

    private String formatEmpName(Employee e) {
        return e == null ? null : (e.getFirstName() + " " + e.getLastName()).trim();
    }
}
