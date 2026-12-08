package com.hrmspro.modules.recruitment.repository;

import com.hrmspro.modules.recruitment.domain.JobOpening;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import jakarta.persistence.LockModeType;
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

public interface JobOpeningRepository
    extends JpaRepository<JobOpening, UUID>, JpaSpecificationExecutor<JobOpening> {

    boolean existsByJobCodeIgnoreCase(String jobCode);

    boolean existsByJobCodeIgnoreCaseAndIdNot(String jobCode, UUID id);

    @Override
    @EntityGraph(attributePaths = {"department", "hiringManager", "hiringManager.user", "recruiter", "createdBy"})
    Page<JobOpening> findAll(@Nullable Specification<JobOpening> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"department", "hiringManager", "hiringManager.user", "recruiter", "createdBy"})
    Optional<JobOpening> findWithDetailsById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from JobOpening j where j.id = :id")
    Optional<JobOpening> findLockedById(@Param("id") UUID id);

    long countByStatus(JobStatus status);

    @EntityGraph(attributePaths = {"department", "hiringManager", "recruiter"})
    List<JobOpening> findAll(@Nullable Specification<JobOpening> spec, Sort sort);

    @Query("select coalesce(sum(j.numberOfVacancies), 0) from JobOpening j where j.status = :status")
    long sumVacanciesByStatus(@Param("status") JobStatus status);
}
