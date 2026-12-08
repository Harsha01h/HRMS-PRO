package com.hrmspro.modules.reports.service;

import static com.hrmspro.modules.reports.service.ReportCalculationSupport.ZERO;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.bucketKey;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.money;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.moneyDelta;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.pct;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.periodDelta;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.round2;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.toLabelCounts;

import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.modules.documents.domain.DocumentRequestStatus;
import com.hrmspro.modules.documents.domain.DocumentStatus;
import com.hrmspro.modules.documents.repository.DocumentCategoryRepository;
import com.hrmspro.modules.documents.repository.DocumentRepository;
import com.hrmspro.modules.documents.repository.DocumentRequestRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.helpdesk.domain.HelpdeskTicket;
import com.hrmspro.modules.helpdesk.domain.TicketFeedback;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import com.hrmspro.modules.helpdesk.repository.HelpdeskTicketRepository;
import com.hrmspro.modules.helpdesk.repository.TicketFeedbackRepository;
import com.hrmspro.modules.helpdesk.service.HelpdeskAccessService;
import com.hrmspro.modules.payroll.domain.PayrollRecord;
import com.hrmspro.modules.payroll.domain.PayrollRun;
import com.hrmspro.modules.payroll.domain.PayrollRunStatus;
import com.hrmspro.modules.payroll.domain.Payslip;
import com.hrmspro.modules.payroll.domain.PayslipStatus;
import com.hrmspro.modules.payroll.repository.PayrollRecordRepository;
import com.hrmspro.modules.payroll.repository.PayrollRunRepository;
import com.hrmspro.modules.payroll.repository.PayslipRepository;
import com.hrmspro.modules.recruitment.domain.CandidateSource;
import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.JobOffer;
import com.hrmspro.modules.recruitment.domain.JobOpening;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.domain.OfferStatus;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import com.hrmspro.modules.recruitment.repository.JobApplicationRepository;
import com.hrmspro.modules.recruitment.repository.JobOfferRepository;
import com.hrmspro.modules.recruitment.repository.JobOpeningRepository;
import com.hrmspro.modules.reports.domain.ReportGranularity;
import com.hrmspro.modules.reports.domain.ReportScopeMode;
import com.hrmspro.modules.reports.dto.ExecutiveReportDtos;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ExecutiveOperationsReportService {

    static final String PAYROLL_DEF =
        "Financial totals use BigDecimal arithmetic across non-cancelled/non-failed payroll runs overlapping [startDate, endDate] (for employees: personal PUBLISHED payslips only).";

    static final String RECRUITMENT_DEF =
        "Vacancy Fulfillment = (Filled / Total Open & Closed Non-Cancelled Vacancies) * 100. Offer Acceptance = Accepted / (Released + Accepted + Declined + Expired) * 100. Time to Hire = mean days from applicationDate to hiredAt.";

    static final String DOCUMENTS_DEF =
        "Completeness % measures verified non-expired mandatory employee category submissions against active employees in scope. Excludes archived records from active compliance metrics.";

    static final String HELPDESK_DEF =
        "All Helpdesk metrics evaluate only tickets visible to caller confidentiality/support rules. Response and resolution averages exclude records missing required timestamps and deduct paused WAITING_FOR_EMPLOYEE windows.";

    private final PayrollRunRepository payrollRunRepository;
    private final PayrollRecordRepository payrollRecordRepository;
    private final PayslipRepository payslipRepository;
    private final JobOpeningRepository jobOpeningRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final JobOfferRepository jobOfferRepository;
    private final DocumentRepository documentRepository;
    private final DocumentCategoryRepository documentCategoryRepository;
    private final DocumentRequestRepository documentRequestRepository;
    private final EmployeeRepository employeeRepository;
    private final HelpdeskTicketRepository ticketRepository;
    private final TicketFeedbackRepository feedbackRepository;
    private final HelpdeskAccessService helpdeskAccessService;

    public ExecutiveOperationsReportService(
        PayrollRunRepository payrollRunRepository,
        PayrollRecordRepository payrollRecordRepository,
        PayslipRepository payslipRepository,
        JobOpeningRepository jobOpeningRepository,
        JobApplicationRepository jobApplicationRepository,
        JobOfferRepository jobOfferRepository,
        DocumentRepository documentRepository,
        DocumentCategoryRepository documentCategoryRepository,
        DocumentRequestRepository documentRequestRepository,
        EmployeeRepository employeeRepository,
        HelpdeskTicketRepository ticketRepository,
        TicketFeedbackRepository feedbackRepository,
        HelpdeskAccessService helpdeskAccessService
    ) {
        this.payrollRunRepository = payrollRunRepository;
        this.payrollRecordRepository = payrollRecordRepository;
        this.payslipRepository = payslipRepository;
        this.jobOpeningRepository = jobOpeningRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.jobOfferRepository = jobOfferRepository;
        this.documentRepository = documentRepository;
        this.documentCategoryRepository = documentCategoryRepository;
        this.documentRequestRepository = documentRequestRepository;
        this.employeeRepository = employeeRepository;
        this.ticketRepository = ticketRepository;
        this.feedbackRepository = feedbackRepository;
        this.helpdeskAccessService = helpdeskAccessService;
    }

    public ExecutiveReportDtos.PayrollReportResponse buildPayrollReport(
        ExecutiveReportScopeService.ScopeContext ctx,
        ReportCalculationSupport.DateWindow win,
        ReportGranularity granularity
    ) {
        if (ctx.mode() == ReportScopeMode.PERSONAL) {
            return buildPersonalPayslipsReport(ctx, win, granularity);
        }

        List<PayrollRun> allValidRuns = payrollRunRepository
            .findAllByOrderByPayrollYearDescPayrollMonthDescCreatedAtDesc()
            .stream()
            .filter(r -> r.getStatus() != PayrollRunStatus.CANCELLED && r.getStatus() != PayrollRunStatus.FAILED)
            .toList();

        List<PayrollRun> curRuns = filterRunsInRange(allValidRuns, win.start(), win.end());
        List<PayrollRun> prevRuns = filterRunsInRange(allValidRuns, win.prevStart(), win.prevEnd());

        List<UUID> allNeededRunIds = new ArrayList<>();
        curRuns.forEach(r -> allNeededRunIds.add(r.getId()));
        prevRuns.forEach(r -> allNeededRunIds.add(r.getId()));

        List<PayrollRecord> batchRecords = allNeededRunIds.isEmpty()
            ? List.of()
            : payrollRecordRepository.findByPayrollRun_IdInOrderByEmployeeCodeSnapshotAsc(allNeededRunIds);

        Set<UUID> curRunIds = new HashSet<>();
        curRuns.forEach(r -> curRunIds.add(r.getId()));
        Set<UUID> prevRunIds = new HashSet<>();
        prevRuns.forEach(r -> prevRunIds.add(r.getId()));

        List<PayrollRecord> curRecords = batchRecords.stream()
            .filter(r -> curRunIds.contains(r.getPayrollRun().getId()))
            .filter(r -> ctx.matchesEmployeeFilters(r.getEmployee()))
            .toList();

        BigDecimal prevNet = batchRecords.stream()
            .filter(r -> prevRunIds.contains(r.getPayrollRun().getId()))
            .filter(r -> ctx.matchesEmployeeFilters(r.getEmployee()))
            .map(r -> money(r.getNetPay()))
            .reduce(ZERO, BigDecimal::add);

        String currency = curRuns.isEmpty() ? "INR" : curRuns.get(0).getCurrencyCode();
        BigDecimal totalGross = ZERO;
        BigDecimal totalDed = ZERO;
        BigDecimal totalEr = ZERO;
        BigDecimal totalNet = ZERO;

        Map<String, PayrollBucketAcc> buckets = new TreeMap<>();
        Map<String, PayrollDeptAcc> depts = new LinkedHashMap<>();

        for (PayrollRecord r : curRecords) {
            BigDecimal g = money(r.getTotalEarnings());
            BigDecimal d = money(r.getTotalDeductions());
            BigDecimal e = money(r.getEmployerContributions());
            BigDecimal n = money(r.getNetPay());

            totalGross = totalGross.add(g);
            totalDed = totalDed.add(d);
            totalEr = totalEr.add(e);
            totalNet = totalNet.add(n);

            PayrollRun run = r.getPayrollRun();
            String bKey = bucketKey(run.getPayrollYear(), run.getPayrollMonth(), granularity);
            buckets.computeIfAbsent(bKey, k -> new PayrollBucketAcc()).add(run.getId(), g, d, e, n);

            String deptName = r.getDepartmentNameSnapshot() != null ? r.getDepartmentNameSnapshot() : "Unassigned";
            depts.computeIfAbsent(deptName, k -> new PayrollDeptAcc(deptName)).add(g, d, e, n);
        }

        BigDecimal avgNet = !curRecords.isEmpty()
            ? totalNet.divide(BigDecimal.valueOf(curRecords.size()), 2, RoundingMode.HALF_UP)
            : ZERO;

        BigDecimal netForShare = totalNet;
        List<ExecutiveReportDtos.PayrollDepartmentRow> deptRows = depts.values().stream()
            .map(d -> d.toDto(netForShare))
            .sorted(Comparator.comparing(ExecutiveReportDtos.PayrollDepartmentRow::netPay).reversed())
            .toList();

        List<ExecutiveReportDtos.PayrollPeriodPoint> trend = buckets.entrySet().stream()
            .map(e -> e.getValue().toPoint(e.getKey()))
            .toList();

        return new ExecutiveReportDtos.PayrollReportResponse(
            ctx.mode(),
            false,
            win.start(),
            win.end(),
            granularity,
            currency,
            curRecords.size(),
            totalGross,
            totalDed,
            totalEr,
            totalNet,
            avgNet,
            PAYROLL_DEF,
            trend,
            deptRows,
            moneyDelta(win.prevStart(), win.prevEnd(), totalNet, prevNet)
        );
    }

    private ExecutiveReportDtos.PayrollReportResponse buildPersonalPayslipsReport(
        ExecutiveReportScopeService.ScopeContext ctx,
        ReportCalculationSupport.DateWindow win,
        ReportGranularity granularity
    ) {
        List<Payslip> allMine = payslipRepository.findByEmployee_IdAndStatusOrderByPayrollYearDescPayrollMonthDesc(
            ctx.viewerEmployee().getId(),
            PayslipStatus.PUBLISHED
        );

        List<Payslip> curSlips = allMine.stream()
            .filter(p -> overlapsPeriod(p.getPayrollYear(), p.getPayrollMonth(), win.start(), win.end()))
            .toList();
        BigDecimal prevNet = allMine.stream()
            .filter(p -> overlapsPeriod(p.getPayrollYear(), p.getPayrollMonth(), win.prevStart(), win.prevEnd()))
            .map(p -> money(p.getNetPay()))
            .reduce(ZERO, BigDecimal::add);

        String currency = curSlips.isEmpty() ? "INR" : curSlips.get(0).getCurrencyCode();
        BigDecimal totalGross = ZERO;
        BigDecimal totalDed = ZERO;
        BigDecimal totalEr = ZERO;
        BigDecimal totalNet = ZERO;

        Map<String, PayrollBucketAcc> buckets = new TreeMap<>();
        for (Payslip p : curSlips) {
            BigDecimal g = money(p.getGrossEarnings());
            BigDecimal d = money(p.getTotalDeductions());
            BigDecimal e = money(p.getEmployerContributions());
            BigDecimal n = money(p.getNetPay());

            totalGross = totalGross.add(g);
            totalDed = totalDed.add(d);
            totalEr = totalEr.add(e);
            totalNet = totalNet.add(n);

            String bKey = bucketKey(p.getPayrollYear(), p.getPayrollMonth(), granularity);
            buckets.computeIfAbsent(bKey, k -> new PayrollBucketAcc()).add(p.getId(), g, d, e, n);
        }

        BigDecimal avgNet = !curSlips.isEmpty()
            ? totalNet.divide(BigDecimal.valueOf(curSlips.size()), 2, RoundingMode.HALF_UP)
            : ZERO;

        List<ExecutiveReportDtos.PayrollPeriodPoint> trend = buckets.entrySet().stream()
            .map(e -> e.getValue().toPoint(e.getKey()))
            .toList();

        return new ExecutiveReportDtos.PayrollReportResponse(
            ctx.mode(),
            true,
            win.start(),
            win.end(),
            granularity,
            currency,
            curSlips.size(),
            totalGross,
            totalDed,
            totalEr,
            totalNet,
            avgNet,
            PAYROLL_DEF,
            trend,
            List.of(),
            moneyDelta(win.prevStart(), win.prevEnd(), totalNet, prevNet)
        );
    }

    public ExecutiveReportDtos.RecruitmentReportResponse buildRecruitmentReport(
        ExecutiveReportScopeService.ScopeContext ctx,
        ReportCalculationSupport.DateWindow win,
        ReportGranularity granularity
    ) {
        UUID deptFilter = ctx.requestedDepartmentId();

        Specification<JobOpening> openSpec = (root, q, cb) -> cb.conjunction();
        List<JobOpening> jobs = jobOpeningRepository.findAll(openSpec, Sort.by(Sort.Direction.ASC, "createdAt")).stream()
            .filter(j -> j.getStatus() != JobStatus.CANCELLED)
            .filter(j -> deptFilter == null || (j.getDepartment() != null && deptFilter.equals(j.getDepartment().getId())))
            .toList();

        long openJobs = jobs.stream().filter(j -> j.getStatus() == JobStatus.OPEN).count();
        long totalVacancies = jobs.stream().mapToLong(JobOpening::getNumberOfVacancies).sum();
        long filledVacancies = jobs.stream().mapToLong(JobOpening::getFilledVacancies).sum();

        Specification<JobApplication> appSpec = (root, q, cb) -> cb.conjunction();
        List<JobApplication> apps = jobApplicationRepository.findAll(appSpec, Sort.by(Sort.Direction.ASC, "applicationDate")).stream()
            .filter(a -> deptFilter == null || (a.getJobOpening().getDepartment() != null
                && deptFilter.equals(a.getJobOpening().getDepartment().getId())))
            .filter(a -> a.getApplicationDate() != null
                && !a.getApplicationDate().isBefore(win.start())
                && !a.getApplicationDate().isAfter(win.end()))
            .toList();

        Map<String, Long> stageCounts = new LinkedHashMap<>();
        for (RecruitmentStage s : RecruitmentStage.values()) {
            stageCounts.put(s.name(), 0L);
        }
        Map<String, Long> sourceCounts = new LinkedHashMap<>();
        for (CandidateSource cs : CandidateSource.values()) {
            sourceCounts.put(cs.name(), 0L);
        }

        long shortlisted = 0;
        long hired = 0;
        long timeToHireSum = 0;
        long timeToHireCount = 0;

        Map<String, long[]> trendBuckets = new TreeMap<>();
        Map<String, RecDeptAcc> deptMap = new LinkedHashMap<>();

        for (JobOpening j : jobs) {
            String dName = j.getDepartment() != null ? j.getDepartment().getDepartmentName() : "Unassigned";
            RecDeptAcc acc = deptMap.computeIfAbsent(dName, k -> new RecDeptAcc(dName));
            if (j.getStatus() == JobStatus.OPEN) acc.openJobs++;
            acc.totalVac += j.getNumberOfVacancies();
            acc.filledVac += j.getFilledVacancies();
        }

        for (JobApplication a : apps) {
            stageCounts.merge(a.getCurrentStage().name(), 1L, Long::sum);
            if (a.getCandidate() != null && a.getCandidate().getSource() != null) {
                sourceCounts.merge(a.getCandidate().getSource().name(), 1L, Long::sum);
            }
            if (a.getCurrentStage() == RecruitmentStage.SHORTLISTED) {
                shortlisted++;
            }
            String bKey = bucketKey(a.getApplicationDate(), granularity);
            long[] bucket = trendBuckets.computeIfAbsent(bKey, k -> new long[2]);
            bucket[0]++;

            String dName = a.getJobOpening().getDepartment() != null
                ? a.getJobOpening().getDepartment().getDepartmentName()
                : "Unassigned";
            RecDeptAcc dAcc = deptMap.computeIfAbsent(dName, k -> new RecDeptAcc(dName));
            dAcc.apps++;

            if (a.getCurrentStage() == RecruitmentStage.HIRED) {
                hired++;
                bucket[1]++;
                dAcc.hired++;
                if (a.getHiredAt() != null) {
                    timeToHireSum += Math.max(0L, ChronoUnit.DAYS.between(a.getApplicationDate(), a.getHiredAt().toLocalDate()));
                    timeToHireCount++;
                }
            }
        }

        Specification<JobOffer> offerSpec = (root, q, cb) -> cb.conjunction();
        List<JobOffer> offers = jobOfferRepository.findAll(offerSpec, Sort.by(Sort.Direction.ASC, "createdAt")).stream()
            .filter(o -> deptFilter == null || (o.getDepartment() != null && deptFilter.equals(o.getDepartment().getId())))
            .toList();

        long decidedOffers = offers.stream()
            .filter(o -> EnumSet.of(OfferStatus.RELEASED, OfferStatus.ACCEPTED, OfferStatus.DECLINED, OfferStatus.EXPIRED).contains(o.getStatus()))
            .count();
        long acceptedOffers = offers.stream().filter(o -> o.getStatus() == OfferStatus.ACCEPTED).count();

        Double meanTimeToHire = timeToHireCount > 0 ? round2((double) timeToHireSum / timeToHireCount) : null;

        List<ExecutiveReportDtos.RecruitmentTrendPoint> trend = trendBuckets.entrySet().stream()
            .map(e -> new ExecutiveReportDtos.RecruitmentTrendPoint(e.getKey(), e.getValue()[0], e.getValue()[1]))
            .toList();

        List<ExecutiveReportDtos.RecruitmentDepartmentRow> deptRows = deptMap.values().stream()
            .map(RecDeptAcc::toDto)
            .sorted(Comparator.comparingLong(ExecutiveReportDtos.RecruitmentDepartmentRow::applicationsCount).reversed())
            .toList();

        return new ExecutiveReportDtos.RecruitmentReportResponse(
            ctx.mode(),
            win.start(),
            win.end(),
            granularity,
            openJobs,
            totalVacancies,
            filledVacancies,
            pct(filledVacancies, totalVacancies),
            apps.size(),
            shortlisted,
            hired,
            decidedOffers,
            acceptedOffers,
            pct(acceptedOffers, decidedOffers),
            meanTimeToHire,
            timeToHireCount,
            RECRUITMENT_DEF,
            toLabelCounts(stageCounts, apps.size()),
            toLabelCounts(sourceCounts, apps.size()),
            trend,
            deptRows
        );
    }

    public ExecutiveReportDtos.DocumentReportResponse buildDocumentReport(
        ExecutiveReportScopeService.ScopeContext ctx,
        LocalDate today
    ) {
        boolean personal = ctx.mode() == ReportScopeMode.PERSONAL;
        List<DocumentCategory> allCategories = documentCategoryRepository.findAll();

        List<Document> docs;
        long overdueRequests;
        long activeEmployeeDenominator;
        List<DocumentCategory> mandatoryEmpCats;

        if (personal) {
            Employee self = ctx.viewerEmployee();
            docs = documentRepository.findByOwnerEmployee_IdAndStatusNotOrderByUpdatedAtDesc(self.getId(), DocumentStatus.ARCHIVED);
            overdueRequests = 0L;
            activeEmployeeDenominator = 1L;
            mandatoryEmpCats = allCategories.stream()
                .filter(c -> c.isActive() && c.isRequired() && c.getCategoryType() == CategoryType.EMPLOYEE)
                .toList();
        } else {
            List<Employee> activeEmps = employeeRepository.findAllWithDetails().stream()
                .filter(e -> e.getEmploymentStatus() == EmploymentStatus.ACTIVE)
                .filter(ctx::matchesEmployeeFilters)
                .toList();
            activeEmployeeDenominator = activeEmps.size();
            Set<UUID> scopedEmpIds = new HashSet<>();
            activeEmps.forEach(e -> scopedEmpIds.add(e.getId()));

            Specification<Document> docSpec = (root, q, cb) -> cb.conjunction();
            docs = documentRepository.findAll(docSpec, Sort.by(Sort.Direction.ASC, "createdAt")).stream()
                .filter(d -> {
                    if (ctx.requestedEmployeeId() != null) {
                        return d.getOwnerEmployee() != null && ctx.requestedEmployeeId().equals(d.getOwnerEmployee().getId());
                    }
                    if (ctx.requestedDepartmentId() != null) {
                        if (d.getOwnerEmployee() != null && d.getOwnerEmployee().getDepartment() != null) {
                            return ctx.requestedDepartmentId().equals(d.getOwnerEmployee().getDepartment().getId());
                        }
                        return d.getDepartment() != null && ctx.requestedDepartmentId().equals(d.getDepartment().getId());
                    }
                    return true;
                })
                .toList();

            overdueRequests = documentRequestRepository.countByStatusInAndDueDateBefore(
                EnumSet.of(DocumentRequestStatus.PENDING, DocumentRequestStatus.REJECTED),
                today
            );
            mandatoryEmpCats = allCategories.stream()
                .filter(c -> c.isActive() && c.isRequired() && c.getCategoryType() == CategoryType.EMPLOYEE)
                .toList();
        }

        long verified = 0;
        long pending = 0;
        long rejected = 0;
        long expiringSoon = 0;
        long expired = 0;
        long archived = 0;
        long activeDocCount = 0;

        Map<String, DocCatAcc> catMap = new LinkedHashMap<>();
        for (DocumentCategory c : allCategories) {
            catMap.put(c.getCode(), new DocCatAcc(c));
        }

        Map<UUID, Set<UUID>> verifiedCatsByEmp = new HashMap<>();

        for (Document d : docs) {
            if (d.getStatus() == DocumentStatus.ARCHIVED) {
                archived++;
                continue;
            }
            activeDocCount++;
            boolean isExp = d.getStatus() == DocumentStatus.EXPIRED
                || (d.getExpiryDate() != null && d.getExpiryDate().isBefore(today));
            boolean isExpiringSoon = !isExp && d.getExpiryDate() != null && !d.getExpiryDate().isAfter(today.plusDays(30));

            if (isExp) expired++;
            else if (d.getStatus() == DocumentStatus.VERIFIED) verified++;
            else if (d.getStatus() == DocumentStatus.PENDING_VERIFICATION) pending++;
            else if (d.getStatus() == DocumentStatus.REJECTED) rejected++;

            if (isExpiringSoon) expiringSoon++;

            DocCatAcc cAcc = catMap.computeIfAbsent(d.getCategory().getCode(), k -> new DocCatAcc(d.getCategory()));
            cAcc.total++;
            if (isExp) cAcc.expired++;
            else if (d.getStatus() == DocumentStatus.VERIFIED) {
                cAcc.verified++;
                if (d.getOwnerEmployee() != null) {
                    verifiedCatsByEmp.computeIfAbsent(d.getOwnerEmployee().getId(), k -> new HashSet<>())
                        .add(d.getCategory().getId());
                }
            } else if (d.getStatus() == DocumentStatus.PENDING_VERIFICATION) {
                cAcc.pending++;
            }
            if (isExpiringSoon) cAcc.expiringSoon++;
        }

        long mandatorySlots = activeEmployeeDenominator * mandatoryEmpCats.size();
        long mandatoryFulfilled = 0;
        if (mandatorySlots > 0) {
            Set<UUID> mandatoryCatIds = new HashSet<>();
            mandatoryEmpCats.forEach(c -> mandatoryCatIds.add(c.getId()));
            for (Set<UUID> empCats : verifiedCatsByEmp.values()) {
                for (UUID cid : empCats) {
                    if (mandatoryCatIds.contains(cid)) mandatoryFulfilled++;
                }
            }
        }

        Map<String, Long> statusMap = new LinkedHashMap<>();
        statusMap.put("VERIFIED", verified);
        statusMap.put("PENDING_VERIFICATION", pending);
        statusMap.put("REJECTED", rejected);
        statusMap.put("EXPIRED", expired);

        List<ExecutiveReportDtos.DocumentCategoryRow> catRows = catMap.values().stream()
            .filter(c -> c.total > 0 || c.category.isRequired())
            .map(DocCatAcc::toDto)
            .sorted(Comparator.comparingLong(ExecutiveReportDtos.DocumentCategoryRow::totalCount).reversed())
            .toList();

        return new ExecutiveReportDtos.DocumentReportResponse(
            ctx.mode(),
            personal,
            activeDocCount,
            verified,
            pending,
            rejected,
            expiringSoon,
            expired,
            archived,
            overdueRequests,
            mandatoryEmpCats.size(),
            pct(mandatoryFulfilled, mandatorySlots),
            DOCUMENTS_DEF,
            toLabelCounts(statusMap, activeDocCount),
            catRows
        );
    }

    public ExecutiveReportDtos.HelpdeskReportAnalyticsResponse buildHelpdeskReport(
        ExecutiveReportScopeService.ScopeContext ctx,
        ReportCalculationSupport.DateWindow win,
        ReportGranularity granularity,
        OffsetDateTime now
    ) {
        Set<UUID> groupIds = helpdeskAccessService.resolveEmployeeGroupIds(ctx.viewerEmployee());

        List<HelpdeskTicket> allAuthorized = ticketRepository.findAllWithDetails().stream()
            .filter(t -> isTicketAllowedInReportScope(t, ctx, groupIds))
            .toList();

        List<HelpdeskTicket> curTickets = allAuthorized.stream()
            .filter(t -> {
                LocalDate d = t.getCreatedAt().toLocalDate();
                return !d.isBefore(win.start()) && !d.isAfter(win.end());
            })
            .toList();

        long prevCreated = allAuthorized.stream()
            .filter(t -> {
                LocalDate d = t.getCreatedAt().toLocalDate();
                return !d.isBefore(win.prevStart()) && !d.isAfter(win.prevEnd());
            })
            .count();

        long active = 0;
        long resolvedOrClosed = 0;
        long overdueActive = 0;
        long reopened = 0;

        long frEvaluated = 0;
        long frMet = 0;
        long frMissing = 0;
        long frMinutesSum = 0;

        long resEvaluated = 0;
        long resMet = 0;
        long resMissing = 0;
        long resMinutesSum = 0;

        Map<String, long[]> buckets = new TreeMap<>();
        Map<String, HdCatAcc> catMap = new LinkedHashMap<>();
        Map<String, Long> priorityMap = new LinkedHashMap<>();
        for (TicketPriority p : TicketPriority.values()) {
            priorityMap.put(p.name(), 0L);
        }

        Set<UUID> curTicketIds = new HashSet<>();

        for (HelpdeskTicket t : curTickets) {
            curTicketIds.add(t.getId());
            priorityMap.merge(t.getPriority().name(), 1L, Long::sum);
            if (t.getReopenCount() > 0 || t.getStatus() == TicketStatus.REOPENED) reopened++;

            boolean isResolvedOrClosed = t.getStatus() == TicketStatus.RESOLVED || t.getStatus() == TicketStatus.CLOSED;
            boolean isActive = t.getStatus() != TicketStatus.CANCELLED && !isResolvedOrClosed;
            if (isActive) {
                active++;
                boolean waitingPaused = t.getStatus() == TicketStatus.WAITING_FOR_EMPLOYEE && t.isSlaPauseOnWaiting();
                if (!waitingPaused && ((t.getFirstRespondedAt() == null && now.isAfter(t.getFirstResponseDueAt()))
                    || now.isAfter(t.getResolutionDueAt()))) {
                    overdueActive++;
                }
            } else if (isResolvedOrClosed) {
                resolvedOrClosed++;
            }

            if (t.getFirstRespondedAt() != null) {
                frEvaluated++;
                if (!t.isFirstResponseBreached()) frMet++;
                frMinutesSum += Math.max(0L, Duration.between(t.getCreatedAt(), t.getFirstRespondedAt()).toMinutes());
            } else if (t.getStatus() != TicketStatus.CANCELLED) {
                frMissing++;
            }

            if (t.getResolvedAt() != null) {
                resEvaluated++;
                if (!t.isResolutionBreached()) resMet++;
                long grossSecs = Math.max(0L, Duration.between(t.getCreatedAt(), t.getResolvedAt()).getSeconds());
                resMinutesSum += Math.max(0L, grossSecs - t.getTotalPausedSeconds()) / 60L;
            } else if (isResolvedOrClosed) {
                resMissing++;
            }

            String createdBucket = bucketKey(t.getCreatedAt().toLocalDate(), granularity);
            long[] row = buckets.computeIfAbsent(createdBucket, k -> new long[3]);
            row[0]++;
            if (t.isFirstResponseBreached() || t.isResolutionBreached()) row[2]++;
            if (t.getResolvedAt() != null) {
                String resBucket = bucketKey(t.getResolvedAt().toLocalDate(), granularity);
                buckets.computeIfAbsent(resBucket, k -> new long[3])[1]++;
            }

            HdCatAcc cAcc = catMap.computeIfAbsent(t.getCategory().getCode(),
                k -> new HdCatAcc(t.getCategory().getCode(), t.getCategory().getName()));
            cAcc.total++;
            if (isActive) cAcc.active++;
            if (isResolvedOrClosed) cAcc.resolved++;
            if (t.isFirstResponseBreached() || t.isResolutionBreached()) cAcc.breached++;
        }

        List<TicketFeedback> authorizedFeedback = feedbackRepository.findAllByOrderBySubmittedAtDesc().stream()
            .filter(f -> curTicketIds.contains(f.getTicket().getId()))
            .toList();
        Double avgCsat = authorizedFeedback.isEmpty()
            ? null
            : round2(authorizedFeedback.stream().mapToInt(TicketFeedback::getRating).average().orElse(0.0));

        List<ExecutiveReportDtos.HelpdeskTrendPoint> trend = buckets.entrySet().stream()
            .map(e -> new ExecutiveReportDtos.HelpdeskTrendPoint(e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[2]))
            .toList();

        List<ExecutiveReportDtos.HelpdeskCategoryRow> catRows = catMap.values().stream()
            .map(HdCatAcc::toDto)
            .sorted(Comparator.comparingLong(ExecutiveReportDtos.HelpdeskCategoryRow::totalCount).reversed())
            .toList();

        return new ExecutiveReportDtos.HelpdeskReportAnalyticsResponse(
            ctx.mode(),
            win.start(),
            win.end(),
            granularity,
            curTickets.size(),
            active,
            resolvedOrClosed,
            overdueActive,
            reopened,
            frEvaluated,
            frMissing,
            frEvaluated > 0 ? round2((double) frMinutesSum / frEvaluated) : 0.0,
            pct(frMet, frEvaluated),
            resEvaluated,
            resMissing,
            resEvaluated > 0 ? round2((double) resMinutesSum / resEvaluated) : 0.0,
            pct(resMet, resEvaluated),
            avgCsat,
            authorizedFeedback.size(),
            HELPDESK_DEF,
            trend,
            catRows,
            toLabelCounts(priorityMap, curTickets.size()),
            periodDelta(win.prevStart(), win.prevEnd(), curTickets.size(), prevCreated)
        );
    }

    private boolean isTicketAllowedInReportScope(
        HelpdeskTicket t,
        ExecutiveReportScopeService.ScopeContext ctx,
        Set<UUID> supportGroupIds
    ) {
        if (ctx.mode() == ReportScopeMode.PERSONAL) {
            return helpdeskAccessService.isRequester(t, ctx.actor(), ctx.viewerEmployee())
                && ctx.matchesEmployeeFilters(t.getRequester());
        }
        boolean authorized = helpdeskAccessService.isAuthorizedSupportStaffForTicket(
            t, ctx.actor(), ctx.viewerEmployee(), supportGroupIds
        ) || helpdeskAccessService.isRequester(t, ctx.actor(), ctx.viewerEmployee());
        if (!authorized) {
            return false;
        }
        if (ctx.requestedEmployeeId() != null || ctx.requestedDepartmentId() != null) {
            return ctx.matchesEmployeeFilters(t.getRequester());
        }
        if (ctx.mode() == ReportScopeMode.REPORTING_TEAM) {
            return ctx.matchesBaseEmployeeScope(t.getRequester())
                || helpdeskAccessService.isRequester(t, ctx.actor(), ctx.viewerEmployee());
        }
        return true;
    }

    private List<PayrollRun> filterRunsInRange(List<PayrollRun> runs, LocalDate start, LocalDate end) {
        return runs.stream()
            .filter(r -> !r.getPeriodEnd().isBefore(start) && !r.getPeriodStart().isAfter(end))
            .toList();
    }

    private boolean overlapsPeriod(int year, int month, LocalDate start, LocalDate end) {
        LocalDate pStart = LocalDate.of(year, month, 1);
        LocalDate pEnd = pStart.withDayOfMonth(pStart.lengthOfMonth());
        return !pEnd.isBefore(start) && !pStart.isAfter(end);
    }

    private static final class PayrollBucketAcc {
        final Set<UUID> runOrPayslipIds = new HashSet<>();
        long employees;
        BigDecimal gross = ZERO;
        BigDecimal ded = ZERO;
        BigDecimal er = ZERO;
        BigDecimal net = ZERO;

        void add(UUID id, BigDecimal g, BigDecimal d, BigDecimal e, BigDecimal n) {
            runOrPayslipIds.add(id);
            employees++;
            gross = gross.add(g);
            ded = ded.add(d);
            er = er.add(e);
            net = net.add(n);
        }

        ExecutiveReportDtos.PayrollPeriodPoint toPoint(String period) {
            return new ExecutiveReportDtos.PayrollPeriodPoint(
                period, runOrPayslipIds.size(), employees, gross, ded, er, net
            );
        }
    }

    private static final class PayrollDeptAcc {
        final String name;
        long count;
        BigDecimal gross = ZERO;
        BigDecimal ded = ZERO;
        BigDecimal er = ZERO;
        BigDecimal net = ZERO;

        PayrollDeptAcc(String name) {
            this.name = name;
        }

        void add(BigDecimal g, BigDecimal d, BigDecimal e, BigDecimal n) {
            count++;
            gross = gross.add(g);
            ded = ded.add(d);
            er = er.add(e);
            net = net.add(n);
        }

        ExecutiveReportDtos.PayrollDepartmentRow toDto(BigDecimal totalNet) {
            return new ExecutiveReportDtos.PayrollDepartmentRow(name, count, gross, ded, er, net, pct(net, totalNet));
        }
    }

    private static final class RecDeptAcc {
        final String name;
        long openJobs;
        long totalVac;
        long filledVac;
        long apps;
        long hired;

        RecDeptAcc(String name) {
            this.name = name;
        }

        ExecutiveReportDtos.RecruitmentDepartmentRow toDto() {
            return new ExecutiveReportDtos.RecruitmentDepartmentRow(name, openJobs, totalVac, filledVac, apps, hired);
        }
    }

    private static final class DocCatAcc {
        final DocumentCategory category;
        long total;
        long verified;
        long pending;
        long expiringSoon;
        long expired;

        DocCatAcc(DocumentCategory category) {
            this.category = category;
        }

        ExecutiveReportDtos.DocumentCategoryRow toDto() {
            return new ExecutiveReportDtos.DocumentCategoryRow(
                category.getCode(),
                category.getName(),
                category.getCategoryType().name(),
                category.isRequired(),
                total,
                verified,
                pending,
                expiringSoon,
                expired
            );
        }
    }

    private static final class HdCatAcc {
        final String code;
        final String name;
        long total;
        long active;
        long resolved;
        long breached;

        HdCatAcc(String code, String name) {
            this.code = code;
            this.name = name;
        }

        ExecutiveReportDtos.HelpdeskCategoryRow toDto() {
            return new ExecutiveReportDtos.HelpdeskCategoryRow(code, name, total, active, resolved, breached);
        }
    }
}
