package com.hrmspro.modules.helpdesk.repository;

import com.hrmspro.modules.helpdesk.domain.TicketHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketHistoryRepository extends JpaRepository<TicketHistory, UUID> {

    @EntityGraph(attributePaths = {"performedBy"})
    List<TicketHistory> findByTicket_IdOrderByPerformedAtDesc(UUID ticketId);
}
