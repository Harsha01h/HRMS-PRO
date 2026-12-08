package com.hrmspro.modules.payroll.repository;

import com.hrmspro.modules.payroll.domain.SalaryComponent;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalaryComponentRepository extends JpaRepository<SalaryComponent, UUID> {

    Optional<SalaryComponent> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);

    List<SalaryComponent> findAllByOrderByDisplayOrderAscNameAsc();

    List<SalaryComponent> findByActiveTrueOrderByDisplayOrderAscNameAsc();
}
