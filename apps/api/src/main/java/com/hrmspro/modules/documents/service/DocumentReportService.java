package com.hrmspro.modules.documents.service;

import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.domain.DocumentAcknowledgment;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.modules.documents.domain.DocumentRequest;
import com.hrmspro.modules.documents.domain.DocumentRequestStatus;
import com.hrmspro.modules.documents.domain.DocumentStatus;
import com.hrmspro.modules.documents.domain.DocumentVisibility;
import com.hrmspro.modules.documents.dto.AcknowledgmentReportItemResponse;
import com.hrmspro.modules.documents.dto.ComplianceReportResponse;
import com.hrmspro.modules.documents.dto.DocumentRequestResponse;
import com.hrmspro.modules.documents.dto.DocumentResponse;
import com.hrmspro.modules.documents.dto.DocumentSummaryResponse;
import com.hrmspro.modules.documents.dto.ExpiryReportResponse;
import com.hrmspro.modules.documents.repository.DocumentAcknowledgmentRepository;
import com.hrmspro.modules.documents.repository.DocumentCategoryRepository;
import com.hrmspro.modules.documents.repository.DocumentRepository;
import com.hrmspro.modules.documents.repository.DocumentRequestRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DocumentReportService {

    private static final String COMPLIANCE_DISCLAIMER =
        "Completeness reflects internal HRMS Pro category requirements configured by HR administrators and does not represent independent legal or statutory verification.";

    private final DocumentRepository documentRepository;
    private final DocumentCategoryRepository categoryRepository;
    private final DocumentRequestRepository requestRepository;
    private final DocumentAcknowledgmentRepository acknowledgmentRepository;
    private final EmployeeRepository employeeRepository;
    private final DocumentService documentService;
    private final DocumentAccessService accessService;
    private final DocumentMapper mapper;

    public DocumentReportService(
        DocumentRepository documentRepository,
        DocumentCategoryRepository categoryRepository,
        DocumentRequestRepository requestRepository,
        DocumentAcknowledgmentRepository acknowledgmentRepository,
        EmployeeRepository employeeRepository,
        DocumentService documentService,
        DocumentAccessService accessService,
        DocumentMapper mapper
    ) {
        this.documentRepository = documentRepository;
        this.categoryRepository = categoryRepository;
        this.requestRepository = requestRepository;
        this.acknowledgmentRepository = acknowledgmentRepository;
        this.employeeRepository = employeeRepository;
        this.documentService = documentService;
        this.accessService = accessService;
        this.mapper = mapper;
    }

    public DocumentSummaryResponse getSummary(AuthUserPrincipal principal) {
        Employee viewer = accessService.resolveCurrentEmployee(principal);
        Role role = principal.getUser().getRole();
        LocalDate today = documentService.businessToday();

        long pendingAckCount = computePendingAcknowledgmentsForViewer(principal, viewer);
        long publishedCompanyCount = documentService.listCompanyLibrary(null, null, false, principal).size();

        if (accessService.isAdmin(role)) {
            List<Document> activeDocs = documentRepository.findAll().stream()
                .filter(d -> d.getStatus() != DocumentStatus.ARCHIVED)
                .toList();
            long totalAuthorized = activeDocs.size();
            long expired = activeDocs.stream().filter(d -> isEffectivelyExpired(d, today)).count();
            long verified = activeDocs.stream().filter(d -> d.getStatus() == DocumentStatus.VERIFIED && !isEffectivelyExpired(d, today)).count();
            long pending = activeDocs.stream().filter(d -> d.getStatus() == DocumentStatus.PENDING_VERIFICATION).count();
            long rejected = activeDocs.stream().filter(d -> d.getStatus() == DocumentStatus.REJECTED).count();
            long expiringSoon = activeDocs.stream()
                .filter(d -> !isEffectivelyExpired(d, today) && d.getExpiryDate() != null && !d.getExpiryDate().isAfter(today.plusDays(30)))
                .count();
            long archived = documentRepository.countByStatus(DocumentStatus.ARCHIVED);

            EnumSet<DocumentRequestStatus> openReqStatuses = EnumSet.of(
                DocumentRequestStatus.PENDING,
                DocumentRequestStatus.SUBMITTED,
                DocumentRequestStatus.UNDER_REVIEW,
                DocumentRequestStatus.REJECTED
            );
            long pendingRequests = requestRepository.countByStatusIn(openReqStatuses);
            long overdueRequests = requestRepository.countByStatusInAndDueDateBefore(openReqStatuses, today);

            long missingRequiredSlots = countMissingRequiredEmployeeDocumentSlots(activeDocs);

            return new DocumentSummaryResponse(
                totalAuthorized,
                verified,
                pending,
                rejected,
                expiringSoon,
                expired,
                archived,
                publishedCompanyCount,
                pendingRequests,
                overdueRequests,
                pendingAckCount,
                missingRequiredSlots
            );
        }

        // Scoped summary for EMPLOYEE / SENIOR_MANAGER
        List<Document> visibleDocs = documentRepository.findAll().stream()
            .filter(d -> d.getStatus() != DocumentStatus.ARCHIVED && accessService.canViewDocument(d, principal, viewer))
            .toList();
        List<Document> personalDocs = viewer != null
            ? visibleDocs.stream().filter(d -> d.getOwnerEmployee() != null && d.getOwnerEmployee().getId().equals(viewer.getId())).toList()
            : List.of();

        long expired = personalDocs.stream().filter(d -> isEffectivelyExpired(d, today)).count();
        long verified = personalDocs.stream().filter(d -> d.getStatus() == DocumentStatus.VERIFIED && !isEffectivelyExpired(d, today)).count();
        long pending = personalDocs.stream().filter(d -> d.getStatus() == DocumentStatus.PENDING_VERIFICATION).count();
        long rejected = personalDocs.stream().filter(d -> d.getStatus() == DocumentStatus.REJECTED).count();
        long expiringSoon = personalDocs.stream()
            .filter(d -> !isEffectivelyExpired(d, today) && d.getExpiryDate() != null && !d.getExpiryDate().isAfter(today.plusDays(30)))
            .count();

        long pendingReqs = 0;
        long overdueReqs = 0;
        long missingRequired = 0;
        if (viewer != null) {
            EnumSet<DocumentRequestStatus> openReqStatuses = EnumSet.of(
                DocumentRequestStatus.PENDING,
                DocumentRequestStatus.SUBMITTED,
                DocumentRequestStatus.UNDER_REVIEW,
                DocumentRequestStatus.REJECTED
            );
            List<DocumentRequest> myReqs = requestRepository.findByStatusIn(openReqStatuses).stream()
                .filter(r -> r.getEmployee().getId().equals(viewer.getId()))
                .toList();
            pendingReqs = myReqs.size();
            overdueReqs = myReqs.stream().filter(r -> r.getDueDate().isBefore(today)).count();

            Set<UUID> verifiedCats = personalDocs.stream()
                .filter(d -> d.getStatus() == DocumentStatus.VERIFIED && !isEffectivelyExpired(d, today))
                .map(d -> d.getCategory().getId())
                .collect(Collectors.toSet());
            missingRequired = categoryRepository.findByCategoryTypeAndRequiredTrueAndActiveTrueOrderByNameAsc(CategoryType.EMPLOYEE)
                .stream()
                .filter(c -> !verifiedCats.contains(c.getId()))
                .count();
        }

        return new DocumentSummaryResponse(
            visibleDocs.size(),
            verified,
            pending,
            rejected,
            expiringSoon,
            expired,
            0L,
            publishedCompanyCount,
            pendingReqs,
            overdueReqs,
            pendingAckCount,
            missingRequired
        );
    }

    public ExpiryReportResponse getExpiryReport(int daysWindow, AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        int boundedWindow = Math.min(Math.max(daysWindow, 1), 365);
        LocalDate today = documentService.businessToday();
        Employee viewer = accessService.resolveCurrentEmployee(principal);

        List<Document> docsWithExpiry = documentRepository.findByExpiryDateIsNotNullAndStatusNotIn(
            EnumSet.of(DocumentStatus.ARCHIVED, DocumentStatus.DRAFT)
        );

        long expiring7 = 0L;
        long expiring30 = 0L;
        long expiring60 = 0L;
        List<DocumentResponse> expiringList = new ArrayList<>();
        List<DocumentResponse> expiredList = new ArrayList<>();

        for (Document d : docsWithExpiry) {
            long days = ChronoUnit.DAYS.between(today, d.getExpiryDate());
            DocumentResponse dto = documentService.enrichResponse(d, viewer, today);
            if (days < 0) {
                expiredList.add(dto);
            } else {
                if (days <= 7) expiring7++;
                if (days <= 30) expiring30++;
                if (days <= 60) expiring60++;
                if (days <= boundedWindow) {
                    expiringList.add(dto);
                }
            }
        }

        expiringList.sort(Comparator.comparing(DocumentResponse::expiryDate));
        expiredList.sort(Comparator.comparing(DocumentResponse::expiryDate));

        List<DocumentRequestResponse> overdueRequests = requestRepository.findByStatusIn(
            EnumSet.of(DocumentRequestStatus.PENDING, DocumentRequestStatus.SUBMITTED, DocumentRequestStatus.UNDER_REVIEW, DocumentRequestStatus.REJECTED)
        ).stream()
            .filter(r -> r.getDueDate().isBefore(today))
            .sorted(Comparator.comparing(DocumentRequest::getDueDate))
            .map(r -> mapper.toRequestResponse(r, today))
            .toList();

        return new ExpiryReportResponse(
            expiring7,
            expiring30,
            expiring60,
            expiredList.size(),
            overdueRequests.size(),
            expiringList,
            expiredList,
            overdueRequests
        );
    }

    public ComplianceReportResponse getComplianceReport(AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        LocalDate today = documentService.businessToday();
        Employee viewer = accessService.resolveCurrentEmployee(principal);

        List<DocumentCategory> requiredCategories =
            categoryRepository.findByCategoryTypeAndRequiredTrueAndActiveTrueOrderByNameAsc(CategoryType.EMPLOYEE);
        List<Employee> activeEmployees = employeeRepository.findAll().stream()
            .filter(e -> e.getEmploymentStatus() == EmploymentStatus.ACTIVE)
            .sorted(Comparator.comparing(Employee::getEmployeeCode))
            .toList();

        List<Document> activeEmployeeDocs = documentRepository.findAll().stream()
            .filter(d -> d.getOwnerEmployee() != null
                && d.getStatus() != DocumentStatus.ARCHIVED
                && d.getCategory().getCategoryType() == CategoryType.EMPLOYEE)
            .toList();

        Map<UUID, Map<UUID, DocumentStatus>> empCatStatus = new HashMap<>();
        List<DocumentResponse> pendingVerifications = new ArrayList<>();
        List<DocumentResponse> rejectedDocs = new ArrayList<>();

        for (Document doc : activeEmployeeDocs) {
            DocumentStatus effStatus = isEffectivelyExpired(doc, today) ? DocumentStatus.EXPIRED : doc.getStatus();
            empCatStatus
                .computeIfAbsent(doc.getOwnerEmployee().getId(), k -> new HashMap<>())
                .merge(doc.getCategory().getId(), effStatus, this::preferHigherComplianceStatus);

            if (effStatus == DocumentStatus.PENDING_VERIFICATION) {
                pendingVerifications.add(documentService.enrichResponse(doc, viewer, today));
            } else if (effStatus == DocumentStatus.REJECTED) {
                rejectedDocs.add(documentService.enrichResponse(doc, viewer, today));
            }
        }

        List<ComplianceReportResponse.EmployeeComplianceItem> employeeItems = new ArrayList<>();
        Map<String, DeptAgg> deptAggMap = new LinkedHashMap<>();
        long fullyCovered = 0L;

        for (Employee emp : activeEmployees) {
            Map<UUID, DocumentStatus> map = empCatStatus.getOrDefault(emp.getId(), Map.of());
            int verifiedCount = 0;
            List<String> missing = new ArrayList<>();
            for (DocumentCategory cat : requiredCategories) {
                if (map.get(cat.getId()) == DocumentStatus.VERIFIED) {
                    verifiedCount++;
                } else {
                    missing.add(cat.getName());
                }
            }
            boolean isComplete = requiredCategories.isEmpty() || verifiedCount == requiredCategories.size();
            if (isComplete) {
                fullyCovered++;
            }
            double pct = requiredCategories.isEmpty()
                ? 100.0
                : round2((verifiedCount * 100.0) / requiredCategories.size());

            String deptCode = emp.getDepartment() != null ? emp.getDepartment().getDepartmentCode() : "UNASSIGNED";
            String deptName = emp.getDepartment() != null ? emp.getDepartment().getDepartmentName() : "Unassigned";
            DeptAgg da = deptAggMap.computeIfAbsent(deptCode, k -> new DeptAgg(deptCode, deptName));
            da.empCount++;
            if (isComplete) {
                da.fullyCovered++;
            }

            employeeItems.add(new ComplianceReportResponse.EmployeeComplianceItem(
                emp.getId(),
                emp.getEmployeeCode(),
                (emp.getFirstName() + " " + emp.getLastName()).trim(),
                deptName,
                requiredCategories.size(),
                verifiedCount,
                pct,
                missing
            ));
        }

        List<ComplianceReportResponse.CategoryCoverageItem> categoryItems = new ArrayList<>();
        for (DocumentCategory cat : requiredCategories) {
            long ver = 0L;
            long pend = 0L;
            long miss = 0L;
            for (Employee emp : activeEmployees) {
                DocumentStatus s = empCatStatus.getOrDefault(emp.getId(), Map.of()).get(cat.getId());
                if (s == DocumentStatus.VERIFIED) ver++;
                else if (s == DocumentStatus.PENDING_VERIFICATION) pend++;
                else miss++;
            }
            double pct = activeEmployees.isEmpty() ? 100.0 : round2((ver * 100.0) / activeEmployees.size());
            categoryItems.add(new ComplianceReportResponse.CategoryCoverageItem(
                cat.getId(), cat.getCode(), cat.getName(), ver, pend, miss, pct
            ));
        }

        List<ComplianceReportResponse.DepartmentComplianceItem> deptItems = deptAggMap.values().stream()
            .map(d -> new ComplianceReportResponse.DepartmentComplianceItem(
                d.code,
                d.name,
                d.empCount,
                d.fullyCovered,
                d.empCount > 0 ? round2((d.fullyCovered * 100.0) / d.empCount) : 100.0
            ))
            .toList();

        double overallPct = activeEmployees.isEmpty() ? 100.0 : round2((fullyCovered * 100.0) / activeEmployees.size());

        return new ComplianceReportResponse(
            COMPLIANCE_DISCLAIMER,
            requiredCategories.size(),
            activeEmployees.size(),
            fullyCovered,
            overallPct,
            categoryItems,
            deptItems,
            employeeItems,
            pendingVerifications,
            rejectedDocs
        );
    }

    public List<AcknowledgmentReportItemResponse> getAcknowledgmentReport(AuthUserPrincipal principal) {
        accessService.requireHrOrSuperAdmin(principal);
        List<Employee> activeEmployees = employeeRepository.findAll().stream()
            .filter(e -> e.getEmploymentStatus() == EmploymentStatus.ACTIVE)
            .toList();

        List<Document> policyDocs = documentRepository.findByCategory_CategoryTypeAndPublishedTrueAndStatusNotOrderByPublishedAtDesc(
            CategoryType.COMPANY,
            DocumentStatus.ARCHIVED
        ).stream().filter(Document::isRequiresAcknowledgment).toList();

        List<AcknowledgmentReportItemResponse> rows = new ArrayList<>();
        for (Document doc : policyDocs) {
            int reqVerNum = doc.getAcknowledgmentVersionRequired() != null
                ? doc.getAcknowledgmentVersionRequired()
                : doc.getCurrentVersion();
            List<DocumentAcknowledgment> acks = acknowledgmentRepository.findByDocument_IdOrderByAcknowledgedAtDesc(doc.getId())
                .stream()
                .filter(a -> a.getDocumentVersion().getVersionNumber() == reqVerNum)
                .toList();

            long targetCount = activeEmployees.stream()
                .filter(e -> doc.getVisibility() == DocumentVisibility.COMPANY_WIDE
                    || (doc.getVisibility() == DocumentVisibility.AUTHORIZED_DEPARTMENT
                        && doc.getDepartment() != null
                        && e.getDepartment() != null
                        && doc.getDepartment().getId().equals(e.getDepartment().getId())))
                .count();
            long ackCount = acks.stream().map(a -> a.getEmployee().getId()).distinct().count();
            long pending = Math.max(0L, targetCount - ackCount);
            double pct = targetCount > 0 ? round2((ackCount * 100.0) / targetCount) : 100.0;

            rows.add(new AcknowledgmentReportItemResponse(
                doc.getId(),
                doc.getDocumentCode(),
                doc.getTitle(),
                doc.getCategory().getName(),
                doc.getCurrentVersion(),
                reqVerNum,
                doc.getPublishedAt(),
                targetCount,
                ackCount,
                pending,
                pct
            ));
        }
        return rows;
    }

    public byte[] exportComplianceCsv(AuthUserPrincipal principal) {
        ComplianceReportResponse report = getComplianceReport(principal);
        StringBuilder sb = new StringBuilder();
        sb.append("Employee Code,Employee Name,Department,Required Categories,Verified Categories,Completeness %,Missing Categories\n");
        for (ComplianceReportResponse.EmployeeComplianceItem item : report.employeeCompliance()) {
            sb.append(csvCell(item.employeeCode())).append(',')
                .append(csvCell(item.employeeName())).append(',')
                .append(csvCell(item.departmentName())).append(',')
                .append(item.requiredCategoriesTotal()).append(',')
                .append(item.verifiedCategoriesCount()).append(',')
                .append(item.completenessPercentage()).append(',')
                .append(csvCell(String.join("; ", item.missingCategories())))
                .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private long computePendingAcknowledgmentsForViewer(AuthUserPrincipal principal, Employee viewer) {
        if (viewer == null) {
            return 0L;
        }
        return documentService.listCompanyLibrary(null, null, false, principal).stream()
            .filter(d -> d.requiresAcknowledgment() && !d.acknowledgedByCurrentUser())
            .count();
    }

    private long countMissingRequiredEmployeeDocumentSlots(List<Document> activeDocs) {
        List<DocumentCategory> requiredCats =
            categoryRepository.findByCategoryTypeAndRequiredTrueAndActiveTrueOrderByNameAsc(CategoryType.EMPLOYEE);
        if (requiredCats.isEmpty()) {
            return 0L;
        }
        LocalDate today = documentService.businessToday();
        Map<UUID, Set<UUID>> verifiedByEmp = new HashMap<>();
        for (Document doc : activeDocs) {
            if (doc.getOwnerEmployee() != null
                && doc.getStatus() == DocumentStatus.VERIFIED
                && !isEffectivelyExpired(doc, today)) {
                verifiedByEmp
                    .computeIfAbsent(doc.getOwnerEmployee().getId(), k -> new HashSet<>())
                    .add(doc.getCategory().getId());
            }
        }
        long missing = 0L;
        for (Employee emp : employeeRepository.findAll()) {
            if (emp.getEmploymentStatus() != EmploymentStatus.ACTIVE) {
                continue;
            }
            Set<UUID> have = verifiedByEmp.getOrDefault(emp.getId(), Set.of());
            for (DocumentCategory cat : requiredCats) {
                if (!have.contains(cat.getId())) {
                    missing++;
                }
            }
        }
        return missing;
    }

    private boolean isEffectivelyExpired(Document d, LocalDate today) {
        return d.getStatus() == DocumentStatus.EXPIRED
            || (d.getExpiryDate() != null && d.getStatus() != DocumentStatus.ARCHIVED && d.getExpiryDate().isBefore(today));
    }

    private DocumentStatus preferHigherComplianceStatus(DocumentStatus a, DocumentStatus b) {
        if (a == DocumentStatus.VERIFIED || b == DocumentStatus.VERIFIED) return DocumentStatus.VERIFIED;
        if (a == DocumentStatus.PENDING_VERIFICATION || b == DocumentStatus.PENDING_VERIFICATION) return DocumentStatus.PENDING_VERIFICATION;
        return a != null ? a : b;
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
        final String code;
        final String name;
        long empCount;
        long fullyCovered;

        DeptAgg(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }
}
