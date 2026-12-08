package com.hrmspro.modules.payroll.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmspro.modules.attendance.config.AttendanceProperties;
import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.payroll.config.PayrollProperties;
import com.hrmspro.modules.payroll.domain.CalculationBase;
import com.hrmspro.modules.payroll.domain.CalculationType;
import com.hrmspro.modules.payroll.domain.ComponentType;
import com.hrmspro.modules.payroll.domain.EmployeeSalary;
import com.hrmspro.modules.payroll.domain.PayrollAdjustment;
import com.hrmspro.modules.payroll.domain.PayrollPolicy;
import com.hrmspro.modules.payroll.domain.PayrollRecord;
import com.hrmspro.modules.payroll.domain.PayrollRecordComponent;
import com.hrmspro.modules.payroll.domain.PayrollRecordStatus;
import com.hrmspro.modules.payroll.domain.PayrollRun;
import com.hrmspro.modules.payroll.domain.PayrollRunStatus;
import com.hrmspro.modules.payroll.domain.Payslip;
import com.hrmspro.modules.payroll.domain.PayslipStatus;
import com.hrmspro.modules.payroll.domain.ProrationBasis;
import com.hrmspro.modules.payroll.domain.SalaryComponent;
import com.hrmspro.modules.payroll.domain.SalaryStructure;
import com.hrmspro.modules.payroll.domain.SalaryStructureComponent;
import com.hrmspro.modules.payroll.dto.AssignEmployeeSalaryRequest;
import com.hrmspro.modules.payroll.dto.DepartmentPayrollReportItem;
import com.hrmspro.modules.payroll.dto.EmployeeCompensationOverviewResponse;
import com.hrmspro.modules.payroll.dto.EmployeeSalaryResponse;
import com.hrmspro.modules.payroll.dto.InitiatePayrollRunRequest;
import com.hrmspro.modules.payroll.dto.MonthlyPayrollReportItem;
import com.hrmspro.modules.payroll.dto.PayrollActionRequest;
import com.hrmspro.modules.payroll.dto.PayrollAdjustmentRequest;
import com.hrmspro.modules.payroll.dto.PayrollPolicyResponse;
import com.hrmspro.modules.payroll.dto.PayrollRecordDetailResponse;
import com.hrmspro.modules.payroll.dto.PayrollRecordResponse;
import com.hrmspro.modules.payroll.dto.PayrollRunResponse;
import com.hrmspro.modules.payroll.dto.PayrollSummaryReportResponse;
import com.hrmspro.modules.payroll.dto.PayslipDetailResponse;
import com.hrmspro.modules.payroll.dto.PayslipResponse;
import com.hrmspro.modules.payroll.dto.SalaryComponentRequest;
import com.hrmspro.modules.payroll.dto.SalaryComponentResponse;
import com.hrmspro.modules.payroll.dto.SalaryStructureComponentRequest;
import com.hrmspro.modules.payroll.dto.SalaryStructureRequest;
import com.hrmspro.modules.payroll.dto.SalaryStructureResponse;
import com.hrmspro.modules.payroll.dto.StructurePreviewRequest;
import com.hrmspro.modules.payroll.dto.StructurePreviewResponse;
import com.hrmspro.modules.payroll.dto.UpdatePayrollPolicyRequest;
import com.hrmspro.modules.payroll.repository.EmployeeSalaryRepository;
import com.hrmspro.modules.payroll.repository.PayrollPolicyRepository;
import com.hrmspro.modules.payroll.repository.PayrollRecordRepository;
import com.hrmspro.modules.payroll.repository.PayrollRunRepository;
import com.hrmspro.modules.payroll.repository.PayslipRepository;
import com.hrmspro.modules.payroll.repository.SalaryComponentRepository;
import com.hrmspro.modules.payroll.repository.SalaryStructureRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.PayrollLifecycleEvent;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PayrollService {

    private static final String DEFAULT_POLICY_CODE = "DEFAULT";
    private static final String STATUTORY_DISCLAIMER =
        "Amounts reflect configured company salary structure and attendance/leave rules. Statutory filings remain employer responsibility.";

    private final PayrollProperties payrollProperties;
    private final AttendanceProperties attendanceProperties;
    private final PayrollPolicyRepository policyRepository;
    private final AttendancePolicyRepository attendancePolicyRepository;
    private final SalaryComponentRepository componentRepository;
    private final SalaryStructureRepository structureRepository;
    private final EmployeeSalaryRepository employeeSalaryRepository;
    private final PayrollRunRepository runRepository;
    private final PayrollRecordRepository recordRepository;
    private final PayslipRepository payslipRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final PayrollCalculationService calculationService;
    private final PayrollMapper mapper;
    private final PayslipPdfService payslipPdfService;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    public PayrollService(
        PayrollProperties payrollProperties,
        AttendanceProperties attendanceProperties,
        PayrollPolicyRepository policyRepository,
        AttendancePolicyRepository attendancePolicyRepository,
        SalaryComponentRepository componentRepository,
        SalaryStructureRepository structureRepository,
        EmployeeSalaryRepository employeeSalaryRepository,
        PayrollRunRepository runRepository,
        PayrollRecordRepository recordRepository,
        PayslipRepository payslipRepository,
        EmployeeRepository employeeRepository,
        UserRepository userRepository,
        AttendanceRecordRepository attendanceRecordRepository,
        LeaveRequestRepository leaveRequestRepository,
        PayrollCalculationService calculationService,
        PayrollMapper mapper,
        PayslipPdfService payslipPdfService,
        ApplicationEventPublisher eventPublisher,
        ObjectMapper objectMapper
    ) {
        this.payrollProperties = payrollProperties;
        this.attendanceProperties = attendanceProperties;
        this.policyRepository = policyRepository;
        this.attendancePolicyRepository = attendancePolicyRepository;
        this.componentRepository = componentRepository;
        this.structureRepository = structureRepository;
        this.employeeSalaryRepository = employeeSalaryRepository;
        this.runRepository = runRepository;
        this.recordRepository = recordRepository;
        this.payslipRepository = payslipRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.calculationService = calculationService;
        this.mapper = mapper;
        this.payslipPdfService = payslipPdfService;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public PayrollPolicyResponse getPolicy() {
        return mapper.toPolicyResponse(getOrInitPolicyEntity());
    }

    @Transactional
    public PayrollPolicyResponse updatePolicy(UpdatePayrollPolicyRequest req, AuthUserPrincipal principal) {
        PayrollPolicy policy = getOrInitPolicyEntity();
        policy.setCurrencyCode(req.currencyCode().trim().toUpperCase(Locale.ROOT));
        policy.setProrationBasis(req.prorationBasis());
        policy.setTreatMissingAttendanceAsAbsent(req.treatMissingAttendanceAsAbsent());
        policy.setAutoPublishPayslipsOnFinalize(req.autoPublishPayslipsOnFinalize());
        policy.setEnableLateDeduction(req.enableLateDeduction());
        policy.setLateThresholdDays(req.lateThresholdDays());
        policy.setLatePenaltyFractionPerUnit(PayrollCalculationService.roundMoney(req.latePenaltyFractionPerUnit()));
        policy.setEnableOvertimePay(req.enableOvertimePay());
        policy.setOvertimeMultiplier(PayrollCalculationService.roundMoney(req.overtimeMultiplier()));
        policy.setCompanyDisplayName(req.companyDisplayName().trim());
        policy.setUpdatedBy(resolveUser(principal));
        return mapper.toPolicyResponse(policyRepository.save(policy));
    }

    @Transactional(readOnly = true)
    public List<SalaryComponentResponse> listComponents() {
        return componentRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
            .map(mapper::toComponentResponse)
            .toList();
    }

    @Transactional
    public SalaryComponentResponse createComponent(SalaryComponentRequest req) {
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (componentRepository.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "Salary component code '" + code + "' already exists.");
        }
        validateComponentRules(code, req.calculationType(), req.calculationBase());

        SalaryComponent component = new SalaryComponent();
        applyComponentFields(component, code, req);
        return mapper.toComponentResponse(componentRepository.save(component));
    }

    @Transactional
    public SalaryComponentResponse updateComponent(UUID id, SalaryComponentRequest req) {
        SalaryComponent component = componentRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Salary component not found."));
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (componentRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Salary component code '" + code + "' already exists.");
        }
        validateComponentRules(code, req.calculationType(), req.calculationBase());

        applyComponentFields(component, code, req);
        return mapper.toComponentResponse(componentRepository.save(component));
    }

    @Transactional(readOnly = true)
    public List<SalaryStructureResponse> listStructures() {
        return structureRepository.findAllByOrderByNameAsc().stream()
            .map(mapper::toStructureResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public SalaryStructureResponse getStructure(UUID id) {
        SalaryStructure structure = structureRepository.findWithComponentsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Salary structure not found."));
        return mapper.toStructureResponse(structure);
    }

    @Transactional
    public SalaryStructureResponse createStructure(SalaryStructureRequest req, AuthUserPrincipal principal) {
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (structureRepository.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "Salary structure code '" + code + "' already exists.");
        }
        SalaryStructure structure = new SalaryStructure();
        structure.setCreatedBy(resolveUser(principal));
        applyStructureFields(structure, code, req);
        // Validate zero-cycle / deterministic evaluation with a reference gross.
        calculationService.previewStructure(structure, new BigDecimal("50000.00"));
        SalaryStructure saved = structureRepository.save(structure);
        return mapper.toStructureResponse(structureRepository.findWithComponentsById(saved.getId()).orElse(saved));
    }

    @Transactional
    public SalaryStructureResponse updateStructure(UUID id, SalaryStructureRequest req) {
        SalaryStructure structure = structureRepository.findWithComponentsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Salary structure not found."));
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (structureRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Salary structure code '" + code + "' already exists.");
        }
        applyStructureFields(structure, code, req);
        calculationService.previewStructure(structure, new BigDecimal("50000.00"));
        SalaryStructure saved = structureRepository.save(structure);
        return mapper.toStructureResponse(structureRepository.findWithComponentsById(saved.getId()).orElse(saved));
    }

    @Transactional(readOnly = true)
    public StructurePreviewResponse previewStructure(UUID id, StructurePreviewRequest req) {
        SalaryStructure structure = structureRepository.findWithComponentsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Salary structure not found."));
        return calculationService.previewStructure(structure, req.monthlyGross());
    }

    @Transactional(readOnly = true)
    public List<EmployeeSalaryResponse> listEmployeeSalaries(boolean activeOnly) {
        LocalDate today = businessToday();
        List<EmployeeSalary> rows = activeOnly
            ? employeeSalaryRepository.findAllActiveAsOf(today)
            : employeeSalaryRepository.findAllByOrderByEmployee_FirstNameAscEmployee_LastNameAscEffectiveFromDesc();
        return rows.stream().map(es -> mapper.toEmployeeSalaryResponse(es, today)).toList();
    }

    @Transactional(readOnly = true)
    public EmployeeCompensationOverviewResponse getEmployeeCompensation(UUID employeeId) {
        Employee employee = employeeRepository.findWithDetailsById(employeeId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found."));
        LocalDate today = businessToday();
        List<EmployeeSalary> history = employeeSalaryRepository.findByEmployee_IdOrderByEffectiveFromDesc(employeeId);
        List<EmployeeSalaryResponse> mapped = history.stream()
            .map(es -> mapper.toEmployeeSalaryResponse(es, today))
            .toList();
        EmployeeSalaryResponse current = mapped.stream()
            .filter(EmployeeSalaryResponse::activeCurrently)
            .findFirst()
            .orElse(mapped.isEmpty() ? null : mapped.get(0));

        return new EmployeeCompensationOverviewResponse(
            employee.getId(),
            employee.getEmployeeCode(),
            employee.getFirstName() + " " + employee.getLastName(),
            employee.getDepartment() != null ? employee.getDepartment().getDepartmentName() : "Unassigned",
            employee.getDesignation(),
            current,
            mapped
        );
    }

    @Transactional
    public EmployeeSalaryResponse assignEmployeeSalary(
        UUID employeeId,
        AssignEmployeeSalaryRequest req,
        AuthUserPrincipal principal
    ) {
        Employee employee = employeeRepository.findWithDetailsById(employeeId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found."));
        SalaryStructure structure = structureRepository.findWithComponentsById(req.salaryStructureId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Salary structure not found."));
        if (!structure.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot assign an inactive salary structure.");
        }
        if (req.effectiveTo() != null && req.effectiveTo().isBefore(req.effectiveFrom())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "effectiveTo must be on or after effectiveFrom.");
        }

        LocalDate newStart = req.effectiveFrom();
        LocalDate newEnd = req.effectiveTo();
        List<EmployeeSalary> existing = employeeSalaryRepository.findByEmployee_IdOrderByEffectiveFromDesc(employeeId);

        EmployeeSalary openEndedPriorToClose = null;
        for (EmployeeSalary prev : existing) {
            if (prev.getEffectiveTo() == null) {
                if (!newStart.isAfter(prev.getEffectiveFrom())) {
                    throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Salary effective dates overlap with an existing open-ended salary starting " + prev.getEffectiveFrom() + "."
                    );
                }
                if (newEnd != null) {
                    throw new ApiException(
                        HttpStatus.CONFLICT,
                        "A finite salary revision overlaps with an open-ended active salary starting " + prev.getEffectiveFrom() + "."
                    );
                }
                openEndedPriorToClose = prev;
            } else {
                boolean overlaps = (newEnd == null || !prev.getEffectiveFrom().isAfter(newEnd))
                    && !prev.getEffectiveTo().isBefore(newStart);
                if (overlaps) {
                    throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Salary effective dates overlap with existing revision (" + prev.getEffectiveFrom() + " to " + prev.getEffectiveTo() + ")."
                    );
                }
            }
        }

        if (openEndedPriorToClose != null) {
            openEndedPriorToClose.setEffectiveTo(newStart.minusDays(1));
            employeeSalaryRepository.save(openEndedPriorToClose);
        }

        PayrollPolicy policy = getOrInitPolicyEntity();
        EmployeeSalary es = new EmployeeSalary();
        es.setEmployee(employee);
        es.setSalaryStructure(structure);
        es.setMonthlyGross(PayrollCalculationService.roundMoney(req.monthlyGross()));
        es.setEffectiveFrom(newStart);
        es.setEffectiveTo(newEnd);
        es.setCurrencyCode(
            req.currencyCode() != null && !req.currencyCode().isBlank()
                ? req.currencyCode().trim().toUpperCase(Locale.ROOT)
                : policy.getCurrencyCode()
        );
        es.setRevisionReason(req.revisionReason() != null ? req.revisionReason().trim() : null);
        es.setCreatedBy(resolveUser(principal));

        EmployeeSalary saved = employeeSalaryRepository.save(es);
        return mapper.toEmployeeSalaryResponse(employeeSalaryRepository.findWithDetailsById(saved.getId()).orElse(saved), businessToday());
    }

    @Transactional
    public PayrollRunResponse initiateRun(InitiatePayrollRunRequest req, AuthUserPrincipal principal) {
        EnumSet<PayrollRunStatus> inactiveStatuses = EnumSet.of(PayrollRunStatus.CANCELLED, PayrollRunStatus.FAILED);
        if (runRepository.existsByPayrollMonthAndPayrollYearAndStatusNotIn(req.month(), req.year(), inactiveStatuses)) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "An active payroll run already exists for " + req.month() + "/" + req.year() + "."
            );
        }

        PayrollPolicy policy = getOrInitPolicyEntity();
        AttendancePolicy attendancePolicy = resolveAttendancePolicy();
        YearMonth ym = YearMonth.of(req.year(), req.month());
        LocalDate periodStart = ym.atDay(1);
        LocalDate periodEnd = ym.atEndOfMonth();

        PayrollRun run = new PayrollRun();
        run.setPayrollMonth(req.month());
        run.setPayrollYear(req.year());
        run.setPeriodStart(periodStart);
        run.setPeriodEnd(periodEnd);
        run.setTotalCalendarDays(ym.lengthOfMonth());
        run.setTotalWorkingDays(calculationService.countWorkingDays(periodStart, periodEnd, attendancePolicy.getWeeklyOffDays()));
        run.setProrationBasis(policy.getProrationBasis());
        run.setCurrencyCode(policy.getCurrencyCode());
        run.setStatus(PayrollRunStatus.PROCESSING);
        run.setTotalEmployees(0);
        run.setFlaggedEmployees(0);
        run.setTotalGrossEarnings(PayrollCalculationService.ZERO);
        run.setTotalDeductions(PayrollCalculationService.ZERO);
        run.setTotalEmployerContributions(PayrollCalculationService.ZERO);
        run.setTotalNetPay(PayrollCalculationService.ZERO);
        run.setNotes(req.notes() != null ? req.notes().trim() : null);
        run.setInitiatedBy(resolveUser(principal));

        run = runRepository.saveAndFlush(run);

        calculateRunRecords(run, policy, attendancePolicy);
        run.setStatus(PayrollRunStatus.CALCULATED);
        run = runRepository.save(run);

        eventPublisher.publishEvent(new PayrollLifecycleEvent(
            PayrollLifecycleEvent.Kind.CALCULATED,
            run.getId(),
            run.getPayrollMonth(),
            run.getPayrollYear(),
            principal.getUser().getId(),
            principal.getUsername(),
            findUsersByRoles(Role.SUPER_ADMIN)
        ));

        return mapper.toRunResponse(run, 0);
    }

    @Transactional
    public PayrollRunResponse recalculateRun(UUID runId, AuthUserPrincipal principal) {
        PayrollRun run = runRepository.findWithUsersById(runId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll run not found."));
        if (run.getStatus() != PayrollRunStatus.DRAFT && run.getStatus() != PayrollRunStatus.CALCULATED) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Only DRAFT or CALCULATED payroll runs can be recalculated."
            );
        }

        PayrollPolicy policy = getOrInitPolicyEntity();
        AttendancePolicy attendancePolicy = resolveAttendancePolicy();
        run.setProrationBasis(policy.getProrationBasis());
        run.setCurrencyCode(policy.getCurrencyCode());
        run.setTotalWorkingDays(calculationService.countWorkingDays(
            run.getPeriodStart(),
            run.getPeriodEnd(),
            attendancePolicy.getWeeklyOffDays()
        ));

        calculateRunRecords(run, policy, attendancePolicy);
        run.setStatus(PayrollRunStatus.CALCULATED);
        PayrollRun saved = runRepository.save(run);
        return mapper.toRunResponse(saved, countPublishedPayslips(saved.getId()));
    }

    @Transactional(readOnly = true)
    public List<PayrollRunResponse> listRuns() {
        return runRepository.findAllByOrderByPayrollYearDescPayrollMonthDescCreatedAtDesc().stream()
            .map(r -> mapper.toRunResponse(r, countPublishedPayslips(r.getId())))
            .toList();
    }

    @Transactional(readOnly = true)
    public PayrollRunResponse getRun(UUID runId) {
        PayrollRun run = runRepository.findWithUsersById(runId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll run not found."));
        return mapper.toRunResponse(run, countPublishedPayslips(run.getId()));
    }

    @Transactional(readOnly = true)
    public PageResponse<PayrollRecordResponse> listRunRecords(
        UUID runId,
        String search,
        UUID departmentId,
        PayrollRecordStatus status,
        int page,
        int size
    ) {
        if (!runRepository.existsById(runId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Payroll run not found.");
        }
        Specification<PayrollRecord> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("payrollRun").get("id"), runId));
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("employee").get("department").get("id"), departmentId));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("employeeNameSnapshot")), pattern),
                    cb.like(cb.lower(root.get("employeeCodeSnapshot")), pattern),
                    cb.like(cb.lower(root.get("departmentNameSnapshot")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 100),
            Sort.by(Sort.Direction.ASC, "employeeCodeSnapshot")
        );
        Page<PayrollRecord> result = recordRepository.findAll(spec, pageable);
        return PageResponse.from(result.map(mapper::toRecordResponse));
    }

    @Transactional(readOnly = true)
    public PayrollRecordDetailResponse getRecordDetail(UUID recordId) {
        PayrollRecord record = recordRepository.findWithDetailsById(recordId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll record not found."));
        record.getAdjustments().forEach(a -> {
            if (a.getCreatedBy() != null) {
                a.getCreatedBy().getEmail();
            }
        });
        return mapper.toRecordDetailResponse(record);
    }

    @Transactional
    public PayrollRecordDetailResponse addAdjustment(
        UUID recordId,
        PayrollAdjustmentRequest req,
        AuthUserPrincipal principal
    ) {
        PayrollRecord record = recordRepository.findWithDetailsById(recordId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll record not found."));
        PayrollRun run = record.getPayrollRun();
        if (record.isLocked() || run.getStatus() == PayrollRunStatus.FINALIZED || run.getStatus() == PayrollRunStatus.APPROVED
            || run.getStatus() == PayrollRunStatus.CANCELLED || run.getStatus() == PayrollRunStatus.FAILED) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Manual adjustments cannot be added after payroll approval or finalization."
            );
        }
        if (req.adjustmentType() == ComponentType.EMPLOYER_CONTRIBUTION) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Adjustments must be EARNING or DEDUCTION.");
        }

        PayrollAdjustment adj = new PayrollAdjustment();
        adj.setPayrollRecord(record);
        adj.setAdjustmentType(req.adjustmentType());
        adj.setLabel(req.label().trim());
        adj.setAmount(PayrollCalculationService.roundMoney(req.amount()));
        adj.setReason(req.reason().trim());
        adj.setCreatedBy(resolveUser(principal));
        record.getAdjustments().add(adj);

        PayrollPolicy policy = getOrInitPolicyEntity();
        calculationService.recalculateAdjustmentsOnly(record, policy);
        PayrollRecord savedRecord = recordRepository.save(record);

        recomputeRunAggregates(run);
        runRepository.save(run);

        return mapper.toRecordDetailResponse(recordRepository.findWithDetailsById(savedRecord.getId()).orElse(savedRecord));
    }

    @Transactional
    public PayrollRunResponse approveRun(UUID runId, PayrollActionRequest req, AuthUserPrincipal principal) {
        requireSuperAdmin(principal);
        PayrollRun run = runRepository.findWithUsersById(runId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll run not found."));
        if (run.getStatus() != PayrollRunStatus.CALCULATED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only CALCULATED payroll runs can be approved.");
        }
        if (run.getFlaggedEmployees() > 0) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Resolve all " + run.getFlaggedEmployees() + " flagged payroll record(s) before approving."
            );
        }
        run.setStatus(PayrollRunStatus.APPROVED);
        run.setApprovedBy(resolveUser(principal));
        run.setApprovedAt(OffsetDateTime.now());
        if (req != null && req.notes() != null && !req.notes().isBlank()) {
            run.setNotes(req.notes().trim());
        }
        PayrollRun saved = runRepository.save(run);

        List<UUID> notifyUsers = new ArrayList<>(findUsersByRoles(Role.HR_ADMIN));
        if (saved.getInitiatedBy() != null && !notifyUsers.contains(saved.getInitiatedBy().getId())) {
            notifyUsers.add(saved.getInitiatedBy().getId());
        }
        eventPublisher.publishEvent(new PayrollLifecycleEvent(
            PayrollLifecycleEvent.Kind.APPROVED,
            saved.getId(),
            saved.getPayrollMonth(),
            saved.getPayrollYear(),
            principal.getUser().getId(),
            principal.getUsername(),
            notifyUsers
        ));

        return mapper.toRunResponse(saved, 0);
    }

    @Transactional
    public PayrollRunResponse finalizeRun(UUID runId, PayrollActionRequest req, AuthUserPrincipal principal) {
        requireSuperAdmin(principal);
        PayrollRun run = runRepository.findWithUsersById(runId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll run not found."));
        if (run.getStatus() != PayrollRunStatus.APPROVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Payroll run must be APPROVED before finalization.");
        }
        if (run.getFlaggedEmployees() > 0) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Cannot finalize payroll run with flagged records remaining."
            );
        }

        PayrollPolicy policy = getOrInitPolicyEntity();
        User actor = resolveUser(principal);
        OffsetDateTime now = OffsetDateTime.now();
        List<PayrollRecord> records = recordRepository.findByPayrollRun_IdOrderByEmployeeCodeSnapshotAsc(runId);

        List<UUID> publishedEmployeeUserIds = new ArrayList<>();
        boolean autoPublish = policy.isAutoPublishPayslipsOnFinalize();

        for (PayrollRecord record : records) {
            record.setLocked(true);
            record.setStatus(PayrollRecordStatus.LOCKED);
            recordRepository.save(record);

            if (payslipRepository.findByPayrollRecord_Id(record.getId()).isEmpty()) {
                Payslip payslip = createPayslipFromRecord(record, run, policy, autoPublish, actor, now);
                payslipRepository.save(payslip);
                if (autoPublish && record.getEmployee().getUser() != null) {
                    publishedEmployeeUserIds.add(record.getEmployee().getUser().getId());
                }
            }
        }

        run.setStatus(PayrollRunStatus.FINALIZED);
        run.setFinalizedBy(actor);
        run.setFinalizedAt(now);
        if (req != null && req.notes() != null && !req.notes().isBlank()) {
            run.setNotes(req.notes().trim());
        }
        PayrollRun saved = runRepository.save(run);

        List<UUID> hrAndInitiator = new ArrayList<>(findUsersByRoles(Role.HR_ADMIN));
        eventPublisher.publishEvent(new PayrollLifecycleEvent(
            PayrollLifecycleEvent.Kind.FINALIZED,
            saved.getId(),
            saved.getPayrollMonth(),
            saved.getPayrollYear(),
            actor.getId(),
            principal.getUsername(),
            hrAndInitiator
        ));

        if (!publishedEmployeeUserIds.isEmpty()) {
            eventPublisher.publishEvent(new PayrollLifecycleEvent(
                PayrollLifecycleEvent.Kind.PAYSLIPS_PUBLISHED,
                saved.getId(),
                saved.getPayrollMonth(),
                saved.getPayrollYear(),
                actor.getId(),
                principal.getUsername(),
                publishedEmployeeUserIds
            ));
        }

        return mapper.toRunResponse(saved, publishedEmployeeUserIds.size());
    }

    @Transactional
    public PayrollRunResponse publishRunPayslips(UUID runId, AuthUserPrincipal principal) {
        requireSuperAdmin(principal);
        PayrollRun run = runRepository.findWithUsersById(runId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll run not found."));
        if (run.getStatus() != PayrollRunStatus.FINALIZED) {
            throw new ApiException(HttpStatus.CONFLICT, "Payslips can only be published after finalization.");
        }

        User actor = resolveUser(principal);
        OffsetDateTime now = OffsetDateTime.now();
        List<Payslip> payslips = payslipRepository.findByPayrollRun_IdOrderByPayslipNumberAsc(runId);
        List<UUID> newlyPublishedUserIds = new ArrayList<>();

        for (Payslip p : payslips) {
            if (p.getStatus() == PayslipStatus.GENERATED) {
                p.setStatus(PayslipStatus.PUBLISHED);
                p.setPublishedAt(now);
                p.setPublishedBy(actor);
                payslipRepository.save(p);
                if (p.getEmployee().getUser() != null) {
                    newlyPublishedUserIds.add(p.getEmployee().getUser().getId());
                }
            }
        }

        if (!newlyPublishedUserIds.isEmpty()) {
            eventPublisher.publishEvent(new PayrollLifecycleEvent(
                PayrollLifecycleEvent.Kind.PAYSLIPS_PUBLISHED,
                run.getId(),
                run.getPayrollMonth(),
                run.getPayrollYear(),
                actor.getId(),
                principal.getUsername(),
                newlyPublishedUserIds
            ));
        }

        return mapper.toRunResponse(run, countPublishedPayslips(runId));
    }

    @Transactional
    public PayrollRunResponse cancelRun(UUID runId, PayrollActionRequest req) {
        PayrollRun run = runRepository.findWithUsersById(runId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll run not found."));
        if (run.getStatus() == PayrollRunStatus.FINALIZED) {
            throw new ApiException(HttpStatus.CONFLICT, "Finalized payroll runs cannot be cancelled.");
        }
        if (run.getStatus() == PayrollRunStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Payroll run is already cancelled.");
        }
        run.setStatus(PayrollRunStatus.CANCELLED);
        if (req != null && req.notes() != null && !req.notes().isBlank()) {
            run.setNotes(req.notes().trim());
        }
        return mapper.toRunResponse(runRepository.save(run), 0);
    }

    @Transactional(readOnly = true)
    public List<PayslipResponse> listRunPayslips(UUID runId) {
        if (!runRepository.existsById(runId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Payroll run not found.");
        }
        return payslipRepository.findByPayrollRun_IdOrderByPayslipNumberAsc(runId).stream()
            .map(mapper::toPayslipResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<PayslipResponse> listMyPayslips(AuthUserPrincipal principal, int page, int size) {
        Employee employee = employeeRepository.findWithDetailsByUser_Id(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee profile not found."));
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
        Page<Payslip> payslips = payslipRepository.findByEmployee_IdAndStatusOrderByPayrollYearDescPayrollMonthDesc(
            employee.getId(),
            PayslipStatus.PUBLISHED,
            pageable
        );
        return PageResponse.from(payslips.map(mapper::toPayslipResponse));
    }

    @Transactional(readOnly = true)
    public PayslipDetailResponse getMyPayslipDetail(UUID payslipId, AuthUserPrincipal principal) {
        Payslip payslip = resolveOwnedPublishedPayslip(payslipId, principal);
        return parsePayslipSnapshot(payslip);
    }

    @Transactional(readOnly = true)
    public PayslipDownload downloadMyPayslipPdf(UUID payslipId, AuthUserPrincipal principal) {
        Payslip payslip = resolveOwnedPublishedPayslip(payslipId, principal);
        PayslipDetailResponse detail = parsePayslipSnapshot(payslip);
        return new PayslipDownload(payslip.getPayslipNumber() + ".pdf", payslipPdfService.generatePayslipPdf(detail));
    }

    @Transactional(readOnly = true)
    public PayslipDetailResponse getAdminPayslipDetail(UUID payslipId) {
        Payslip payslip = payslipRepository.findWithDetailsById(payslipId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payslip not found."));
        return parsePayslipSnapshot(payslip);
    }

    @Transactional(readOnly = true)
    public PayslipDownload downloadAdminPayslipPdf(UUID payslipId) {
        Payslip payslip = payslipRepository.findWithDetailsById(payslipId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payslip not found."));
        PayslipDetailResponse detail = parsePayslipSnapshot(payslip);
        return new PayslipDownload(payslip.getPayslipNumber() + ".pdf", payslipPdfService.generatePayslipPdf(detail));
    }

    @Transactional(readOnly = true)
    public PayrollSummaryReportResponse getRunSummaryReport(UUID runId) {
        PayrollRun run = runRepository.findWithUsersById(runId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll run not found."));
        List<PayrollRecord> records = recordRepository.findByPayrollRun_IdOrderByEmployeeCodeSnapshotAsc(runId);

        BigDecimal totalLop = PayrollCalculationService.ZERO;
        BigDecimal totalPaidLeave = PayrollCalculationService.ZERO;
        BigDecimal totalUnpaidLeave = PayrollCalculationService.ZERO;
        for (PayrollRecord r : records) {
            totalLop = totalLop.add(r.getLopDays());
            totalPaidLeave = totalPaidLeave.add(r.getPaidLeaveDays());
            totalUnpaidLeave = totalUnpaidLeave.add(r.getUnpaidLeaveDays());
        }

        BigDecimal avgNet = run.getTotalEmployees() > 0
            ? run.getTotalNetPay().divide(BigDecimal.valueOf(run.getTotalEmployees()), 2, RoundingMode.HALF_UP)
            : PayrollCalculationService.ZERO;

        return new PayrollSummaryReportResponse(
            run.getId(),
            run.getPayrollMonth(),
            run.getPayrollYear(),
            run.getStatus(),
            run.getCurrencyCode(),
            run.getTotalEmployees(),
            run.getFlaggedEmployees(),
            run.getTotalGrossEarnings(),
            run.getTotalDeductions(),
            run.getTotalEmployerContributions(),
            run.getTotalNetPay(),
            avgNet,
            PayrollCalculationService.roundMoney(totalLop),
            PayrollCalculationService.roundMoney(totalPaidLeave),
            PayrollCalculationService.roundMoney(totalUnpaidLeave)
        );
    }

    @Transactional(readOnly = true)
    public List<DepartmentPayrollReportItem> getDepartmentReport(UUID runId) {
        if (!runRepository.existsById(runId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Payroll run not found.");
        }
        List<PayrollRecord> records = recordRepository.findByPayrollRun_IdOrderByEmployeeCodeSnapshotAsc(runId);
        Map<String, DeptAgg> groups = new LinkedHashMap<>();

        for (PayrollRecord r : records) {
            String dept = r.getDepartmentNameSnapshot() != null ? r.getDepartmentNameSnapshot() : "Unassigned";
            groups.computeIfAbsent(dept, k -> new DeptAgg(dept)).add(r);
        }

        return groups.values().stream()
            .map(DeptAgg::toDto)
            .sorted(Comparator.comparing(DepartmentPayrollReportItem::totalNetPay).reversed())
            .toList();
    }

    @Transactional(readOnly = true)
    public List<MonthlyPayrollReportItem> getMonthlyTrendReport() {
        return runRepository.findAllByOrderByPayrollYearDescPayrollMonthDescCreatedAtDesc().stream()
            .filter(r -> r.getStatus() != PayrollRunStatus.CANCELLED && r.getStatus() != PayrollRunStatus.FAILED)
            .map(r -> new MonthlyPayrollReportItem(
                r.getId(),
                r.getPayrollMonth(),
                r.getPayrollYear(),
                r.getStatus(),
                r.getCurrencyCode(),
                r.getTotalEmployees(),
                r.getFlaggedEmployees(),
                r.getTotalGrossEarnings(),
                r.getTotalDeductions(),
                r.getTotalEmployerContributions(),
                r.getTotalNetPay(),
                r.getFinalizedAt()
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    public byte[] exportRunCsv(UUID runId) {
        PayrollRun run = runRepository.findWithUsersById(runId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll run not found."));
        List<PayrollRecord> records = recordRepository.findByPayrollRun_IdOrderByEmployeeCodeSnapshotAsc(runId);

        StringBuilder sb = new StringBuilder();
        sb.append("Payroll Period,Employee Code,Employee Name,Department,Designation,Salary Structure,Currency,")
            .append("Configured Monthly Gross,Scheduled Working Days,Attended Days,Paid Leave Days,Unpaid Leave Days,")
            .append("Absent Days,LOP Days,Payable Days,Basis Days,Prorated Gross,Gross Earnings,Total Deductions,")
            .append("Manual Earnings Adj,Manual Deductions Adj,Employer Contributions,Net Pay,Status,Warning\n");

        String period = run.getPayrollYear() + "-" + String.format("%02d", run.getPayrollMonth());
        for (PayrollRecord r : records) {
            sb.append(csvCell(period)).append(',')
                .append(csvCell(r.getEmployeeCodeSnapshot())).append(',')
                .append(csvCell(r.getEmployeeNameSnapshot())).append(',')
                .append(csvCell(r.getDepartmentNameSnapshot())).append(',')
                .append(csvCell(r.getDesignationSnapshot())).append(',')
                .append(csvCell(r.getSalaryStructureNameSnapshot())).append(',')
                .append(csvCell(r.getCurrencyCode())).append(',')
                .append(r.getMonthlyGrossConfigured()).append(',')
                .append(r.getScheduledWorkingDays()).append(',')
                .append(r.getAttendedDays()).append(',')
                .append(r.getPaidLeaveDays()).append(',')
                .append(r.getUnpaidLeaveDays()).append(',')
                .append(r.getAbsentDays()).append(',')
                .append(r.getLopDays()).append(',')
                .append(r.getPayableDays()).append(',')
                .append(r.getTotalDaysInBasis()).append(',')
                .append(r.getProratedGross()).append(',')
                .append(r.getTotalEarnings()).append(',')
                .append(r.getTotalDeductions()).append(',')
                .append(r.getManualEarningsAdjustment()).append(',')
                .append(r.getManualDeductionsAdjustment()).append(',')
                .append(r.getEmployerContributions()).append(',')
                .append(r.getNetPay()).append(',')
                .append(csvCell(r.getStatus().name())).append(',')
                .append(csvCell(r.getWarningMessage() != null ? r.getWarningMessage() : ""))
                .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void calculateRunRecords(PayrollRun run, PayrollPolicy policy, AttendancePolicy attendancePolicy) {
        LocalDate periodStart = run.getPeriodStart();
        LocalDate periodEnd = run.getPeriodEnd();
        YearMonth yearMonth = YearMonth.of(run.getPayrollYear(), run.getPayrollMonth());

        List<Employee> allEmployees = employeeRepository.findAll(Sort.by(Sort.Direction.ASC, "employeeCode"));
        List<UUID> candidateIds = allEmployees.stream().map(Employee::getId).toList();
        if (candidateIds.isEmpty()) {
            run.setTotalEmployees(0);
            run.setFlaggedEmployees(0);
            return;
        }

        Map<UUID, List<EmployeeSalary>> salariesByEmployee = new HashMap<>();
        for (EmployeeSalary es : employeeSalaryRepository.findEffectiveSalariesForPeriod(candidateIds, periodStart, periodEnd)) {
            salariesByEmployee.computeIfAbsent(es.getEmployee().getId(), k -> new ArrayList<>()).add(es);
        }

        Map<UUID, List<AttendanceRecord>> attendanceByEmployee = new HashMap<>();
        for (AttendanceRecord ar : attendanceRecordRepository.findByEmployee_IdInAndAttendanceDateBetween(candidateIds, periodStart, periodEnd)) {
            attendanceByEmployee.computeIfAbsent(ar.getEmployee().getId(), k -> new ArrayList<>()).add(ar);
        }

        Map<UUID, List<LeaveRequest>> leavesByEmployee = new HashMap<>();
        for (LeaveRequest lr : leaveRequestRepository.findApprovedLeavesOverlappingPeriod(candidateIds, periodStart, periodEnd)) {
            leavesByEmployee.computeIfAbsent(lr.getEmployee().getId(), k -> new ArrayList<>()).add(lr);
        }

        Map<UUID, PayrollRecord> existingByEmployee = new HashMap<>();
        for (PayrollRecord rec : recordRepository.findByPayrollRun_IdOrderByEmployeeCodeSnapshotAsc(run.getId())) {
            existingByEmployee.put(rec.getEmployee().getId(), rec);
        }

        List<PayrollRecord> processedRecords = new ArrayList<>();
        for (Employee emp : allEmployees) {
            if (emp.getDateOfJoining().isAfter(periodEnd)) {
                continue;
            }
            if (emp.getDateOfExit() != null && emp.getDateOfExit().isBefore(periodStart)) {
                continue;
            }
            List<EmployeeSalary> empSalaries = salariesByEmployee.getOrDefault(emp.getId(), List.of());
            boolean hasSalary = !empSalaries.isEmpty();
            boolean activeEligible = emp.getEmploymentStatus() == EmploymentStatus.ACTIVE
                || emp.getEmploymentStatus() == EmploymentStatus.ON_LEAVE;
            if (!activeEligible && !hasSalary) {
                continue;
            }

            PayrollRecord record = existingByEmployee.getOrDefault(emp.getId(), new PayrollRecord());
            record.setPayrollRun(run);
            record.setEmployee(emp);

            calculationService.computeAndPopulateRecord(
                record,
                emp,
                yearMonth,
                policy,
                attendancePolicy,
                empSalaries,
                attendanceByEmployee.getOrDefault(emp.getId(), List.of()),
                leavesByEmployee.getOrDefault(emp.getId(), List.of())
            );
            processedRecords.add(recordRepository.save(record));
        }

        recomputeRunAggregatesFromList(run, processedRecords);
    }

    private void recomputeRunAggregates(PayrollRun run) {
        recomputeRunAggregatesFromList(run, recordRepository.findByPayrollRun_IdOrderByEmployeeCodeSnapshotAsc(run.getId()));
    }

    private void recomputeRunAggregatesFromList(PayrollRun run, List<PayrollRecord> records) {
        BigDecimal gross = PayrollCalculationService.ZERO;
        BigDecimal deductions = PayrollCalculationService.ZERO;
        BigDecimal employerContribs = PayrollCalculationService.ZERO;
        BigDecimal net = PayrollCalculationService.ZERO;
        int flagged = 0;

        for (PayrollRecord r : records) {
            gross = gross.add(r.getTotalEarnings());
            deductions = deductions.add(r.getTotalDeductions());
            employerContribs = employerContribs.add(r.getEmployerContributions());
            net = net.add(r.getNetPay());
            if (r.getStatus() == PayrollRecordStatus.FLAGGED) {
                flagged++;
            }
        }

        run.setTotalEmployees(records.size());
        run.setFlaggedEmployees(flagged);
        run.setTotalGrossEarnings(PayrollCalculationService.roundMoney(gross));
        run.setTotalDeductions(PayrollCalculationService.roundMoney(deductions));
        run.setTotalEmployerContributions(PayrollCalculationService.roundMoney(employerContribs));
        run.setTotalNetPay(PayrollCalculationService.roundMoney(net));
    }

    private Payslip createPayslipFromRecord(
        PayrollRecord record,
        PayrollRun run,
        PayrollPolicy policy,
        boolean autoPublish,
        User actor,
        OffsetDateTime now
    ) {
        Payslip payslip = new Payslip();
        payslip.setPayrollRecord(record);
        payslip.setPayrollRun(run);
        payslip.setEmployee(record.getEmployee());
        String number = "PS-" + run.getPayrollYear() + "-"
            + String.format("%02d", run.getPayrollMonth()) + "-"
            + record.getEmployeeCodeSnapshot();
        payslip.setPayslipNumber(number);
        payslip.setPayrollMonth(run.getPayrollMonth());
        payslip.setPayrollYear(run.getPayrollYear());
        payslip.setCurrencyCode(record.getCurrencyCode());
        payslip.setStatus(autoPublish ? PayslipStatus.PUBLISHED : PayslipStatus.GENERATED);
        payslip.setGeneratedAt(now);
        if (autoPublish) {
            payslip.setPublishedAt(now);
            payslip.setPublishedBy(actor);
        }
        payslip.setGrossEarnings(record.getTotalEarnings());
        payslip.setTotalDeductions(record.getTotalDeductions());
        payslip.setEmployerContributions(record.getEmployerContributions());
        payslip.setNetPay(record.getNetPay());

        PayslipDetailResponse snapshot = buildPayslipSnapshotDto(payslip, record, run, policy);
        try {
            payslip.setSnapshotJson(objectMapper.writeValueAsString(snapshot));
        } catch (JsonProcessingException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to serialize payslip snapshot.");
        }
        return payslip;
    }

    private PayslipDetailResponse buildPayslipSnapshotDto(
        Payslip payslip,
        PayrollRecord record,
        PayrollRun run,
        PayrollPolicy policy
    ) {
        List<PayslipDetailResponse.Line> earnings = new ArrayList<>();
        List<PayslipDetailResponse.Line> deductions = new ArrayList<>();
        List<PayslipDetailResponse.Line> employerLines = new ArrayList<>();

        for (PayrollRecordComponent c : record.getComponentLines()) {
            PayslipDetailResponse.Line line = new PayslipDetailResponse.Line(
                c.getComponentCode(),
                c.getComponentName(),
                c.getConfiguredValue(),
                c.getCalculatedAmount(),
                c.isProrated()
            );
            if (c.getComponentType() == ComponentType.EARNING) {
                earnings.add(line);
            } else if (c.getComponentType() == ComponentType.DEDUCTION) {
                deductions.add(line);
            } else {
                employerLines.add(line);
            }
        }

        List<PayslipDetailResponse.AdjustmentLine> adjustmentLines = record.getAdjustments().stream()
            .map(a -> new PayslipDetailResponse.AdjustmentLine(
                a.getAdjustmentType().name(),
                a.getLabel(),
                a.getAmount(),
                a.getReason()
            ))
            .toList();

        return new PayslipDetailResponse(
            payslip.getId(),
            run.getId(),
            record.getId(),
            policy.getCompanyDisplayName(),
            payslip.getPayslipNumber(),
            run.getPayrollMonth(),
            run.getPayrollYear(),
            record.getPeriodStart(),
            record.getPeriodEnd(),
            record.getCurrencyCode(),
            payslip.getStatus(),
            payslip.getGeneratedAt(),
            payslip.getPublishedAt(),
            record.getEmployeeCodeSnapshot(),
            record.getEmployeeNameSnapshot(),
            record.getDepartmentNameSnapshot(),
            record.getDesignationSnapshot(),
            record.getSalaryStructureNameSnapshot(),
            record.getMonthlyGrossConfigured(),
            record.getScheduledWorkingDays(),
            record.getAttendedDays(),
            record.getPaidLeaveDays(),
            record.getUnpaidLeaveDays(),
            record.getAbsentDays(),
            record.getLopDays(),
            record.getPayableDays(),
            record.getTotalDaysInBasis(),
            record.getTotalEarnings(),
            record.getTotalDeductions(),
            record.getLopDeductionAmount(),
            record.getEmployerContributions(),
            record.getNetPay(),
            record.getCalculationNotes(),
            earnings,
            deductions,
            employerLines,
            adjustmentLines,
            STATUTORY_DISCLAIMER
        );
    }

    private Payslip resolveOwnedPublishedPayslip(UUID payslipId, AuthUserPrincipal principal) {
        Employee employee = employeeRepository.findWithDetailsByUser_Id(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee profile not found."));
        Payslip payslip = payslipRepository.findWithDetailsById(payslipId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payslip not found."));
        if (!payslip.getEmployee().getId().equals(employee.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to access another employee's payslip.");
        }
        if (payslip.getStatus() != PayslipStatus.PUBLISHED) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Payslip has not been published yet.");
        }
        return payslip;
    }

    private PayslipDetailResponse parsePayslipSnapshot(Payslip payslip) {
        try {
            PayslipDetailResponse parsed = objectMapper.readValue(payslip.getSnapshotJson(), PayslipDetailResponse.class);
            // Reflect current ID & status/publishedAt if generated before later publish step.
            return new PayslipDetailResponse(
                payslip.getId(),
                parsed.payrollRunId(),
                parsed.payrollRecordId(),
                parsed.companyDisplayName(),
                payslip.getPayslipNumber(),
                payslip.getPayrollMonth(),
                payslip.getPayrollYear(),
                parsed.periodStart(),
                parsed.periodEnd(),
                payslip.getCurrencyCode(),
                payslip.getStatus(),
                payslip.getGeneratedAt(),
                payslip.getPublishedAt(),
                parsed.employeeCode(),
                parsed.employeeName(),
                parsed.departmentName(),
                parsed.designation(),
                parsed.salaryStructureName(),
                parsed.monthlyGrossConfigured(),
                parsed.scheduledWorkingDays(),
                parsed.attendedDays(),
                parsed.paidLeaveDays(),
                parsed.unpaidLeaveDays(),
                parsed.absentDays(),
                parsed.lopDays(),
                parsed.payableDays(),
                parsed.totalDaysInBasis(),
                parsed.grossEarnings(),
                parsed.totalDeductions(),
                parsed.lopDeductionAmount(),
                parsed.employerContributions(),
                parsed.netPay(),
                parsed.calculationNotes(),
                parsed.earnings(),
                parsed.deductions(),
                parsed.employerContributionLines(),
                parsed.adjustments(),
                parsed.statutoryDisclaimer()
            );
        } catch (JsonProcessingException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to parse payslip snapshot.");
        }
    }

    private PayrollPolicy getOrInitPolicyEntity() {
        return policyRepository.findByCode(DEFAULT_POLICY_CODE).orElseGet(() -> {
            PayrollPolicy p = new PayrollPolicy();
            p.setCode(DEFAULT_POLICY_CODE);
            p.setCurrencyCode(payrollProperties.getCurrencyCode().trim().toUpperCase(Locale.ROOT));
            p.setProrationBasis(parseProrationBasis(payrollProperties.getDefaultProrationBasis()));
            p.setTreatMissingAttendanceAsAbsent(payrollProperties.isTreatMissingAttendanceAsAbsent());
            p.setAutoPublishPayslipsOnFinalize(payrollProperties.isAutoPublishPayslipsOnFinalize());
            p.setEnableLateDeduction(payrollProperties.isEnableLateDeduction());
            p.setLateThresholdDays(3);
            p.setLatePenaltyFractionPerUnit(new BigDecimal("0.50"));
            p.setEnableOvertimePay(payrollProperties.isEnableOvertimePay());
            p.setOvertimeMultiplier(new BigDecimal("1.50"));
            p.setCompanyDisplayName(payrollProperties.getCompanyDisplayName());
            return policyRepository.save(p);
        });
    }

    private AttendancePolicy resolveAttendancePolicy() {
        return attendancePolicyRepository.findByPolicyKey("DEFAULT").orElseGet(() -> {
            AttendancePolicy fallback = new AttendancePolicy();
            fallback.setPolicyKey("DEFAULT");
            fallback.setTimezone(attendanceProperties.getTimezone());
            fallback.setWorkStartTime(attendanceProperties.getWorkStartTime());
            fallback.setWorkEndTime(attendanceProperties.getWorkEndTime());
            fallback.setGracePeriodMinutes(attendanceProperties.getGracePeriodMinutes());
            fallback.setMinFullDayMinutes(attendanceProperties.getMinFullDayMinutes());
            fallback.setMinHalfDayMinutes(attendanceProperties.getMinHalfDayMinutes());
            fallback.setWeeklyOffDays(attendanceProperties.getWeeklyOffDays());
            return fallback;
        });
    }

    private void validateComponentRules(String code, CalculationType calcType, CalculationBase calcBase) {
        if (calcType == CalculationType.FIXED && calcBase != CalculationBase.NONE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FIXED salary components must use calculationBase NONE.");
        }
        if (calcType == CalculationType.PERCENTAGE && calcBase == CalculationBase.NONE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PERCENTAGE salary components require calculationBase MONTHLY_GROSS or BASIC.");
        }
        if ("BASIC".equalsIgnoreCase(code) && calcBase == CalculationBase.BASIC) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "BASIC component cannot reference BASIC as its calculation base.");
        }
    }

    private void applyComponentFields(SalaryComponent c, String code, SalaryComponentRequest req) {
        c.setCode(code);
        c.setName(req.name().trim());
        c.setComponentType(req.componentType());
        c.setCalculationType(req.calculationType());
        c.setCalculationBase(req.calculationBase());
        c.setDefaultValue(PayrollCalculationService.roundMoney(req.defaultValue()));
        c.setProratable(req.proratable());
        c.setTaxable(req.taxable());
        c.setStatutory(req.statutory());
        c.setActive(req.active());
        c.setDisplayOrder(req.displayOrder());
        c.setDescription(req.description() != null ? req.description().trim() : null);
    }

    private void applyStructureFields(SalaryStructure structure, String code, SalaryStructureRequest req) {
        structure.setCode(code);
        structure.setName(req.name().trim());
        structure.setDescription(req.description() != null ? req.description().trim() : null);
        structure.setActive(req.active());
        structure.getComponents().clear();

        Set<UUID> seenComponents = new HashSet<>();
        for (SalaryStructureComponentRequest item : req.components()) {
            if (!seenComponents.add(item.componentId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Duplicate salary component in structure definition.");
            }
            SalaryComponent component = componentRepository.findById(item.componentId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Salary component not found: " + item.componentId()));

            CalculationType effType = item.overrideCalculationType() != null
                ? item.overrideCalculationType()
                : component.getCalculationType();
            CalculationBase effBase = item.overrideCalculationBase() != null
                ? item.overrideCalculationBase()
                : component.getCalculationBase();
            validateComponentRules(component.getCode(), effType, effBase);

            SalaryStructureComponent sc = new SalaryStructureComponent();
            sc.setSalaryStructure(structure);
            sc.setSalaryComponent(component);
            sc.setOverrideCalculationType(item.overrideCalculationType());
            sc.setOverrideCalculationBase(item.overrideCalculationBase());
            sc.setAmountOrPercentage(PayrollCalculationService.roundMoney(item.amountOrPercentage()));
            sc.setProratable(item.proratable());
            sc.setDisplayOrder(item.displayOrder());
            structure.getComponents().add(sc);
        }
    }

    private User resolveUser(AuthUserPrincipal principal) {
        return userRepository.findById(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user not found."));
    }

    private void requireSuperAdmin(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser().getRole() != Role.SUPER_ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only SUPER_ADMIN may approve, finalize, or publish payroll runs.");
        }
    }

    private List<UUID> findUsersByRoles(Role role) {
        return userRepository.findByRoleInAndStatus(List.of(role), AccountStatus.ACTIVE).stream()
            .map(User::getId)
            .toList();
    }

    private long countPublishedPayslips(UUID runId) {
        return payslipRepository.countByPayrollRun_IdAndStatus(runId, PayslipStatus.PUBLISHED);
    }

    private ProrationBasis parseProrationBasis(String raw) {
        try {
            return ProrationBasis.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return ProrationBasis.CALENDAR_DAYS;
        }
    }

    private LocalDate businessToday() {
        String tz = attendancePolicyRepository.findByPolicyKey("DEFAULT")
            .map(AttendancePolicy::getTimezone)
            .orElse(payrollProperties.getTimezone());
        return LocalDate.now(ZoneId.of(tz));
    }

    private String csvCell(String val) {
        String s = val == null ? "" : val;
        if (!s.isEmpty() && (s.startsWith("=") || s.startsWith("+") || s.startsWith("-") || s.startsWith("@"))) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    public record PayslipDownload(String filename, byte[] bytes) {
    }

    private static final class DeptAgg {
        private final String dept;
        private int count;
        private BigDecimal gross = PayrollCalculationService.ZERO;
        private BigDecimal ded = PayrollCalculationService.ZERO;
        private BigDecimal emp = PayrollCalculationService.ZERO;
        private BigDecimal net = PayrollCalculationService.ZERO;

        DeptAgg(String dept) {
            this.dept = dept;
        }

        void add(PayrollRecord r) {
            count++;
            gross = gross.add(r.getTotalEarnings());
            ded = ded.add(r.getTotalDeductions());
            emp = emp.add(r.getEmployerContributions());
            net = net.add(r.getNetPay());
        }

        DepartmentPayrollReportItem toDto() {
            return new DepartmentPayrollReportItem(
                dept,
                count,
                PayrollCalculationService.roundMoney(gross),
                PayrollCalculationService.roundMoney(ded),
                PayrollCalculationService.roundMoney(emp),
                PayrollCalculationService.roundMoney(net)
            );
        }
    }
}
