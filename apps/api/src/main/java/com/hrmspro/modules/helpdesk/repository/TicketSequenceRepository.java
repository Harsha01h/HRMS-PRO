package com.hrmspro.modules.helpdesk.repository;

import com.hrmspro.modules.helpdesk.domain.TicketSequence;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketSequenceRepository extends JpaRepository<TicketSequence, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from TicketSequence s where s.seqYear = :year")
    Optional<TicketSequence> findLockedByYear(@Param("year") Integer year);
}
