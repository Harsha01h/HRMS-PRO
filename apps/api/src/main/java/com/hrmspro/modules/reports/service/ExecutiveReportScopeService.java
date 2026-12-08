package com.hrmspro.modules.reports.service;

import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.reports.domain.ExecutiveReportType;
import com.hrmspro.modules.reports.domain.ReportScopeMode;
import com.hrmspro.modules.reports.dto.ExecutiveReportDtos;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ExecutiveReportScopeService {

    private static final EnumSet<ExecutiveReportType> ORG_REPORTS = EnumSet.allOf(ExecutiveReportType.class);
    private static final EnumSet<ExecutiveReportType> MANAGER_REPORTS = EnumSet.of(
        ExecutiveReportType.OVERVIEW,
        ExecutiveReportType.WORKFORCE,
        ExecutiveReportType.DEPARTMENTS,
        ExecutiveReportType.ATTENDANCE,
        ExecutiveReportType.LEAVE,
        ExecutiveReportType.HELPDESK
    );
    private static final EnumSet<ExecutiveReportType> EMPLOYEE_REPORTS = EnumSet.of(
        ExecutiveReportType.OVERVIEW,
        ExecutiveReportType.ATTENDANCE,
        ExecutiveReportType.LEAVE,
        ExecutiveReportType.PAYROLL,
        ExecutiveReportType.DOCUMENTS,
        ExecutiveReportType.HELPDESK
    );

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    public ExecutiveReportScopeService(
        EmployeeRepository employeeRepository,
        DepartmentRepository departmentRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
    }

    public ScopeContext resolveScope(
        AuthUserPrincipal principal,
        ExecutiveReportType requestedReport,
        UUID requestedDepartmentId,
        UUID requestedEmployeeId
    ) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        User actor = principal.getUser();
        Role role = actor.getRole();
        Employee viewerEmployee = employeeRepository.findWithDetailsByUser_Id(actor.getId()).orElse(null);

        ReportScopeMode mode = switch (role) {
            case SUPER_ADMIN -> ReportScopeMode.ORGANIZATION;
            case HR_ADMIN -> ReportScopeMode.HR_ORGANIZATION;
            case SENIOR_MANAGER -> ReportScopeMode.REPORTING_TEAM;
            case EMPLOYEE -> ReportScopeMode.PERSONAL;
        };

        EnumSet<ExecutiveReportType> allowed = switch (mode) {
            case ORGANIZATION, HR_ORGANIZATION -> ORG_REPORTS;
            case REPORTING_TEAM -> MANAGER_REPORTS;
            case PERSONAL -> EMPLOYEE_REPORTS;
        };

        if (requestedReport != null && !allowed.contains(requestedReport)) {
            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "Role " + role.name() + " is not authorized to access " + requestedReport.name() + " reports."
            );
        }

        Set<UUID> baseScopedEmployeeIds = null;
        Set<UUID> baseScopedDepartmentIds = null;

        if (mode == ReportScopeMode.REPORTING_TEAM) {
            List<UUID> teamIds = employeeRepository.findTeamEmployeeIdsByManagerUserId(actor.getId());
            Set<UUID> resolvedTeam = new LinkedHashSet<>(teamIds);
            // Manager may view team employees; resolve departments covered by their reporting team + departments headed by them
            baseScopedEmployeeIds = Set.copyOf(resolvedTeam);
            Set<UUID> deptIds = new LinkedHashSet<>();
            for (Department d : departmentRepository.findByDepartmentHead_Id(actor.getId())) {
                deptIds.add(d.getId());
            }
            if (!resolvedTeam.isEmpty()) {
                for (Employee e : employeeRepository.findAllWithDetails()) {
                    if (resolvedTeam.contains(e.getId()) && e.getDepartment() != null) {
                        deptIds.add(e.getDepartment().getId());
                    }
                }
            }
            baseScopedDepartmentIds = Set.copyOf(deptIds);
        } else if (mode == ReportScopeMode.PERSONAL) {
            if (viewerEmployee == null) {
                throw new ApiException(HttpStatus.NOT_FOUND, "No employee profile linked to authenticated account.");
            }
            baseScopedEmployeeIds = Set.of(viewerEmployee.getId());
            baseScopedDepartmentIds = viewerEmployee.getDepartment() != null
                ? Set.of(viewerEmployee.getDepartment().getId())
                : Set.of();
        }

        if (requestedDepartmentId != null) {
            if (!departmentRepository.existsById(requestedDepartmentId)) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Requested department filter not found.");
            }
            if (baseScopedDepartmentIds != null && !baseScopedDepartmentIds.contains(requestedDepartmentId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized to filter by this department.");
            }
        }

        if (requestedEmployeeId != null) {
            if (mode == ReportScopeMode.PERSONAL && !requestedEmployeeId.equals(viewerEmployee.getId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Employees may only view their own personal reports.");
            }
            if (mode == ReportScopeMode.REPORTING_TEAM && !baseScopedEmployeeIds.contains(requestedEmployeeId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You may only filter by employees in your authorized reporting team.");
            }
            if (!employeeRepository.existsById(requestedEmployeeId)) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Requested employee filter not found.");
            }
        }

        return new ScopeContext(
            actor,
            role,
            mode,
            viewerEmployee,
            List.copyOf(allowed),
            baseScopedEmployeeIds,
            baseScopedDepartmentIds,
            requestedDepartmentId,
            requestedEmployeeId
        );
    }

    public List<ExecutiveReportDtos.DepartmentOption> listAuthorizedDepartments(ScopeContext ctx) {
        return departmentRepository.findAll().stream()
            .filter(d -> ctx.baseScopedDepartmentIds() == null || ctx.baseScopedDepartmentIds().contains(d.getId()))
            .sorted((a, b) -> a.getDepartmentName().compareToIgnoreCase(b.getDepartmentName()))
            .map(d -> new ExecutiveReportDtos.DepartmentOption(d.getId(), d.getDepartmentCode(), d.getDepartmentName()))
            .toList();
    }

    public List<ExecutiveReportDtos.EmployeeOption> listAuthorizedEmployees(ScopeContext ctx) {
        return employeeRepository.findAllWithDetails().stream()
            .filter(e -> ctx.matchesBaseEmployeeScope(e))
            .filter(e -> ctx.requestedDepartmentId() == null
                || (e.getDepartment() != null && ctx.requestedDepartmentId().equals(e.getDepartment().getId())))
            .sorted((a, b) -> (a.getFirstName() + " " + a.getLastName()).compareToIgnoreCase(b.getFirstName() + " " + b.getLastName()))
            .map(e -> new ExecutiveReportDtos.EmployeeOption(
                e.getId(),
                e.getEmployeeCode(),
                e.getFirstName() + " " + e.getLastName(),
                e.getDepartment() != null ? e.getDepartment().getId() : null
            ))
            .toList();
    }

    public record ScopeContext(
        User actor,
        Role role,
        ReportScopeMode mode,
        Employee viewerEmployee,
        List<ExecutiveReportType> allowedReports,
        Set<UUID> baseScopedEmployeeIds,
        Set<UUID> baseScopedDepartmentIds,
        UUID requestedDepartmentId,
        UUID requestedEmployeeId
    ) {
        public boolean isUnboundedOrg() {
            return mode == ReportScopeMode.ORGANIZATION || mode == ReportScopeMode.HR_ORGANIZATION;
        }

        public boolean matchesBaseEmployeeScope(Employee employee) {
            if (employee == null) return false;
            return baseScopedEmployeeIds == null || baseScopedEmployeeIds.contains(employee.getId());
        }

        public boolean matchesEmployeeFilters(Employee employee) {
            if (!matchesBaseEmployeeScope(employee)) return false;
            if (requestedEmployeeId != null && !requestedEmployeeId.equals(employee.getId())) return false;
            if (requestedDepartmentId != null) {
                return employee.getDepartment() != null && requestedDepartmentId.equals(employee.getDepartment().getId());
            }
            return true;
        }

        public boolean matchesDepartmentId(UUID departmentId) {
            if (requestedDepartmentId != null) {
                return requestedDepartmentId.equals(departmentId);
            }
            return baseScopedDepartmentIds == null || (departmentId != null && baseScopedDepartmentIds.contains(departmentId));
        }

        public String scopeLabel() {
            return switch (mode) {
                case ORGANIZATION -> "Organization-Wide (Super Admin)";
                case HR_ORGANIZATION -> "HR & Financial Scope (HR Admin)";
                case REPORTING_TEAM -> "Reporting Team Only (Senior Manager)";
                case PERSONAL -> "Personal Scope (Employee)";
            };
        }

        public boolean isActiveEmployee(Employee e) {
            return e != null && e.getEmploymentStatus() == EmploymentStatus.ACTIVE;
        }
    }
}
