package com.hrmspro.modules.helpdesk.service;

import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.helpdesk.config.HelpdeskProperties;
import com.hrmspro.modules.helpdesk.domain.ConfidentialityLevel;
import com.hrmspro.modules.helpdesk.domain.HelpdeskTicket;
import com.hrmspro.modules.helpdesk.domain.SupportGroup;
import com.hrmspro.modules.helpdesk.repository.SupportGroupRepository;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class HelpdeskAccessService {

    private final EmployeeRepository employeeRepository;
    private final SupportGroupRepository groupRepository;
    private final HelpdeskProperties properties;

    public HelpdeskAccessService(
        EmployeeRepository employeeRepository,
        SupportGroupRepository groupRepository,
        HelpdeskProperties properties
    ) {
        this.employeeRepository = employeeRepository;
        this.groupRepository = groupRepository;
        this.properties = properties;
    }

    public User requireUser(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        return principal.getUser();
    }

    public Employee resolveCurrentEmployee(AuthUserPrincipal principal) {
        User u = requireUser(principal);
        return employeeRepository.findWithDetailsByUser_Id(u.getId()).orElse(null);
    }

    public Employee requireCurrentEmployee(AuthUserPrincipal principal) {
        Employee emp = resolveCurrentEmployee(principal);
        if (emp == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No employee profile linked to authenticated account.");
        }
        return emp;
    }

    public Set<UUID> resolveEmployeeGroupIds(Employee employee) {
        if (employee == null) {
            return Set.of();
        }
        return groupRepository.findActiveGroupsForEmployee(employee.getId()).stream()
            .map(SupportGroup::getId)
            .collect(Collectors.toSet());
    }

    public boolean isAdmin(Role role) {
        return role == Role.SUPER_ADMIN || role == Role.HR_ADMIN;
    }

    public void requireSuperAdmin(AuthUserPrincipal principal) {
        if (requireUser(principal).getRole() != Role.SUPER_ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SUPER_ADMIN role is required for this Helpdesk configuration.");
        }
    }

    public void requireAdminRole(AuthUserPrincipal principal) {
        if (!isAdmin(requireUser(principal).getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Authorized HR_ADMIN or SUPER_ADMIN role is required.");
        }
    }

    public boolean isRequester(HelpdeskTicket ticket, User user, Employee emp) {
        if (ticket.getRequester() == null) {
            return false;
        }
        if (emp != null && ticket.getRequester().getId().equals(emp.getId())) {
            return true;
        }
        return ticket.getRequester().getUser() != null
            && user != null
            && ticket.getRequester().getUser().getId().equals(user.getId());
    }

    public boolean isAssignedAgentOrGroupMember(HelpdeskTicket ticket, Employee emp, Set<UUID> viewerGroupIds) {
        if (emp == null) {
            return false;
        }
        if (ticket.getAssignedTo() != null && ticket.getAssignedTo().getId().equals(emp.getId())) {
            return true;
        }
        return ticket.getAssignedGroup() != null
            && viewerGroupIds.contains(ticket.getAssignedGroup().getId());
    }

    public boolean isAuthorizedSupportStaffForTicket(
        HelpdeskTicket ticket,
        User actor,
        Employee actorEmp,
        Set<UUID> actorGroupIds
    ) {
        if (actor == null || ticket == null) {
            return false;
        }
        Role role = actor.getRole();
        ConfidentialityLevel level = ticket.getConfidentialityLevel();

        if (role == Role.SUPER_ADMIN) {
            return true;
        }
        if (role == Role.HR_ADMIN) {
            return true;
        }
        boolean inGroupOrAssignee = isAssignedAgentOrGroupMember(ticket, actorEmp, actorGroupIds);
        if (!inGroupOrAssignee) {
            return false;
        }
        if (role == Role.SENIOR_MANAGER
            && (level == ConfidentialityLevel.RESTRICTED_HR || level == ConfidentialityLevel.CONFIDENTIAL_PAYROLL)
            && !properties.isAllowSeniorManagerConfidentialAccess()) {
            return false;
        }
        return true;
    }

    public boolean canViewTicket(HelpdeskTicket ticket, User actor, Employee actorEmp, Set<UUID> actorGroupIds) {
        if (actor == null || ticket == null) {
            return false;
        }
        if (isRequester(ticket, actor, actorEmp)) {
            return true;
        }
        return isAuthorizedSupportStaffForTicket(ticket, actor, actorEmp, actorGroupIds);
    }

    public void assertCanViewTicket(HelpdeskTicket ticket, AuthUserPrincipal principal) {
        User actor = requireUser(principal);
        Employee actorEmp = resolveCurrentEmployee(principal);
        Set<UUID> groupIds = resolveEmployeeGroupIds(actorEmp);
        if (!canViewTicket(ticket, actor, actorEmp, groupIds)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to access this helpdesk ticket.");
        }
    }

    public void assertCanManageAsSupport(HelpdeskTicket ticket, AuthUserPrincipal principal) {
        User actor = requireUser(principal);
        Employee actorEmp = resolveCurrentEmployee(principal);
        Set<UUID> groupIds = resolveEmployeeGroupIds(actorEmp);
        if (!isAuthorizedSupportStaffForTicket(ticket, actor, actorEmp, groupIds)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Authorized support staff access is required for this action.");
        }
    }

    public boolean isEmployeeMemberOfGroup(Employee candidate, SupportGroup group) {
        if (candidate == null || group == null) {
            return false;
        }
        if (group.getGroupLead() != null && group.getGroupLead().getId().equals(candidate.getId())) {
            return true;
        }
        return group.getMembers().stream().anyMatch(m -> m.getId().equals(candidate.getId()));
    }

    public List<UUID> collectGroupNotificationUserIds(SupportGroup group) {
        if (group == null) {
            return List.of();
        }
        java.util.LinkedHashSet<UUID> ids = new java.util.LinkedHashSet<>();
        if (group.getGroupLead() != null && group.getGroupLead().getUser() != null) {
            ids.add(group.getGroupLead().getUser().getId());
        }
        for (Employee m : group.getMembers()) {
            if (m.getUser() != null) {
                ids.add(m.getUser().getId());
            }
        }
        return List.copyOf(ids);
    }
}
