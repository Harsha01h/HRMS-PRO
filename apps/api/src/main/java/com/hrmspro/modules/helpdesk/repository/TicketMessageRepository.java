package com.hrmspro.modules.helpdesk.repository;

import com.hrmspro.modules.helpdesk.domain.MessageVisibility;
import com.hrmspro.modules.helpdesk.domain.TicketMessage;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketMessageRepository extends JpaRepository<TicketMessage, UUID> {

    @EntityGraph(attributePaths = {"author"})
    Page<TicketMessage> findByTicket_IdAndVisibilityInOrderByCreatedAtAsc(
        UUID ticketId,
        Collection<MessageVisibility> visibilities,
        Pageable pageable
    );
}
