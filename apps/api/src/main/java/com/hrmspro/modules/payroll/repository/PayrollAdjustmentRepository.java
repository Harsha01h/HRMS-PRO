package com.hrmspro.modules.payroll.repository;

import com.hrmspro.modules.payroll.domain.PayrollAdjustment;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollAdjustmentRepository extends JpaRepository<PayrollAdjustment, UUID> {
}
