package com.hrmspro.modules.dashboard.repository;

import com.hrmspro.modules.dashboard.domain.ActivityEvent;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActivityEventRepository extends JpaRepository<ActivityEvent, UUID> {

    boolean existsByDeduplicationKey(String deduplicationKey);

    Page<ActivityEvent> findAllByOrderByOccurredAtDesc(Pageable pageable);

    Page<ActivityEvent> findByTargetEmployeeIdOrderByOccurredAtDesc(UUID targetEmployeeId, Pageable pageable);

    @Query("""
        select a from ActivityEvent a
        where a.targetEmployeeId in :employeeIds
           or a.departmentId in :departmentIds
           or a.actorUserId = :actorUserId
        order by a.occurredAt desc
        """)
    Page<ActivityEvent> findManagerScopedActivity(
        @Param("employeeIds") Collection<UUID> employeeIds,
        @Param("departmentIds") Collection<UUID> departmentIds,
        @Param("actorUserId") UUID actorUserId,
        Pageable pageable
    );
}
