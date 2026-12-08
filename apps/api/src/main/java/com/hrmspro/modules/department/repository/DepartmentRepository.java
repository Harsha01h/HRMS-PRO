package com.hrmspro.modules.department.repository;

import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.lang.Nullable;

public interface DepartmentRepository extends JpaRepository<Department, UUID>, JpaSpecificationExecutor<Department> {

    boolean existsByDepartmentCodeIgnoreCase(String departmentCode);

    boolean existsByDepartmentCodeIgnoreCaseAndIdNot(String departmentCode, UUID id);

    boolean existsByDepartmentNameIgnoreCase(String departmentName);

    boolean existsByDepartmentNameIgnoreCaseAndIdNot(String departmentName, UUID id);

    Optional<Department> findByDepartmentNameIgnoreCase(String departmentName);

    boolean existsByDepartmentHead_Id(UUID departmentHeadUserId);

    List<Department> findByDepartmentHead_Id(UUID departmentHeadUserId);

    long countByStatus(DepartmentStatus status);

    @EntityGraph(attributePaths = "departmentHead")
    Optional<Department> findWithHeadById(UUID id);

    @Override
    @EntityGraph(attributePaths = "departmentHead")
    Page<Department> findAll(@Nullable Specification<Department> spec, Pageable pageable);
}
