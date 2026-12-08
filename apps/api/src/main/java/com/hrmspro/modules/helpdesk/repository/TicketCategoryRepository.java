package com.hrmspro.modules.helpdesk.repository;

import com.hrmspro.modules.helpdesk.domain.TicketCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketCategoryRepository extends JpaRepository<TicketCategory, UUID> {

    @EntityGraph(attributePaths = {"assignedDepartment", "defaultSupportGroup", "slaPolicy"})
    List<TicketCategory> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = {"assignedDepartment", "defaultSupportGroup", "slaPolicy"})
    List<TicketCategory> findByActiveTrueOrderByNameAsc();

    @EntityGraph(attributePaths = {
        "assignedDepartment",
        "defaultSupportGroup",
        "defaultSupportGroup.groupLead",
        "defaultSupportGroup.members",
        "slaPolicy"
    })
    Optional<TicketCategory> findWithDetailsById(UUID id);

    Optional<TicketCategory> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);
}
