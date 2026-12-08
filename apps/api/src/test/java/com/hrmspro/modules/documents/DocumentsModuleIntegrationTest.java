package com.hrmspro.modules.documents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmspro.modules.attendance.config.AttendanceClockConfig;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.auth.service.TokenHashService;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.documents.config.DocumentsProperties;
import com.hrmspro.modules.documents.controller.DocumentCategoryController;
import com.hrmspro.modules.documents.controller.DocumentController;
import com.hrmspro.modules.documents.controller.DocumentRequestController;
import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.domain.DocumentAcknowledgment;
import com.hrmspro.modules.documents.domain.DocumentAuditLog;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.modules.documents.domain.DocumentReminderLog;
import com.hrmspro.modules.documents.domain.DocumentRequest;
import com.hrmspro.modules.documents.domain.DocumentRequestStatus;
import com.hrmspro.modules.documents.domain.DocumentStatus;
import com.hrmspro.modules.documents.domain.DocumentVersion;
import com.hrmspro.modules.documents.repository.DocumentAcknowledgmentRepository;
import com.hrmspro.modules.documents.repository.DocumentAuditLogRepository;
import com.hrmspro.modules.documents.repository.DocumentCategoryRepository;
import com.hrmspro.modules.documents.repository.DocumentReminderLogRepository;
import com.hrmspro.modules.documents.repository.DocumentRepository;
import com.hrmspro.modules.documents.repository.DocumentRequestRepository;
import com.hrmspro.modules.documents.repository.DocumentVersionRepository;
import com.hrmspro.modules.documents.service.DocumentAccessService;
import com.hrmspro.modules.documents.service.DocumentCategoryService;
import com.hrmspro.modules.documents.service.DocumentExpirySchedulerService;
import com.hrmspro.modules.documents.service.DocumentMapper;
import com.hrmspro.modules.documents.service.DocumentReportService;
import com.hrmspro.modules.documents.service.DocumentRequestService;
import com.hrmspro.modules.documents.service.DocumentService;
import com.hrmspro.modules.documents.service.DocumentStorageService;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.payroll.domain.Payslip;
import com.hrmspro.modules.payroll.domain.PayslipStatus;
import com.hrmspro.modules.payroll.repository.PayslipRepository;
import com.hrmspro.modules.recruitment.domain.Candidate;
import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.JobOffer;
import com.hrmspro.modules.recruitment.domain.OfferStatus;
import com.hrmspro.modules.recruitment.repository.JobApplicationRepository;
import com.hrmspro.modules.recruitment.repository.JobOfferRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.DocumentLifecycleEvent;
import com.hrmspro.shared.security.CustomUserDetailsService;
import com.hrmspro.shared.security.JwtService;
import com.hrmspro.shared.security.RestAccessDeniedHandler;
import com.hrmspro.shared.security.RestAuthenticationEntryPoint;
import com.hrmspro.shared.security.SecurityConfig;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = {
    DocumentCategoryController.class,
    DocumentController.class,
    DocumentRequestController.class
})
@ActiveProfiles("test")
@EnableConfigurationProperties({DocumentsProperties.class})
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    AttendanceClockConfig.class,
    DocumentStorageService.class,
    DocumentAccessService.class,
    DocumentMapper.class,
    DocumentCategoryService.class,
    DocumentService.class,
    DocumentRequestService.class,
    DocumentExpirySchedulerService.class,
    DocumentReportService.class,
    DocumentsModuleIntegrationTest.EventCollector.class,
    RefreshTokenService.class,
    TokenHashService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class DocumentsModuleIntegrationTest {

    @TestConfiguration
    static class EventCollector {
        static final List<DocumentLifecycleEvent> EVENTS = new CopyOnWriteArrayList<>();

        @EventListener
        void onEvent(DocumentLifecycleEvent event) {
            EVENTS.add(event);
        }
    }

    @TempDir
    static Path tempDocDir;

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;
    @Autowired private DocumentsProperties documentsProperties;
    @Autowired private DocumentExpirySchedulerService schedulerService;

    @MockBean private DocumentCategoryRepository categoryRepository;
    @MockBean private DocumentRepository documentRepository;
    @MockBean private DocumentVersionRepository versionRepository;
    @MockBean private DocumentRequestRepository requestRepository;
    @MockBean private DocumentAcknowledgmentRepository acknowledgmentRepository;
    @MockBean private DocumentAuditLogRepository auditLogRepository;
    @MockBean private DocumentReminderLogRepository reminderLogRepository;
    @MockBean private EmployeeRepository employeeRepository;
    @MockBean private DepartmentRepository departmentRepository;
    @MockBean private UserRepository userRepository;
    @MockBean private JobApplicationRepository jobApplicationRepository;
    @MockBean private JobOfferRepository jobOfferRepository;
    @MockBean private PayslipRepository payslipRepository;
    @MockBean private RefreshTokenRepository refreshTokenRepository;
    @MockBean private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, User> users = new ConcurrentHashMap<>();
    private final Map<UUID, Department> departments = new ConcurrentHashMap<>();
    private final Map<UUID, Employee> employees = new ConcurrentHashMap<>();
    private final Map<UUID, DocumentCategory> categories = new ConcurrentHashMap<>();
    private final Map<UUID, Document> documents = new ConcurrentHashMap<>();
    private final List<DocumentVersion> versions = new CopyOnWriteArrayList<>();
    private final Map<UUID, DocumentRequest> requests = new ConcurrentHashMap<>();
    private final List<DocumentAcknowledgment> acks = new CopyOnWriteArrayList<>();
    private final List<DocumentAuditLog> audits = new CopyOnWriteArrayList<>();
    private final List<DocumentReminderLog> reminders = new CopyOnWriteArrayList<>();

    private User hrAdmin;
    private User managerUser;
    private User emp1User;
    private User emp2User;
    private Department engDept;
    private Department finDept;
    private Employee emp1;
    private Employee emp2;
    private Employee managerEmp;

    private String hrToken;
    private String managerToken;
    private String emp1Token;
    private String emp2Token;

    @BeforeEach
    void setUp() {
        EventCollector.EVENTS.clear();
        users.clear();
        departments.clear();
        employees.clear();
        categories.clear();
        documents.clear();
        versions.clear();
        requests.clear();
        acks.clear();
        audits.clear();
        reminders.clear();

        documentsProperties.setStorageDir(tempDocDir.toString());

        hrAdmin = makeUser("hradmin@hrmspro.com", Role.HR_ADMIN, "Kabir", "Mehta", "People Operations");
        managerUser = makeUser("manager@hrmspro.com", Role.SENIOR_MANAGER, "Ananya", "Rao", "Engineering");
        emp1User = makeUser("employee@hrmspro.com", Role.EMPLOYEE, "Dev", "Khanna", "Engineering");
        emp2User = makeUser("finemp@hrmspro.com", Role.EMPLOYEE, "Neha", "Verma", "Finance");

        engDept = makeDept("ENG", "Engineering");
        finDept = makeDept("FIN", "Finance");

        managerEmp = makeEmployee("EMP-0003", managerUser, engDept);
        emp1 = makeEmployee("EMP-0004", emp1User, engDept);
        emp2 = makeEmployee("EMP-0005", emp2User, finDept);

        hrToken = jwtService.generateAccessToken(hrAdmin);
        managerToken = jwtService.generateAccessToken(managerUser);
        emp1Token = jwtService.generateAccessToken(emp1User);
        emp2Token = jwtService.generateAccessToken(emp2User);

        wireRepositories();
    }

    @Test
    void enforcesAuthRbacAndCrossEmployeeAndManagerConfidentiality() throws Exception {
        // 401 when unauthenticated
        mockMvc.perform(get("/api/v1/documents/my"))
            .andExpect(status().isUnauthorized());

        // Employee forbidden from creating categories or viewing global directory
        mockMvc.perform(post("/api/v1/document-categories")
                .header("Authorization", "Bearer " + emp1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Custom","code":"CUST","categoryType":"EMPLOYEE","required":false,"requiresVerification":true,"requiresExpiryDate":false,"allowedFileTypes":"PDF","maximumFileSize":5242880,"active":true,"sensitive":false}
                    """))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/documents").header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isForbidden());

        // HR creates sensitive Employee Identity category
        MvcResult catRes = mockMvc.perform(post("/api/v1/document-categories")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Passport","code":"EMP_PASSPORT","description":"Sensitive ID","categoryType":"EMPLOYEE","required":true,"requiresVerification":true,"requiresExpiryDate":true,"allowedFileTypes":"PDF,JPEG","maximumFileSize":5242880,"active":true,"sensitive":true}
                    """))
            .andExpect(status().isCreated())
            .andReturn();
        UUID passportCatId = UUID.fromString(objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asText());

        // Prevent setting sensitive employee document to COMPANY_WIDE
        MockMultipartFile validPdf = new MockMultipartFile("file", "passport.pdf", "application/pdf", "%PDF-1.7\nPassport".getBytes(StandardCharsets.US_ASCII));
        mockMvc.perform(multipart("/api/v1/documents")
                .file(validPdf)
                .param("employeeId", emp1.getId().toString())
                .param("categoryId", passportCatId.toString())
                .param("title", "Dev Passport")
                .param("expiryDate", LocalDate.now().plusDays(10).toString())
                .param("visibility", "COMPANY_WIDE")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isBadRequest());

        // Valid upload by HR for EMP-0004 (Dev)
        MvcResult docRes = mockMvc.perform(multipart("/api/v1/documents")
                .file(validPdf)
                .param("employeeId", emp1.getId().toString())
                .param("categoryId", passportCatId.toString())
                .param("title", "Dev Passport")
                .param("expiryDate", LocalDate.now().plusDays(10).toString())
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING_VERIFICATION"))
            .andExpect(jsonPath("$.internalStorageKey").doesNotExist())
            .andReturn();
        UUID docId = UUID.fromString(objectMapper.readTree(docRes.getResponse().getContentAsString()).get("id").asText());

        // EMP-0005 (cross-employee) cannot view or download EMP-0004's document -> 403
        mockMvc.perform(get("/api/v1/documents/" + docId).header("Authorization", "Bearer " + emp2Token))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/documents/" + docId + "/download").header("Authorization", "Bearer " + emp2Token))
            .andExpect(status().isForbidden());

        // SENIOR_MANAGER cannot access employee sensitive document or verify -> 403
        mockMvc.perform(get("/api/v1/documents/" + docId).header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/documents/" + docId + "/verify")
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());

        // EMP-0004 (owner) CAN view own document & download safely, CANNOT view audit logs or verify
        mockMvc.perform(get("/api/v1/documents/" + docId).header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.document.title").value("Dev Passport"));
        mockMvc.perform(get("/api/v1/documents/" + docId + "/audit").header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/documents/" + docId + "/download").header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andExpect(content().bytes("%PDF-1.7\nPassport".getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    void executesFullRequestRejectionVersioningVerificationArchiveRestoreAndExpiryWorkflow() throws Exception {
        DocumentCategory reqCat = makeCat("EMP_JOIN", "Joining Pack", CategoryType.EMPLOYEE, true, true, false, false);

        // HR creates document request for Dev (EMP-0004)
        MvcResult reqRes = mockMvc.perform(post("/api/v1/document-requests")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"employeeId":"%s","documentCategoryId":"%s","title":"Signed Joining Form","instructions":"Upload signed PDF","dueDate":"%s"}
                    """.formatted(emp1.getId(), reqCat.getId(), LocalDate.now().plusDays(5))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andReturn();
        UUID reqId = UUID.fromString(objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("id").asText());

        // Employee submits v1 for request -> status moves to UNDER_REVIEW (not COMPLETED yet because requiresVerification=true)
        MockMultipartFile v1File = new MockMultipartFile("file", "join_v1.pdf", "application/pdf", "%PDF-1.7\nV1".getBytes(StandardCharsets.US_ASCII));
        MvcResult subRes = mockMvc.perform(multipart("/api/v1/document-requests/" + reqId + "/submit")
                .file(v1File)
                .param("expiryDate", LocalDate.now().plusDays(5).toString())
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UNDER_REVIEW"))
            .andReturn();
        UUID docId = UUID.fromString(objectMapper.readTree(subRes.getResponse().getContentAsString()).get("submittedDocumentId").asText());

        // Mandatory rejection reason check
        mockMvc.perform(post("/api/v1/documents/" + docId + "/reject")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"\"}"))
            .andExpect(status().isBadRequest());

        // HR rejects v1 with reason -> document REJECTED and request becomes REJECTED
        mockMvc.perform(post("/api/v1/documents/" + docId + "/reject")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Missing signature on page 2\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REJECTED"));
        assertThat(requests.get(reqId).getStatus()).isEqualTo(DocumentRequestStatus.REJECTED);

        // Employee submits replacement v2 via request resubmit -> historical v1 remains intact & verification resets
        MockMultipartFile v2File = new MockMultipartFile("file", "join_v2.pdf", "application/pdf", "%PDF-1.7\nV2-SIGNED".getBytes(StandardCharsets.US_ASCII));
        mockMvc.perform(multipart("/api/v1/document-requests/" + reqId + "/submit")
                .file(v2File)
                .param("changeReason", "Added signature on page 2")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

        MvcResult verListRes = mockMvc.perform(get("/api/v1/documents/" + docId + "/versions")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andReturn();
        JsonNode verArr = objectMapper.readTree(verListRes.getResponse().getContentAsString());
        UUID v1Id = UUID.fromString(verArr.get(1).get("id").asText());

        // Historical v1 still downloadable with exact original bytes
        mockMvc.perform(get("/api/v1/documents/" + docId + "/versions/" + v1Id + "/download")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(content().bytes("%PDF-1.7\nV1".getBytes(StandardCharsets.US_ASCII)));

        // HR verifies v2 -> request transactionally completes + duplicate verify rejected
        mockMvc.perform(post("/api/v1/documents/" + docId + "/verify")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Signature verified\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("VERIFIED"))
            .andExpect(jsonPath("$.verifiedVersionNumber").value(2));

        assertThat(requests.get(reqId).getStatus()).isEqualTo(DocumentRequestStatus.COMPLETED);

        mockMvc.perform(post("/api/v1/documents/" + docId + "/verify")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isConflict());

        // Archive & Restore preserves state
        mockMvc.perform(post("/api/v1/documents/" + docId + "/archive")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Testing archive\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ARCHIVED"));
        mockMvc.perform(post("/api/v1/documents/" + docId + "/restore")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Restoring\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("VERIFIED"));

        // Run Expiry Scheduler on future date (+2 days -> within 7d window -> reminder sent once, not duplicated!)
        int beforeEvents = EventCollector.EVENTS.size();
        var run1 = schedulerService.processRemindersAndExpirations(LocalDate.now().plusDays(2));
        var run2 = schedulerService.processRemindersAndExpirations(LocalDate.now().plusDays(2));
        assertThat(run1.expiryRemindersDispatched()).isEqualTo(1);
        assertThat(run2.expiryRemindersDispatched()).isZero();
        assertThat(EventCollector.EVENTS.size()).isGreaterThan(beforeEvents);

        // Run Scheduler past expiry date (+10 days -> marks EXPIRED while preserving lastVerificationStatus=VERIFIED!)
        var runExpired = schedulerService.processRemindersAndExpirations(LocalDate.now().plusDays(10));
        assertThat(runExpired.markedExpiredCount()).isEqualTo(1);
        assertThat(documents.get(docId).getStatus()).isEqualTo(DocumentStatus.EXPIRED);
        assertThat(documents.get(docId).getLastVerificationStatus()).isEqualTo(DocumentStatus.VERIFIED);
        assertThat(documents.get(docId).getVerifiedVersionNumber()).isEqualTo(2);

        // Audit log contains full trail
        mockMvc.perform(get("/api/v1/documents/" + docId + "/audit").header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    void supportsCompanyPolicyDeptVisibilityAcknowledgmentsComplianceReportsCsvAndCrossModuleRefs() throws Exception {
        DocumentCategory compCat = makeCat("COMP_SEC", "IT Policy", CategoryType.COMPANY, false, false, false, false);
        makeCat("EMP_REQ", "Onboarding Form", CategoryType.EMPLOYEE, true, true, false, false);

        // Upload Engineering-scoped policy draft, then publish
        MockMultipartFile policyPdf = new MockMultipartFile("file", "eng_sec.pdf", "application/pdf", "%PDF-1.7\nEngSecurity".getBytes(StandardCharsets.US_ASCII));
        MvcResult compRes = mockMvc.perform(multipart("/api/v1/documents/company")
                .file(policyPdf)
                .param("categoryId", compCat.getId().toString())
                .param("title", "=FormulaTitle Engineering Handbook")
                .param("visibility", "AUTHORIZED_DEPARTMENT")
                .param("departmentId", engDept.getId().toString())
                .param("requiresAcknowledgment", "true")
                .param("publishImmediately", "false")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.published").value(false))
            .andReturn();
        UUID policyId = UUID.fromString(objectMapper.readTree(compRes.getResponse().getContentAsString()).get("id").asText());

        // Draft not visible to Engineering employee before publish
        mockMvc.perform(get("/api/v1/documents/company").header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));

        // Publish -> visible to Engineering employee & Manager, invisible to Finance employee (EMP-0005)
        mockMvc.perform(post("/api/v1/documents/" + policyId + "/publish")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"requireNewAcknowledgment\":true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.published").value(true));

        mockMvc.perform(get("/api/v1/documents/company").header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/v1/documents/company").header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/v1/documents/company").header("Authorization", "Bearer " + emp2Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));

        // Policy acknowledgment + duplicate rejection (409)
        mockMvc.perform(post("/api/v1/documents/" + policyId + "/acknowledge")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.versionNumber").value(1));

        mockMvc.perform(post("/api/v1/documents/" + policyId + "/acknowledge")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isConflict());

        // Upload policy v2 requiring fresh acknowledgment -> employee can acknowledge v2!
        MockMultipartFile v2Policy = new MockMultipartFile("file", "eng_sec_v2.pdf", "application/pdf", "%PDF-1.7\nEngSecurityV2".getBytes(StandardCharsets.US_ASCII));
        mockMvc.perform(multipart("/api/v1/documents/" + policyId + "/versions")
                .file(v2Policy)
                .param("changeReason", "Updated SLA terms")
                .param("requireNewAcknowledgment", "true")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.versionNumber").value(2));

        mockMvc.perform(post("/api/v1/documents/" + policyId + "/acknowledge")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.versionNumber").value(2));

        // Acknowledgments report + Compliance report + CSV export
        mockMvc.perform(get("/api/v1/documents/reports/acknowledgments").header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].acknowledgedCount").value(1));

        mockMvc.perform(get("/api/v1/documents/reports/compliance").header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.requiredCategoryCount").value(1))
            .andExpect(jsonPath("$.totalEvaluatedEmployees").value(3));

        mockMvc.perform(get("/api/v1/documents/reports/compliance/export-csv").header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        // Recruitment + Payroll cross-module integration on Employee Overview
        Candidate cand = new Candidate();
        setId(cand, UUID.randomUUID());
        cand.setCandidateCode("CAN-0010");
        cand.setResumeOriginalFilename("dev_cv.pdf");
        cand.setResumeStorageKey("resume-uuid.pdf");

        JobApplication app = new JobApplication();
        setId(app, UUID.randomUUID());
        app.setCandidate(cand);
        app.setHiredEmployee(emp1);
        app.setApplicationDate(LocalDate.of(2026, 2, 1));

        JobOffer offer = new JobOffer();
        setId(offer, UUID.randomUUID());
        offer.setOfferNumber("OFR-2026-0099");
        offer.setDesignation("Software Engineer");
        offer.setStatus(OfferStatus.ACCEPTED);
        offer.setProposedJoiningDate(LocalDate.of(2026, 3, 1));

        Payslip ps = new Payslip();
        setId(ps, UUID.randomUUID());
        ps.setPayslipNumber("PS-2026-03-0004");
        ps.setPayrollMonth(3);
        ps.setPayrollYear(2026);
        ps.setStatus(PayslipStatus.PUBLISHED);
        ps.setPublishedAt(OffsetDateTime.now());

        when(jobApplicationRepository.findAll(any(Specification.class))).thenReturn(List.of(app));
        when(jobOfferRepository.findByJobApplication_IdOrderByRevisionNumberDesc(app.getId())).thenReturn(List.of(offer));
        when(payslipRepository.findByEmployee_IdAndStatusOrderByPayrollYearDescPayrollMonthDesc(any(), any(), any()))
            .thenReturn(new PageImpl<>(List.of(ps)));

        mockMvc.perform(get("/api/v1/documents/employee/" + emp1.getId()).header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.recruitmentDocuments", hasSize(2)))
            .andExpect(jsonPath("$.payrollDocuments", hasSize(1)));

        // Cross-employee cannot view Dev's employee overview -> 403
        mockMvc.perform(get("/api/v1/documents/employee/" + emp1.getId()).header("Authorization", "Bearer " + emp2Token))
            .andExpect(status().isForbidden());
    }

    private User makeUser(String email, Role role, String first, String last, String deptName) {
        User u = new User();
        setId(u, UUID.randomUUID());
        u.setEmail(email);
        u.setFirstName(first);
        u.setLastName(last);
        u.setRole(role);
        u.setDepartment(deptName);
        u.setStatus(AccountStatus.ACTIVE);
        u.setPasswordHash("hashed");
        users.put(u.getId(), u);
        return u;
    }

    private Department makeDept(String code, String name) {
        Department d = new Department();
        setId(d, UUID.randomUUID());
        d.setDepartmentCode(code);
        d.setDepartmentName(name);
        d.setStatus(DepartmentStatus.ACTIVE);
        departments.put(d.getId(), d);
        return d;
    }

    private Employee makeEmployee(String code, User u, Department dept) {
        Employee e = new Employee();
        setId(e, UUID.randomUUID());
        e.setEmployeeCode(code);
        e.setFirstName(u.getFirstName());
        e.setLastName(u.getLastName());
        e.setEmail(u.getEmail());
        e.setUser(u);
        e.setDepartment(dept);
        e.setEmploymentStatus(EmploymentStatus.ACTIVE);
        employees.put(e.getId(), e);
        return e;
    }

    private DocumentCategory makeCat(String code, String name, CategoryType type, boolean req, boolean verify, boolean exp, boolean sens) {
        DocumentCategory c = new DocumentCategory();
        setId(c, UUID.randomUUID());
        c.setCode(code);
        c.setName(name);
        c.setCategoryType(type);
        c.setRequired(req);
        c.setRequiresVerification(verify);
        c.setRequiresExpiryDate(exp);
        c.setAllowedFileTypes("PDF,DOCX,XLSX,JPEG,PNG");
        c.setMaximumFileSize(10L * 1024L * 1024L);
        c.setActive(true);
        c.setSensitive(sens);
        categories.put(c.getId(), c);
        return c;
    }

    @SuppressWarnings("unchecked")
    private void wireRepositories() {
        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String em = inv.getArgument(0);
            return users.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(em)).findFirst();
        });
        when(userRepository.findById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(users.get(inv.getArgument(0))));
        when(userRepository.findByRoleInAndStatus(anyCollection(), any())).thenAnswer(inv -> {
            Collection<Role> roles = inv.getArgument(0);
            return users.values().stream().filter(u -> roles.contains(u.getRole())).toList();
        });

        when(departmentRepository.findById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(departments.get(inv.getArgument(0))));
        when(employeeRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(employees.get(inv.getArgument(0))));
        when(employeeRepository.findWithDetailsByUser_Id(any(UUID.class))).thenAnswer(inv -> {
            UUID uid = inv.getArgument(0);
            return employees.values().stream().filter(e -> e.getUser() != null && e.getUser().getId().equals(uid)).findFirst();
        });
        when(employeeRepository.findAll()).thenAnswer(inv -> new ArrayList<>(employees.values()));

        when(categoryRepository.save(any(DocumentCategory.class))).thenAnswer(inv -> {
            DocumentCategory c = inv.getArgument(0);
            if (c.getId() == null) setId(c, UUID.randomUUID());
            categories.put(c.getId(), c);
            return c;
        });
        when(categoryRepository.findById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(categories.get(inv.getArgument(0))));
        when(categoryRepository.existsByCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            String code = inv.getArgument(0);
            return categories.values().stream().anyMatch(c -> c.getCode().equalsIgnoreCase(code));
        });
        when(categoryRepository.findAllByOrderByCategoryTypeAscNameAsc()).thenAnswer(inv -> new ArrayList<>(categories.values()));
        when(categoryRepository.findByActiveTrueOrderByCategoryTypeAscNameAsc()).thenAnswer(inv ->
            categories.values().stream().filter(DocumentCategory::isActive).toList());
        when(categoryRepository.findByCategoryTypeAndActiveTrueOrderByNameAsc(any())).thenAnswer(inv -> {
            CategoryType t = inv.getArgument(0);
            return categories.values().stream().filter(c -> c.isActive() && c.getCategoryType() == t).toList();
        });
        when(categoryRepository.findByCategoryTypeAndRequiredTrueAndActiveTrueOrderByNameAsc(any())).thenAnswer(inv -> {
            CategoryType t = inv.getArgument(0);
            return categories.values().stream().filter(c -> c.isActive() && c.isRequired() && c.getCategoryType() == t).toList();
        });

        when(documentRepository.save(any(Document.class))).thenAnswer(inv -> {
            Document d = inv.getArgument(0);
            if (d.getId() == null) setId(d, UUID.randomUUID());
            setTimestamps(d);
            documents.put(d.getId(), d);
            return d;
        });
        when(documentRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(documents.get(inv.getArgument(0))));
        when(documentRepository.findLockedById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(documents.get(inv.getArgument(0))));
        when(documentRepository.existsById(any(UUID.class))).thenAnswer(inv -> documents.containsKey(inv.getArgument(0)));
        when(documentRepository.existsByDocumentCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            String code = inv.getArgument(0);
            return documents.values().stream().anyMatch(d -> d.getDocumentCode().equalsIgnoreCase(code));
        });
        when(documentRepository.findAll()).thenAnswer(inv -> new ArrayList<>(documents.values()));
        when(documentRepository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(inv ->
            new PageImpl<>(new ArrayList<>(documents.values()), inv.getArgument(1), documents.size()));
        when(documentRepository.findAll(any(Specification.class), any(Sort.class))).thenAnswer(inv ->
            new ArrayList<>(documents.values().stream()
                .filter(d -> d.getCategory().getCategoryType() == CategoryType.COMPANY)
                .toList()));
        when(documentRepository.findByOwnerEmployee_IdAndStatusNotOrderByUpdatedAtDesc(any(), any())).thenAnswer(inv -> {
            UUID empId = inv.getArgument(0);
            DocumentStatus excluded = inv.getArgument(1);
            return documents.values().stream()
                .filter(d -> d.getOwnerEmployee() != null && d.getOwnerEmployee().getId().equals(empId) && d.getStatus() != excluded)
                .toList();
        });
        when(documentRepository.findByCategory_CategoryTypeAndPublishedTrueAndStatusNotOrderByPublishedAtDesc(any(), any())).thenAnswer(inv -> {
            CategoryType ct = inv.getArgument(0);
            DocumentStatus excluded = inv.getArgument(1);
            return documents.values().stream()
                .filter(d -> d.getCategory().getCategoryType() == ct && d.isPublished() && d.getStatus() != excluded)
                .toList();
        });
        when(documentRepository.findByExpiryDateIsNotNullAndStatusNotIn(anyCollection())).thenAnswer(inv -> {
            Collection<DocumentStatus> ex = inv.getArgument(0);
            return documents.values().stream()
                .filter(d -> d.getExpiryDate() != null && !ex.contains(d.getStatus()))
                .toList();
        });

        when(versionRepository.save(any(DocumentVersion.class))).thenAnswer(inv -> {
            DocumentVersion v = inv.getArgument(0);
            if (v.getId() == null) setId(v, UUID.randomUUID());
            versions.removeIf(x -> x.getId().equals(v.getId()));
            versions.add(v);
            return v;
        });
        when(versionRepository.findByDocument_IdOrderByVersionNumberDesc(any(UUID.class))).thenAnswer(inv -> {
            UUID docId = inv.getArgument(0);
            return versions.stream()
                .filter(v -> v.getDocument().getId().equals(docId))
                .sorted(Comparator.comparingInt(DocumentVersion::getVersionNumber).reversed())
                .toList();
        });
        when(versionRepository.findByDocument_IdAndVersionNumber(any(UUID.class), any(Integer.class))).thenAnswer(inv -> {
            UUID docId = inv.getArgument(0);
            int vn = inv.getArgument(1);
            return versions.stream().filter(v -> v.getDocument().getId().equals(docId) && v.getVersionNumber() == vn).findFirst();
        });
        when(versionRepository.findWithDetailsByIdAndDocument_Id(any(UUID.class), any(UUID.class))).thenAnswer(inv -> {
            UUID vid = inv.getArgument(0);
            UUID docId = inv.getArgument(1);
            return versions.stream().filter(v -> v.getId().equals(vid) && v.getDocument().getId().equals(docId)).findFirst();
        });

        when(requestRepository.save(any(DocumentRequest.class))).thenAnswer(inv -> {
            DocumentRequest r = inv.getArgument(0);
            if (r.getId() == null) setId(r, UUID.randomUUID());
            setTimestamps(r);
            requests.put(r.getId(), r);
            return r;
        });
        when(requestRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(requests.get(inv.getArgument(0))));
        when(requestRepository.findBySubmittedDocument_Id(any(UUID.class))).thenAnswer(inv -> {
            UUID docId = inv.getArgument(0);
            return requests.values().stream()
                .filter(r -> r.getSubmittedDocument() != null && r.getSubmittedDocument().getId().equals(docId))
                .toList();
        });
        when(requestRepository.findByStatusIn(anyCollection())).thenAnswer(inv -> {
            Collection<DocumentRequestStatus> st = inv.getArgument(0);
            return requests.values().stream().filter(r -> st.contains(r.getStatus())).toList();
        });
        when(requestRepository.existsByRequestCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            String code = inv.getArgument(0);
            return requests.values().stream().anyMatch(r -> r.getRequestCode().equalsIgnoreCase(code));
        });

        when(acknowledgmentRepository.saveAndFlush(any(DocumentAcknowledgment.class))).thenAnswer(inv -> {
            DocumentAcknowledgment a = inv.getArgument(0);
            if (a.getId() == null) setId(a, UUID.randomUUID());
            acks.add(a);
            return a;
        });
        when(acknowledgmentRepository.existsByDocument_IdAndDocumentVersion_IdAndEmployee_Id(any(), any(), any())).thenAnswer(inv -> {
            UUID dId = inv.getArgument(0);
            UUID vId = inv.getArgument(1);
            UUID eId = inv.getArgument(2);
            return acks.stream().anyMatch(a ->
                a.getDocument().getId().equals(dId)
                    && a.getDocumentVersion().getId().equals(vId)
                    && a.getEmployee().getId().equals(eId));
        });
        when(acknowledgmentRepository.findByDocument_IdOrderByAcknowledgedAtDesc(any(UUID.class))).thenAnswer(inv -> {
            UUID dId = inv.getArgument(0);
            return acks.stream().filter(a -> a.getDocument().getId().equals(dId)).toList();
        });
        when(acknowledgmentRepository.findByDocument_IdAndDocumentVersion_IdOrderByAcknowledgedAtDesc(any(), any())).thenAnswer(inv -> {
            UUID dId = inv.getArgument(0);
            UUID vId = inv.getArgument(1);
            return acks.stream().filter(a -> a.getDocument().getId().equals(dId) && a.getDocumentVersion().getId().equals(vId)).toList();
        });

        when(auditLogRepository.save(any(DocumentAuditLog.class))).thenAnswer(inv -> {
            DocumentAuditLog log = inv.getArgument(0);
            if (log.getId() == null) setId(log, UUID.randomUUID());
            audits.add(log);
            return log;
        });
        when(auditLogRepository.findByDocument_IdOrderByPerformedAtDesc(any(UUID.class))).thenAnswer(inv -> {
            UUID dId = inv.getArgument(0);
            return audits.stream().filter(a -> a.getDocument().getId().equals(dId)).toList();
        });

        when(reminderLogRepository.existsByReferenceTypeAndReferenceIdAndReminderKindAndTargetDate(anyString(), any(), anyString(), any()))
            .thenAnswer(inv -> reminders.stream().anyMatch(r ->
                r.getReferenceType().equals(inv.getArgument(0))
                    && r.getReferenceId().equals(inv.getArgument(1))
                    && r.getReminderKind().equals(inv.getArgument(2))
                    && r.getTargetDate().equals(inv.getArgument(3))));
        when(reminderLogRepository.saveAndFlush(any(DocumentReminderLog.class))).thenAnswer(inv -> {
            DocumentReminderLog r = inv.getArgument(0);
            if (r.getId() == null) setId(r, UUID.randomUUID());
            reminders.add(r);
            return r;
        });
    }

    private static void setId(Object entity, UUID id) {
        try {
            Field f = entity.getClass().getDeclaredField("id");
            f.setAccessible(true);
            f.set(entity, id);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private static void setTimestamps(Object obj) {
        try {
            OffsetDateTime now = OffsetDateTime.now();
            Field c = obj.getClass().getDeclaredField("createdAt");
            c.setAccessible(true);
            if (c.get(obj) == null) c.set(obj, now);
            Field u = obj.getClass().getDeclaredField("updatedAt");
            u.setAccessible(true);
            u.set(obj, now);
        } catch (Exception ignored) {
        }
    }
}
