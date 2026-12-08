package com.hrmspro.modules.helpdesk.repository;

import com.hrmspro.modules.helpdesk.domain.SupportGroup;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupportGroupRepository extends JpaRepository<SupportGroup, UUID> {

    @EntityGraph(attributePaths = {"department", "groupLead", "groupLead.user", "members", "members.user"})
    List<SupportGroup> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = {"department", "groupLead", "groupLead.user", "members", "members.user"})
    Optional<SupportGroup> findWithDetailsById(UUID id);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    @Query("""
        select g from SupportGroup g
        left join g.members m
        where g.active = true
          and ((g.groupLead is not null and g.groupLead.id = :empId) or (m is not null and m.id = :empId))
        """)
    List<SupportGroup> findActiveGroupsForEmployee(@Param("empId") UUID empId);
}
