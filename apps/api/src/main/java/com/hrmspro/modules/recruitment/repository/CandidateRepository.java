package com.hrmspro.modules.recruitment.repository;

import com.hrmspro.modules.recruitment.domain.Candidate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CandidateRepository
    extends JpaRepository<Candidate, UUID>, JpaSpecificationExecutor<Candidate> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    boolean existsByCandidateCodeIgnoreCase(String candidateCode);

    Optional<Candidate> findByEmailIgnoreCase(String email);

    @Query("""
        select c from Candidate c
        where lower(c.email) = lower(:email)
           or replace(replace(c.phone, ' ', ''), '-', '') = replace(replace(:phone, ' ', ''), '-', '')
        """)
    List<Candidate> findPotentialDuplicates(
        @Param("email") String email,
        @Param("phone") String phone
    );

    long countByArchivedFalse();
}
