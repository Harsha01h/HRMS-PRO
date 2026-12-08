package com.hrmspro.modules.recruitment.repository;

import com.hrmspro.modules.recruitment.domain.JobOffer;
import com.hrmspro.modules.recruitment.domain.OfferStatus;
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
import org.springframework.lang.Nullable;

public interface JobOfferRepository
    extends JpaRepository<JobOffer, UUID>, JpaSpecificationExecutor<JobOffer> {

    @Override
    @EntityGraph(attributePaths = {
        "jobApplication",
        "jobApplication.candidate",
        "jobApplication.jobOpening",
        "department",
        "approvedBy",
        "createdBy"
    })
    Page<JobOffer> findAll(@Nullable Specification<JobOffer> spec, Pageable pageable);

    @EntityGraph(attributePaths = {
        "jobApplication",
        "jobApplication.candidate",
        "jobApplication.jobOpening",
        "jobApplication.jobOpening.hiringManager",
        "department",
        "submittedBy",
        "approvedBy",
        "createdBy"
    })
    Optional<JobOffer> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"department", "approvedBy"})
    List<JobOffer> findByJobApplication_IdOrderByRevisionNumberDesc(UUID jobApplicationId);

    @EntityGraph(attributePaths = {"jobApplication", "jobApplication.jobOpening", "jobApplication.jobOpening.department", "department"})
    List<JobOffer> findAll(@Nullable Specification<JobOffer> spec, Sort sort);

    Optional<JobOffer> findTopByJobApplication_IdAndStatusOrderByRevisionNumberDesc(
        UUID jobApplicationId,
        OfferStatus status
    );

    boolean existsByJobApplication_IdAndStatusIn(UUID jobApplicationId, Collection<OfferStatus> statuses);

    boolean existsByJobApplication_IdAndIdNotAndStatusIn(
        UUID jobApplicationId,
        UUID excludedOfferId,
        Collection<OfferStatus> statuses
    );

    boolean existsByOfferNumberIgnoreCase(String offerNumber);

    long countByStatusIn(Collection<OfferStatus> statuses);

    long countByStatus(OfferStatus status);
}
