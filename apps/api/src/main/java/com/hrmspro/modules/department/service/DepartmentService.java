package com.hrmspro.modules.department.service;

import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.dto.CreateDepartmentRequest;
import com.hrmspro.modules.department.dto.DepartmentEmployeeResponse;
import com.hrmspro.modules.department.dto.DepartmentResponse;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.department.dto.UpdateDepartmentHeadRequest;
import com.hrmspro.modules.department.dto.UpdateDepartmentRequest;
import com.hrmspro.modules.department.mapper.DepartmentMapper;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.DepartmentUpdatedEvent;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import com.hrmspro.shared.security.SecurityActorResolver;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DepartmentService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("departmentName", "createdAt");
    private static final int MAX_PAGE_SIZE = 100;

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final DepartmentMapper departmentMapper;
    private final ApplicationEventPublisher eventPublisher;

    public DepartmentService(
        DepartmentRepository departmentRepository,
        UserRepository userRepository,
        DepartmentMapper departmentMapper,
        ApplicationEventPublisher eventPublisher
    ) {
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.departmentMapper = departmentMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public DepartmentResponse createDepartment(CreateDepartmentRequest request) {
        Department department = new Department();
        applyAttributes(
            department,
            null,
            request.departmentName(),
            request.departmentCode(),
            request.description(),
            request.departmentHeadId(),
            request.status()
        );
        Department saved = departmentRepository.save(department);
        UUID newHeadId = saved.getDepartmentHead() != null ? saved.getDepartmentHead().getId() : null;
        eventPublisher.publishEvent(new DepartmentUpdatedEvent(
            saved.getId(),
            saved.getDepartmentName(),
            saved.getDepartmentCode(),
            true,
            newHeadId != null,
            newHeadId,
            null,
            SecurityActorResolver.currentUserId(),
            SecurityActorResolver.currentUserName(),
            saved.getId() + ":created"
        ));
        long count = userRepository.countByDepartmentIgnoreCase(saved.getDepartmentName());
        return departmentMapper.toResponse(saved, count);
    }

    public PageResponse<DepartmentResponse> listDepartments(
        String search,
        DepartmentStatus status,
        int page,
        int size,
        String sortBy,
        String sortDir
    ) {
        if (page < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page index must not be negative.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page size must be between 1 and " + MAX_PAGE_SIZE + ".");
        }

        String resolvedSortBy = (sortBy == null || sortBy.isBlank()) ? "departmentName" : sortBy.trim();
        if (!ALLOWED_SORT_FIELDS.contains(resolvedSortBy)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid sort field. Allowed values: departmentName, createdAt.");
        }

        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, resolvedSortBy));

        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim().toLowerCase(Locale.ROOT);
        Specification<Department> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (normalizedSearch != null) {
                String pattern = "%" + normalizedSearch + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("departmentName")), pattern),
                    cb.like(cb.lower(root.get("departmentCode")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<Department> resultPage = departmentRepository.findAll(spec, pageable);
        Map<String, Long> countsByDepartment = loadEmployeeCountsByDepartment();

        Page<DepartmentResponse> mapped = resultPage.map(dept -> {
            long count = countsByDepartment.getOrDefault(dept.getDepartmentName().toLowerCase(Locale.ROOT), 0L);
            return departmentMapper.toResponse(dept, count);
        });
        return PageResponse.from(mapped);
    }

    public DepartmentResponse getDepartment(UUID id) {
        Department department = findDepartmentOrThrow(id);
        long count = userRepository.countByDepartmentIgnoreCase(department.getDepartmentName());
        return departmentMapper.toResponse(department, count);
    }

    @Transactional
    public DepartmentResponse updateDepartment(UUID id, UpdateDepartmentRequest request) {
        Department department = findDepartmentOrThrow(id);
        String previousName = department.getDepartmentName();
        UUID previousHeadId = department.getDepartmentHead() != null ? department.getDepartmentHead().getId() : null;

        applyAttributes(
            department,
            id,
            request.departmentName(),
            request.departmentCode(),
            request.description(),
            request.departmentHeadId(),
            request.status()
        );

        if (!previousName.equalsIgnoreCase(department.getDepartmentName())) {
            userRepository.updateDepartmentNameIgnoreCase(previousName, department.getDepartmentName());
        }

        Department saved = departmentRepository.save(department);
        UUID newHeadId = saved.getDepartmentHead() != null ? saved.getDepartmentHead().getId() : null;
        boolean headChanged = !Objects.equals(previousHeadId, newHeadId);
        eventPublisher.publishEvent(new DepartmentUpdatedEvent(
            saved.getId(),
            saved.getDepartmentName(),
            saved.getDepartmentCode(),
            false,
            headChanged,
            newHeadId,
            previousHeadId,
            SecurityActorResolver.currentUserId(),
            SecurityActorResolver.currentUserName(),
            saved.getId() + ":upd:" + saved.getUpdatedAt()
        ));
        long count = userRepository.countByDepartmentIgnoreCase(saved.getDepartmentName());
        return departmentMapper.toResponse(saved, count);
    }

    @Transactional
    public DepartmentResponse updateDepartmentHead(UUID id, UpdateDepartmentHeadRequest request) {
        Department department = findDepartmentOrThrow(id);
        UUID previousHeadId = department.getDepartmentHead() != null ? department.getDepartmentHead().getId() : null;
        User head = resolveDepartmentHead(request.departmentHeadId(), department.getDepartmentName());
        department.setDepartmentHead(head);
        Department saved = departmentRepository.save(department);
        UUID newHeadId = saved.getDepartmentHead() != null ? saved.getDepartmentHead().getId() : null;
        eventPublisher.publishEvent(new DepartmentUpdatedEvent(
            saved.getId(),
            saved.getDepartmentName(),
            saved.getDepartmentCode(),
            false,
            !Objects.equals(previousHeadId, newHeadId),
            newHeadId,
            previousHeadId,
            SecurityActorResolver.currentUserId(),
            SecurityActorResolver.currentUserName(),
            saved.getId() + ":head:" + newHeadId + ":" + saved.getUpdatedAt()
        ));
        long count = userRepository.countByDepartmentIgnoreCase(saved.getDepartmentName());
        return departmentMapper.toResponse(saved, count);
    }

    @Transactional
    public void deleteDepartment(UUID id) {
        Department department = findDepartmentOrThrow(id);
        long assignedCount = userRepository.countByDepartmentIgnoreCase(department.getDepartmentName());
        if (assignedCount > 0) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Cannot delete department while " + assignedCount + " employee(s) are assigned to it."
            );
        }
        department.setDepartmentHead(null);
        departmentRepository.save(department);
        departmentRepository.delete(department);
    }

    public List<DepartmentEmployeeResponse> getDepartmentEmployees(UUID id, AuthUserPrincipal principal) {
        Department department = findDepartmentOrThrow(id);
        User requester = principal.getUser();
        if (requester.getRole() == Role.EMPLOYEE
            && !department.getDepartmentName().equalsIgnoreCase(requester.getDepartment())) {
            throw new AccessDeniedException("Employees can only view members of their own department.");
        }

        return userRepository.findByDepartmentIgnoreCaseOrderByFirstNameAscLastNameAsc(department.getDepartmentName())
            .stream()
            .map(departmentMapper::toEmployeeResponse)
            .toList();
    }

    private Department findDepartmentOrThrow(UUID id) {
        return departmentRepository.findWithHeadById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Department not found."));
    }

    private void applyAttributes(
        Department department,
        UUID existingId,
        String rawName,
        String rawCode,
        String rawDescription,
        UUID departmentHeadId,
        DepartmentStatus status
    ) {
        String normalizedName = rawName.trim();
        String normalizedCode = rawCode.trim().toUpperCase(Locale.ROOT);
        String normalizedDescription = (rawDescription == null || rawDescription.isBlank()) ? null : rawDescription.trim();

        boolean codeExists = existingId == null
            ? departmentRepository.existsByDepartmentCodeIgnoreCase(normalizedCode)
            : departmentRepository.existsByDepartmentCodeIgnoreCaseAndIdNot(normalizedCode, existingId);
        if (codeExists) {
            throw new ApiException(HttpStatus.CONFLICT, "A department with code '" + normalizedCode + "' already exists.");
        }

        boolean nameExists = existingId == null
            ? departmentRepository.existsByDepartmentNameIgnoreCase(normalizedName)
            : departmentRepository.existsByDepartmentNameIgnoreCaseAndIdNot(normalizedName, existingId);
        if (nameExists) {
            throw new ApiException(HttpStatus.CONFLICT, "A department with name '" + normalizedName + "' already exists.");
        }

        String headValidationDepartment = existingId != null ? department.getDepartmentName() : normalizedName;
        User head = resolveDepartmentHead(departmentHeadId, headValidationDepartment);

        department.setDepartmentName(normalizedName);
        department.setDepartmentCode(normalizedCode);
        department.setDescription(normalizedDescription);
        department.setDepartmentHead(head);
        department.setStatus(status);
    }

    private User resolveDepartmentHead(UUID departmentHeadId, String departmentName) {
        if (departmentHeadId == null) {
            return null;
        }
        User head = userRepository.findById(departmentHeadId)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Selected department head does not exist."));
        if (head.getStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Department head must be an active employee.");
        }
        if (!head.getDepartment().equalsIgnoreCase(departmentName)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Department head must belong to this department.");
        }
        return head;
    }

    private Map<String, Long> loadEmployeeCountsByDepartment() {
        Map<String, Long> counts = new HashMap<>();
        for (Object[] row : userRepository.countUsersGroupedByDepartment()) {
            if (row[0] != null && row[1] instanceof Number number) {
                counts.put(row[0].toString(), number.longValue());
            }
        }
        return counts;
    }
}
