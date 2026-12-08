package com.hrmspro.modules.recruitment.service;

import com.hrmspro.modules.recruitment.domain.Candidate;
import com.hrmspro.modules.recruitment.domain.CandidateSource;
import com.hrmspro.modules.recruitment.domain.Interview;
import com.hrmspro.modules.recruitment.domain.InterviewStatus;
import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.JobOffer;
import com.hrmspro.modules.recruitment.domain.JobOpening;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.domain.OfferStatus;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import com.hrmspro.modules.recruitment.dto.HiringReportResponse;
import com.hrmspro.modules.recruitment.dto.PipelineReportResponse;
import com.hrmspro.modules.recruitment.dto.RecruitmentSummaryResponse;
import com.hrmspro.modules.recruitment.dto.SourcePerformanceItem;
import com.hrmspro.modules.recruitment.repository.CandidateRepository;
import com.hrmspro.modules.recruitment.repository.InterviewRepository;
import com.hrmspro.modules.recruitment.repository.JobApplicationRepository;
import com.hrmspro.modules.recruitment.repository.JobOfferRepository;
import com.hrmspro.modules.recruitment.repository.JobOpeningRepository;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RecruitmentAnalyticsService {

    private static final String TIME_TO_HIRE_DEF = "Mean calendar days from applicationDate to hiredAt for applications in HIRED stage.";
    private static final String TIME_TO_FILL_DEF = "Mean calendar days from job publishedAt/createdAt to closedAt for CLOSED jobs with filledVacancies >= numberOfVacancies.";

    private final JobOpeningRepository jobRepository;
    private final CandidateRepository candidateRepository;
    private final JobApplicationRepository applicationRepository;
    private final InterviewRepository interviewRepository;
    private final JobOfferRepository offerRepository;

    public RecruitmentAnalyticsService(
        JobOpeningRepository jobRepository,
        CandidateRepository candidateRepository,
        JobApplicationRepository applicationRepository,
        InterviewRepository interviewRepository,
        JobOfferRepository offerRepository
    ) {
        this.jobRepository = jobRepository;
        this.candidateRepository = candidateRepository;
        this.applicationRepository = applicationRepository;
        this.interviewRepository = interviewRepository;
        this.offerRepository = offerRepository;
    }

    public RecruitmentSummaryResponse getSummary(AuthUserPrincipal principal) {
        requireAdminRole(principal);
        OffsetDateTime now = OffsetDateTime.now();

        long openJobs = jobRepository.countByStatus(JobStatus.OPEN);
        long openVacancies = jobRepository.sumVacanciesByStatus(JobStatus.OPEN);
        long totalVacancies = jobRepository.findAll().stream()
            .filter(j -> j.getStatus() != JobStatus.CANCELLED)
            .mapToLong(JobOpening::getNumberOfVacancies)
            .sum();
        long filledVacancies = jobRepository.findAll().stream()
            .mapToLong(JobOpening::getFilledVacancies)
            .sum();
        long totalApps = applicationRepository.count();
        long shortlisted = applicationRepository.countByCurrentStage(RecruitmentStage.SHORTLISTED);
        long upcomingInterviews = interviewRepository.countByStatusInAndScheduledStartGreaterThanEqual(
            EnumSet.of(InterviewStatus.SCHEDULED, InterviewStatus.RESCHEDULED),
            now
        );
        long pendingOffers = offerRepository.countByStatusIn(
            EnumSet.of(OfferStatus.PENDING_APPROVAL, OfferStatus.APPROVED, OfferStatus.RELEASED)
        );
        long acceptedOffers = offerRepository.countByStatus(OfferStatus.ACCEPTED);
        long hired = applicationRepository.countByCurrentStage(RecruitmentStage.HIRED);

        return new RecruitmentSummaryResponse(
            openJobs,
            Math.max(openVacancies, totalVacancies),
            filledVacancies,
            totalApps,
            shortlisted,
            upcomingInterviews,
            pendingOffers,
            acceptedOffers,
            hired
        );
    }

    public PipelineReportResponse getPipelineReport(LocalDate from, LocalDate to, AuthUserPrincipal principal) {
        requireAdminRole(principal);
        Map<RecruitmentStage, Long> stageCounts = new EnumMap<>(RecruitmentStage.class);
        for (RecruitmentStage s : RecruitmentStage.values()) {
            stageCounts.put(s, 0L);
        }
        Map<JobStatus, Long> jobCounts = new EnumMap<>(JobStatus.class);
        for (JobStatus js : JobStatus.values()) {
            jobCounts.put(js, 0L);
        }

        Map<String, DeptAgg> deptMap = new LinkedHashMap<>();
        List<JobOpening> jobs = jobRepository.findAll();
        for (JobOpening j : jobs) {
            jobCounts.merge(j.getStatus(), 1L, Long::sum);
            String deptName = j.getDepartment() != null ? j.getDepartment().getDepartmentName() : "Unassigned";
            DeptAgg agg = deptMap.computeIfAbsent(deptName, k -> new DeptAgg(deptName));
            if (j.getStatus() == JobStatus.OPEN) {
                agg.openVacancies += Math.max(0, j.getNumberOfVacancies() - j.getFilledVacancies());
            }
        }

        List<JobApplication> apps = applicationRepository.findAll().stream()
            .filter(a -> (from == null || !a.getApplicationDate().isBefore(from))
                && (to == null || !a.getApplicationDate().isAfter(to)))
            .toList();

        for (JobApplication a : apps) {
            stageCounts.merge(a.getCurrentStage(), 1L, Long::sum);
            String deptName = a.getJobOpening().getDepartment() != null
                ? a.getJobOpening().getDepartment().getDepartmentName()
                : "Unassigned";
            DeptAgg agg = deptMap.computeIfAbsent(deptName, k -> new DeptAgg(deptName));
            agg.applications++;
            if (a.getCurrentStage() == RecruitmentStage.HIRED) {
                agg.hired++;
            }
        }

        List<PipelineReportResponse.DepartmentCount> deptRows = deptMap.values().stream()
            .map(d -> new PipelineReportResponse.DepartmentCount(d.name, d.applications, d.openVacancies, d.hired))
            .toList();
        return new PipelineReportResponse(stageCounts, jobCounts, deptRows);
    }

    public HiringReportResponse getHiringReport(LocalDate from, LocalDate to, AuthUserPrincipal principal) {
        requireAdminRole(principal);

        List<Interview> interviews = interviewRepository.findAll();
        long totalInterviews = interviews.size();
        long completedInterviews = interviews.stream().filter(i -> i.getStatus() == InterviewStatus.COMPLETED).count();
        double interviewRate = totalInterviews > 0 ? round2((completedInterviews * 100.0) / totalInterviews) : 0.0;

        List<JobOffer> offers = offerRepository.findAll();
        long releasedOrDecided = offers.stream()
            .filter(o -> EnumSet.of(OfferStatus.RELEASED, OfferStatus.ACCEPTED, OfferStatus.DECLINED, OfferStatus.EXPIRED).contains(o.getStatus()))
            .count();
        long acceptedOffers = offers.stream().filter(o -> o.getStatus() == OfferStatus.ACCEPTED).count();
        double offerAcceptRate = releasedOrDecided > 0 ? round2((acceptedOffers * 100.0) / releasedOrDecided) : 0.0;

        List<JobOpening> jobs = jobRepository.findAll().stream()
            .filter(j -> j.getStatus() != JobStatus.CANCELLED)
            .toList();
        long totalVacancies = jobs.stream().mapToLong(JobOpening::getNumberOfVacancies).sum();
        long filledVacancies = jobs.stream().mapToLong(JobOpening::getFilledVacancies).sum();
        double fulfillmentRate = totalVacancies > 0 ? round2((filledVacancies * 100.0) / totalVacancies) : 0.0;

        List<JobApplication> hiredApps = applicationRepository.findAll().stream()
            .filter(a -> a.getCurrentStage() == RecruitmentStage.HIRED && a.getHiredAt() != null && a.getApplicationDate() != null)
            .filter(a -> (from == null || !a.getHiredAt().toLocalDate().isBefore(from))
                && (to == null || !a.getHiredAt().toLocalDate().isAfter(to)))
            .toList();

        Double avgTimeToHire = null;
        if (!hiredApps.isEmpty()) {
            long sumDays = hiredApps.stream()
                .mapToLong(a -> Math.max(0, ChronoUnit.DAYS.between(a.getApplicationDate(), a.getHiredAt().toLocalDate())))
                .sum();
            avgTimeToHire = round2((double) sumDays / hiredApps.size());
        }

        List<JobOpening> filledJobs = jobs.stream()
            .filter(j -> j.getStatus() == JobStatus.CLOSED && j.getFilledVacancies() >= j.getNumberOfVacancies() && j.getClosedAt() != null)
            .toList();
        Double avgTimeToFill = null;
        if (!filledJobs.isEmpty()) {
            long sumFillDays = filledJobs.stream()
                .mapToLong(j -> {
                    OffsetDateTime start = j.getPublishedAt() != null ? j.getPublishedAt() : j.getCreatedAt();
                    return Math.max(0, ChronoUnit.DAYS.between(start.toLocalDate(), j.getClosedAt().toLocalDate()));
                })
                .sum();
            avgTimeToFill = round2((double) sumFillDays / filledJobs.size());
        }

        Map<YearMonth, Long> byMonth = new HashMap<>();
        for (JobApplication a : hiredApps) {
            byMonth.merge(YearMonth.from(a.getHiredAt()), 1L, Long::sum);
        }
        List<HiringReportResponse.MonthlyHire> monthlyHires = byMonth.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(e -> new HiringReportResponse.MonthlyHire(e.getKey().toString(), e.getValue()))
            .toList();

        return new HiringReportResponse(
            totalInterviews,
            completedInterviews,
            interviewRate,
            releasedOrDecided,
            acceptedOffers,
            offerAcceptRate,
            totalVacancies,
            filledVacancies,
            fulfillmentRate,
            avgTimeToHire,
            avgTimeToFill,
            TIME_TO_HIRE_DEF,
            TIME_TO_FILL_DEF,
            monthlyHires
        );
    }

    public List<SourcePerformanceItem> getSourcePerformance(AuthUserPrincipal principal) {
        requireAdminRole(principal);
        Map<CandidateSource, SourceAgg> map = new EnumMap<>(CandidateSource.class);
        for (CandidateSource src : CandidateSource.values()) {
            map.put(src, new SourceAgg(src));
        }
        for (Candidate c : candidateRepository.findAll()) {
            map.get(c.getSource()).candidates++;
        }
        for (JobApplication a : applicationRepository.findAll()) {
            SourceAgg agg = map.get(a.getCandidate().getSource());
            agg.applications++;
            if (EnumSet.of(
                RecruitmentStage.SHORTLISTED,
                RecruitmentStage.INTERVIEW_SCHEDULED,
                RecruitmentStage.INTERVIEW_IN_PROGRESS,
                RecruitmentStage.SELECTED,
                RecruitmentStage.OFFER_RELEASED,
                RecruitmentStage.OFFER_ACCEPTED,
                RecruitmentStage.HIRED
            ).contains(a.getCurrentStage())) {
                agg.shortlistedPlus++;
            }
            if (a.getCurrentStage() == RecruitmentStage.HIRED) {
                agg.hired++;
            }
        }
        return map.values().stream()
            .sorted(Comparator.comparingLong((SourceAgg s) -> s.applications).reversed())
            .map(s -> new SourcePerformanceItem(s.source, s.candidates, s.applications, s.shortlistedPlus, s.hired))
            .toList();
    }

    public byte[] exportPipelineCsv(LocalDate from, LocalDate to, AuthUserPrincipal principal) {
        requireAdminRole(principal);
        List<JobApplication> apps = applicationRepository.findAll().stream()
            .filter(a -> (from == null || !a.getApplicationDate().isBefore(from))
                && (to == null || !a.getApplicationDate().isAfter(to)))
            .sorted(Comparator.comparing(JobApplication::getApplicationDate).reversed())
            .toList();

        StringBuilder sb = new StringBuilder();
        sb.append("Application ID,Candidate Code,Candidate Name,Source,Job Code,Job Title,Department,Application Date,Current Stage,Hired Employee Code\n");
        for (JobApplication a : apps) {
            Candidate c = a.getCandidate();
            JobOpening j = a.getJobOpening();
            sb.append(csvCell(a.getId().toString())).append(',')
                .append(csvCell(c.getCandidateCode())).append(',')
                .append(csvCell((c.getFirstName() + " " + c.getLastName()).trim())).append(',')
                .append(csvCell(c.getSource().name())).append(',')
                .append(csvCell(j.getJobCode())).append(',')
                .append(csvCell(j.getJobTitle())).append(',')
                .append(csvCell(j.getDepartment() != null ? j.getDepartment().getDepartmentName() : "Unassigned")).append(',')
                .append(csvCell(a.getApplicationDate().toString())).append(',')
                .append(csvCell(a.getCurrentStage().name())).append(',')
                .append(csvCell(a.getHiredEmployee() != null ? a.getHiredEmployee().getEmployeeCode() : ""))
                .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void requireAdminRole(AuthUserPrincipal principal) {
        Role role = principal.getUser().getRole();
        if (role != Role.SUPER_ADMIN && role != Role.HR_ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only HR_ADMIN or SUPER_ADMIN may access recruitment analytics.");
        }
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private String csvCell(String val) {
        String s = val == null ? "" : val;
        if (!s.isEmpty() && (s.startsWith("=") || s.startsWith("+") || s.startsWith("-") || s.startsWith("@"))) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private static final class DeptAgg {
        final String name;
        long applications;
        long openVacancies;
        long hired;

        DeptAgg(String name) {
            this.name = name;
        }
    }

    private static final class SourceAgg {
        final CandidateSource source;
        long candidates;
        long applications;
        long shortlistedPlus;
        long hired;

        SourceAgg(CandidateSource source) {
            this.source = source;
        }
    }
}
