package com.hrmspro.modules.documents.service;

import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.modules.documents.domain.DocumentStatus;
import com.hrmspro.modules.documents.domain.DocumentVisibility;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class DocumentAccessService {

    private final EmployeeRepository employeeRepository;

    public DocumentAccessService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    public boolean isAdmin(Role role) {
        return role == Role.SUPER_ADMIN || role == Role.HR_ADMIN;
    }

    public Employee resolveCurrentEmployee(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        return employeeRepository.findWithDetailsByUser_Id(principal.getUser().getId()).orElse(null);
    }

    public Employee requireCurrentEmployee(AuthUserPrincipal principal) {
        Employee emp = resolveCurrentEmployee(principal);
        if (emp == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No employee profile linked to authenticated account.");
        }
        return emp;
    }

    public void requireHrOrSuperAdmin(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        if (!isAdmin(principal.getUser().getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Authorized HR_ADMIN or SUPER_ADMIN role is required.");
        }
    }

    public void requireSuperAdmin(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        if (principal.getUser().getRole() != Role.SUPER_ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SUPER_ADMIN role is required for this operation.");
        }
    }

    public boolean canViewDocument(Document doc, AuthUserPrincipal principal, Employee viewerEmployee) {
        if (principal == null || principal.getUser() == null || doc == null) {
            return false;
        }
        User actor = principal.getUser();
        Role role = actor.getRole();
        CategoryType catType = doc.getCategory().getCategoryType();

        boolean isOwner = doc.getOwnerEmployee() != null
            && doc.getOwnerEmployee().getUser() != null
            && doc.getOwnerEmployee().getUser().getId().equals(actor.getId());
        boolean isUploader = doc.getUploadedBy() != null && doc.getUploadedBy().getId().equals(actor.getId());

        if (doc.getVisibility() == DocumentVisibility.PRIVATE) {
            // Strictly private: owner, uploader, or explicitly permitted SUPER_ADMIN only when not someone else's personal private draft unless authorized
            return isOwner || isUploader || role == Role.SUPER_ADMIN;
        }

        if (role == Role.SUPER_ADMIN || role == Role.HR_ADMIN) {
            return true;
        }

        if (role == Role.SENIOR_MANAGER) {
            if (isOwner) {
                return doc.getStatus() != DocumentStatus.DRAFT;
            }
            if (catType == CategoryType.COMPANY) {
                if (!doc.isPublished() || doc.getStatus() == DocumentStatus.ARCHIVED || doc.getStatus() == DocumentStatus.DRAFT) {
                    return false;
                }
                if (doc.getVisibility() == DocumentVisibility.COMPANY_WIDE) {
                    return true;
                }
                return doc.getVisibility() == DocumentVisibility.AUTHORIZED_DEPARTMENT
                    && matchesDepartment(doc, viewerEmployee);
            }
            // Managers have no unrestricted access to sensitive employee identity, payroll, or private files
            if (catType == CategoryType.PAYROLL || doc.getCategory().isSensitive()) {
                return false;
            }
            return doc.getVisibility() == DocumentVisibility.AUTHORIZED_DEPARTMENT
                && doc.getStatus() != DocumentStatus.ARCHIVED
                && matchesDepartment(doc, viewerEmployee);
        }

        // EMPLOYEE role
        if (isOwner) {
            return doc.getStatus() != DocumentStatus.DRAFT;
        }
        if (catType == CategoryType.COMPANY && doc.isPublished() && doc.getStatus() != DocumentStatus.ARCHIVED && doc.getStatus() != DocumentStatus.DRAFT) {
            if (doc.getVisibility() == DocumentVisibility.COMPANY_WIDE) {
                return true;
            }
            return doc.getVisibility() == DocumentVisibility.AUTHORIZED_DEPARTMENT
                && matchesDepartment(doc, viewerEmployee);
        }
        return false;
    }

    public void assertCanViewDocument(Document doc, AuthUserPrincipal principal) {
        Employee viewer = resolveCurrentEmployee(principal);
        if (!canViewDocument(doc, principal, viewer)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to access this document.");
        }
    }

    public boolean canViewAuditLog(Document doc, AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            return false;
        }
        Role role = principal.getUser().getRole();
        return role == Role.SUPER_ADMIN || role == Role.HR_ADMIN;
    }

    public boolean canAddVersion(Document doc, AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            return false;
        }
        Role role = principal.getUser().getRole();
        if (role == Role.SUPER_ADMIN || role == Role.HR_ADMIN) {
            return true;
        }
        return doc.getOwnerEmployee() != null
            && doc.getOwnerEmployee().getUser() != null
            && doc.getOwnerEmployee().getUser().getId().equals(principal.getUser().getId())
            && doc.getCategory().getCategoryType() == CategoryType.EMPLOYEE;
    }

    public void validateVisibilityRule(DocumentCategory category, DocumentVisibility visibility) {
        if (category == null || visibility == null) {
            return;
        }
        if (visibility == DocumentVisibility.COMPANY_WIDE) {
            if (category.getCategoryType() != CategoryType.COMPANY || category.isSensitive()) {
                throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Employee, payroll, recruitment, or sensitive documents cannot be marked COMPANY_WIDE."
                );
            }
        }
        if (category.getCategoryType() == CategoryType.PAYROLL && visibility == DocumentVisibility.AUTHORIZED_DEPARTMENT) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Payroll documents cannot be shared at department level."
            );
        }
    }

    private boolean matchesDepartment(Document doc, Employee viewerEmployee) {
        if (viewerEmployee == null || viewerEmployee.getDepartment() == null) {
            return false;
        }
        UUID viewerDeptId = viewerEmployee.getDepartment().getId();
        if (doc.getDepartment() != null) {
            return doc.getDepartment().getId().equals(viewerDeptId);
        }
        return doc.getOwnerEmployee() != null
            && doc.getOwnerEmployee().getDepartment() != null
            && doc.getOwnerEmployee().getDepartment().getId().equals(viewerDeptId);
    }
}
