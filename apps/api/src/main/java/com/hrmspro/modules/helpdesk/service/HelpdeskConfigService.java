package com.hrmspro.modules.helpdesk.service;

import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.helpdesk.domain.SLAPolicy;
import com.hrmspro.modules.helpdesk.domain.SupportGroup;
import com.hrmspro.modules.helpdesk.domain.TicketCategory;
import com.hrmspro.modules.helpdesk.dto.SlaPolicyRequest;
import com.hrmspro.modules.helpdesk.dto.SlaPolicyResponse;
import com.hrmspro.modules.helpdesk.dto.SupportGroupRequest;
import com.hrmspro.modules.helpdesk.dto.SupportGroupResponse;
import com.hrmspro.modules.helpdesk.dto.TicketCategoryRequest;
import com.hrmspro.modules.helpdesk.dto.TicketCategoryResponse;
import com.hrmspro.modules.helpdesk.repository.SLAPolicyRepository;
import com.hrmspro.modules.helpdesk.repository.SupportGroupRepository;
import com.hrmspro.modules.helpdesk.repository.TicketCategoryRepository;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class HelpdeskConfigService {

    private final TicketCategoryRepository categoryRepository;
    private final SupportGroupRepository groupRepository;
    private final SLAPolicyRepository slaPolicyRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final HelpdeskAccessService accessService;
    private final HelpdeskMapper mapper;

    public HelpdeskConfigService(
        TicketCategoryRepository categoryRepository,
        SupportGroupRepository groupRepository,
        SLAPolicyRepository slaPolicyRepository,
        DepartmentRepository departmentRepository,
        EmployeeRepository employeeRepository,
        HelpdeskAccessService accessService,
        HelpdeskMapper mapper
    ) {
        this.categoryRepository = categoryRepository;
        this.groupRepository = groupRepository;
        this.slaPolicyRepository = slaPolicyRepository;
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.accessService = accessService;
        this.mapper = mapper;
    }

    public List<TicketCategoryResponse> listCategories(boolean activeOnly) {
        List<TicketCategory> list = activeOnly
            ? categoryRepository.findByActiveTrueOrderByNameAsc()
            : categoryRepository.findAllByOrderByNameAsc();
        return list.stream().map(mapper::toCategoryResponse).toList();
    }

    @Transactional
    public TicketCategoryResponse createCategory(TicketCategoryRequest req, AuthUserPrincipal principal) {
        accessService.requireSuperAdmin(principal);
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (categoryRepository.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ticket category code '" + code + "' already exists.");
        }
        TicketCategory cat = new TicketCategory();
        applyCategoryFields(cat, code, req);
        return mapper.toCategoryResponse(categoryRepository.save(cat));
    }

    @Transactional
    public TicketCategoryResponse updateCategory(UUID id, TicketCategoryRequest req, AuthUserPrincipal principal) {
        accessService.requireSuperAdmin(principal);
        TicketCategory cat = categoryRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ticket category not found."));
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (categoryRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ticket category code '" + code + "' already exists.");
        }
        applyCategoryFields(cat, code, req);
        return mapper.toCategoryResponse(categoryRepository.save(cat));
    }

    public List<SupportGroupResponse> listSupportGroups(AuthUserPrincipal principal) {
        accessService.requireAdminRole(principal);
        return groupRepository.findAllByOrderByNameAsc().stream().map(mapper::toSupportGroupResponse).toList();
    }

    public SupportGroupResponse getSupportGroup(UUID id, AuthUserPrincipal principal) {
        accessService.requireAdminRole(principal);
        SupportGroup g = groupRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Support group not found."));
        return mapper.toSupportGroupResponse(g);
    }

    @Transactional
    public SupportGroupResponse createSupportGroup(SupportGroupRequest req, AuthUserPrincipal principal) {
        accessService.requireSuperAdmin(principal);
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (groupRepository.existsByCodeIgnoreCase(code) || groupRepository.existsByNameIgnoreCase(req.name().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "Support group name or code already exists.");
        }
        SupportGroup g = new SupportGroup();
        applySupportGroupFields(g, code, req);
        return mapper.toSupportGroupResponse(groupRepository.save(g));
    }

    @Transactional
    public SupportGroupResponse updateSupportGroup(UUID id, SupportGroupRequest req, AuthUserPrincipal principal) {
        accessService.requireSuperAdmin(principal);
        SupportGroup g = groupRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Support group not found."));
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (groupRepository.existsByCodeIgnoreCaseAndIdNot(code, id)
            || groupRepository.existsByNameIgnoreCaseAndIdNot(req.name().trim(), id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Support group name or code already exists.");
        }
        applySupportGroupFields(g, code, req);
        return mapper.toSupportGroupResponse(groupRepository.save(g));
    }

    public List<SlaPolicyResponse> listSlaPolicies(AuthUserPrincipal principal) {
        accessService.requireAdminRole(principal);
        return slaPolicyRepository.findAllByOrderByPriorityAscNameAsc().stream()
            .map(mapper::toSlaPolicyResponse)
            .toList();
    }

    @Transactional
    public SlaPolicyResponse createSlaPolicy(SlaPolicyRequest req, AuthUserPrincipal principal) {
        accessService.requireSuperAdmin(principal);
        if (req.resolutionMinutes() < req.firstResponseMinutes()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Resolution target cannot be shorter than first response target.");
        }
        if (slaPolicyRepository.existsByNameIgnoreCase(req.name().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "SLA policy name already exists.");
        }
        SLAPolicy p = new SLAPolicy();
        applySlaFields(p, req);
        return mapper.toSlaPolicyResponse(slaPolicyRepository.save(p));
    }

    @Transactional
    public SlaPolicyResponse updateSlaPolicy(UUID id, SlaPolicyRequest req, AuthUserPrincipal principal) {
        accessService.requireSuperAdmin(principal);
        if (req.resolutionMinutes() < req.firstResponseMinutes()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Resolution target cannot be shorter than first response target.");
        }
        SLAPolicy p = slaPolicyRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SLA policy not found."));
        if (slaPolicyRepository.existsByNameIgnoreCaseAndIdNot(req.name().trim(), id)) {
            throw new ApiException(HttpStatus.CONFLICT, "SLA policy name already exists.");
        }
        applySlaFields(p, req);
        return mapper.toSlaPolicyResponse(slaPolicyRepository.save(p));
    }

    private void applyCategoryFields(TicketCategory cat, String code, TicketCategoryRequest req) {
        cat.setName(req.name().trim());
        cat.setCode(code);
        cat.setDescription(req.description() != null ? req.description().trim() : null);
        cat.setDefaultPriority(req.defaultPriority());
        cat.setConfidentialityLevel(req.confidentialityLevel());
        cat.setActive(req.active());

        Department dept = req.assignedDepartmentId() != null
            ? departmentRepository.findById(req.assignedDepartmentId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Assigned department not found."))
            : null;
        SupportGroup group = req.defaultSupportGroupId() != null
            ? groupRepository.findWithDetailsById(req.defaultSupportGroupId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Default support group not found."))
            : null;
        SLAPolicy sla = req.slaPolicyId() != null
            ? slaPolicyRepository.findById(req.slaPolicyId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SLA policy not found."))
            : null;

        cat.setAssignedDepartment(dept);
        cat.setDefaultSupportGroup(group);
        cat.setSlaPolicy(sla);
    }

    private void applySupportGroupFields(SupportGroup g, String code, SupportGroupRequest req) {
        g.setName(req.name().trim());
        g.setCode(code);
        g.setDescription(req.description() != null ? req.description().trim() : null);
        g.setActive(req.active());

        Department dept = req.departmentId() != null
            ? departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Department not found."))
            : null;
        g.setDepartment(dept);

        Employee lead = null;
        if (req.groupLeadEmployeeId() != null) {
            lead = requireActiveEmployee(req.groupLeadEmployeeId(), "Support group lead");
        }
        g.setGroupLead(lead);

        Set<Employee> members = new LinkedHashSet<>();
        if (lead != null) {
            members.add(lead);
        }
        if (req.memberEmployeeIds() != null) {
            for (UUID memberId : req.memberEmployeeIds()) {
                members.add(requireActiveEmployee(memberId, "Support group member"));
            }
        }
        g.setMembers(members);
    }

    private Employee requireActiveEmployee(UUID empId, String label) {
        Employee emp = employeeRepository.findWithDetailsById(empId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, label + " not found."));
        if (emp.getEmploymentStatus() != EmploymentStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, label + " must be an ACTIVE employee.");
        }
        return emp;
    }

    private void applySlaFields(SLAPolicy p, SlaPolicyRequest req) {
        p.setName(req.name().trim());
        p.setDescription(req.description() != null ? req.description().trim() : null);
        p.setPriority(req.priority());
        p.setFirstResponseMinutes(req.firstResponseMinutes());
        p.setResolutionMinutes(req.resolutionMinutes());
        p.setCalendarType(req.calendarType());
        p.setPauseOnWaitingForEmployee(req.pauseOnWaitingForEmployee());
        p.setEscalationEnabled(req.escalationEnabled());
        p.setActive(req.active());
    }
}
