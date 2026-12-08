package com.hrmspro.modules.payroll.repository;

import com.hrmspro.modules.payroll.domain.SalaryStructure;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalaryStructureRepository extends JpaRepository<SalaryStructure, UUID> {

    @EntityGraph(attributePaths = {"components", "components.salaryComponent", "createdBy"})
    Optional<SalaryStructure> findWithComponentsById(UUID id);

    @EntityGraph(attributePaths = {"components", "components.salaryComponent"})
    Optional<SalaryStructure> findWithComponentsByCodeIgnoreCase(String code);

    @EntityGraph(attributePaths = {"components", "components.salaryComponent", "createdBy"})
    List<SalaryStructure> findAllByOrderByNameAsc();

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);
}
