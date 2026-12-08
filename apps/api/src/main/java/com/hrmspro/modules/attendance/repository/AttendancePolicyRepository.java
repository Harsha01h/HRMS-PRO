package com.hrmspro.modules.attendance.repository;

import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendancePolicyRepository extends JpaRepository<AttendancePolicy, UUID> {

    Optional<AttendancePolicy> findByPolicyKey(String policyKey);
}
