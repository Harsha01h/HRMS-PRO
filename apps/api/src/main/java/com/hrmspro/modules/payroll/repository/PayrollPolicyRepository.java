package com.hrmspro.modules.payroll.repository;

import com.hrmspro.modules.payroll.domain.PayrollPolicy;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollPolicyRepository extends JpaRepository<PayrollPolicy, UUID> {

    Optional<PayrollPolicy> findByCode(String code);
}
