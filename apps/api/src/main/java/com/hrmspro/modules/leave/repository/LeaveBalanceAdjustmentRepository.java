package com.hrmspro.modules.leave.repository;

import com.hrmspro.modules.leave.domain.LeaveBalanceAdjustment;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveBalanceAdjustmentRepository extends JpaRepository<LeaveBalanceAdjustment, UUID> {}
