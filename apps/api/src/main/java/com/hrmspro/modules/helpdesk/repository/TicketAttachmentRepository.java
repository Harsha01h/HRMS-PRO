package com.hrmspro.modules.helpdesk.repository;

import com.hrmspro.modules.helpdesk.domain.TicketAttachment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketAttachmentRepository extends JpaRepository<TicketAttachment, UUID> {

    @EntityGraph(attributePaths = {"uploadedBy", "messageReference"})
    List<TicketAttachment> findByTicket_IdOrderByCreatedAtAsc(UUID ticketId);

    @EntityGraph(attributePaths = {"ticket", "messageReference", "uploadedBy"})
    Optional<TicketAttachment> findWithDetailsByIdAndTicket_Id(UUID id, UUID ticketId);
}
