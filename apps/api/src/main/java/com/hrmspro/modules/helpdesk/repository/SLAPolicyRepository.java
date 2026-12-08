package com.hrmspro.modules.helpdesk.repository;

import com.hrmspro.modules.helpdesk.domain.SLAPolicy;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SLAPolicyRepository extends JpaRepository<SLAPolicy, UUID> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    List<SLAPolicy> findAllByOrderByPriorityAscNameAsc();

    Optional<SLAPolicy> findFirstByPriorityAndActiveTrueOrderByCreatedAtAsc(TicketPriority priority);
}
