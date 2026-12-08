package com.hrmspro.modules.helpdesk.repository;

import com.hrmspro.modules.helpdesk.domain.HelpdeskTicket;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;

public interface HelpdeskTicketRepository
    extends JpaRepository<HelpdeskTicket, UUID>, JpaSpecificationExecutor<HelpdeskTicket> {

    @Override
    @EntityGraph(attributePaths = {
        "category",
        "requester",
        "requester.department",
        "requester.user",
        "createdByUser",
        "assignedTo",
        "assignedTo.user",
        "assignedGroup",
        "assignedGroup.groupLead",
        "assignedGroup.members"
    })
    Page<HelpdeskTicket> findAll(@Nullable Specification<HelpdeskTicket> spec, Pageable pageable);

    @EntityGraph(attributePaths = {
        "category",
        "category.slaPolicy",
        "requester",
        "requester.department",
        "requester.user",
        "createdByUser",
        "assignedTo",
        "assignedTo.user",
        "assignedGroup",
        "assignedGroup.groupLead",
        "assignedGroup.groupLead.user",
        "assignedGroup.members",
        "assignedGroup.members.user"
    })
    Optional<HelpdeskTicket> findWithDetailsById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from HelpdeskTicket t where t.id = :id")
    Optional<HelpdeskTicket> findLockedById(@Param("id") UUID id);

    @EntityGraph(attributePaths = {
        "category",
        "requester",
        "requester.user",
        "assignedTo",
        "assignedTo.user",
        "assignedGroup",
        "assignedGroup.groupLead",
        "assignedGroup.groupLead.user"
    })
    List<HelpdeskTicket> findByStatusIn(Collection<TicketStatus> statuses);

    boolean existsByTicketNumberIgnoreCase(String ticketNumber);

    boolean existsByRequester_IdAndCategory_IdAndSubjectIgnoreCaseAndCreatedAtGreaterThanEqual(
        UUID requesterId,
        UUID categoryId,
        String subject,
        OffsetDateTime since
    );

    long countByStatusIn(Collection<TicketStatus> statuses);

    long countByRequester_IdAndStatusIn(UUID requesterId, Collection<TicketStatus> statuses);

    long countByAssignedTo_IdAndStatusIn(UUID assignedToId, Collection<TicketStatus> statuses);

    @EntityGraph(attributePaths = {
        "category",
        "requester",
        "requester.department",
        "requester.user",
        "assignedTo",
        "assignedTo.user",
        "assignedGroup",
        "assignedGroup.groupLead",
        "assignedGroup.members"
    })
    @Query("select t from HelpdeskTicket t")
    List<HelpdeskTicket> findAllWithDetails();
}
