package com.hrmspro.modules.recruitment.repository;

import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;

public interface JobApplicationRepository
    extends JpaRepository<JobApplication, UUID>, JpaSpecificationExecutor<JobApplication> {

    @Override
    @EntityGraph(attributePaths = {
        "candidate",
        "jobOpening",
        "jobOpening.department",
        "jobOpening.hiringManager",
        "jobOpening.hiringManager.user",
        "assignedRecruiter",
        "hiredEmployee"
    })
    Page<JobApplication> findAll(@Nullable Specification<JobApplication> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"candidate", "jobOpening", "jobOpening.department"})
    List<JobApplication> findAll(@Nullable Specification<JobApplication> spec, Sort sort);

    @EntityGraph(attributePaths = {
        "candidate",
        "jobOpening",
        "jobOpening.department",
        "jobOpening.hiringManager",
        "jobOpening.hiringManager.user",
        "assignedRecruiter",
        "hiredEmployee"
    })
    Optional<JobApplication> findWithDetailsById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from JobApplication a where a.id = :id")
    Optional<JobApplication> findLockedById(@Param("id") UUID id);

    @EntityGraph(attributePaths = {"jobOpening", "jobOpening.department", "assignedRecruiter", "hiredEmployee"})
    List<JobApplication> findByCandidate_IdOrderByApplicationDateDescCreatedAtDesc(UUID candidateId);

    boolean existsByJobOpening_Id(UUID jobOpeningId);

    boolean existsByCandidate_IdAndJobOpening_IdAndCurrentStageNotIn(
        UUID candidateId,
        UUID jobOpeningId,
        Collection<RecruitmentStage> terminalInactiveStages
    );

    long countByJobOpening_IdAndCurrentStage(UUID jobOpeningId, RecruitmentStage stage);

    long countByJobOpening_Id(UUID jobOpeningId);

    long countByCurrentStage(RecruitmentStage stage);
}
