package com.hrmspro.modules.helpdesk.repository;

import com.hrmspro.modules.helpdesk.domain.TicketFeedback;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketFeedbackRepository extends JpaRepository<TicketFeedback, UUID> {

    boolean existsByTicket_Id(UUID ticketId);

    @EntityGraph(attributePaths = {"submittedBy", "ticket", "ticket.assignedTo", "ticket.assignedGroup"})
    Optional<TicketFeedback> findWithDetailsByTicket_Id(UUID ticketId);

    @EntityGraph(attributePaths = {"submittedBy", "ticket", "ticket.category", "ticket.assignedTo", "ticket.assignedGroup"})
    List<TicketFeedback> findAllByOrderBySubmittedAtDesc();
}
