package com.hrmspro.modules.helpdesk.repository;

import com.hrmspro.modules.helpdesk.domain.TicketEscalation;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketEscalationRepository extends JpaRepository<TicketEscalation, UUID> {

    boolean existsByTicket_IdAndEscalationKindAndEscalationLevel(UUID ticketId, String escalationKind, int escalationLevel);

    @EntityGraph(attributePaths = {"escalatedTo"})
    List<TicketEscalation> findByTicket_IdOrderByEscalatedAtDesc(UUID ticketId);
}
