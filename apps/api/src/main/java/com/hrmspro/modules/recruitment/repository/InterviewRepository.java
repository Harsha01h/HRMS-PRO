package com.hrmspro.modules.recruitment.repository;

import com.hrmspro.modules.recruitment.domain.Interview;
import com.hrmspro.modules.recruitment.domain.InterviewStatus;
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
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.Nullable;

public interface InterviewRepository
    extends JpaRepository<Interview, UUID>, JpaSpecificationExecutor<Interview> {

    @Override
    @EntityGraph(attributePaths = {
        "jobApplication",
        "jobApplication.candidate",
        "jobApplication.jobOpening",
        "jobApplication.jobOpening.department",
        "jobApplication.jobOpening.hiringManager",
        "interviewers",
        "interviewers.user",
        "createdBy"
    })
    Page<Interview> findAll(@Nullable Specification<Interview> spec, Pageable pageable);

    @EntityGraph(attributePaths = {
        "jobApplication",
        "jobApplication.candidate",
        "jobApplication.jobOpening",
        "jobApplication.jobOpening.department",
        "jobApplication.jobOpening.hiringManager",
        "interviewers",
        "interviewers.user",
        "createdBy"
    })
    Optional<Interview> findWithDetailsById(UUID id);

    @Query("""
        select count(i) > 0 from Interview i
        join i.interviewers iv
        where iv.id in :interviewerIds
          and i.status in :activeStatuses
          and i.scheduledStart < :scheduledEnd
          and i.scheduledEnd > :scheduledStart
        """)
    boolean existsInterviewerScheduleConflict(
        @Param("interviewerIds") Collection<UUID> interviewerIds,
        @Param("activeStatuses") Collection<InterviewStatus> activeStatuses,
        @Param("scheduledStart") OffsetDateTime scheduledStart,
        @Param("scheduledEnd") OffsetDateTime scheduledEnd
    );

    @Query("""
        select count(i) > 0 from Interview i
        join i.interviewers iv
        where iv.id in :interviewerIds
          and i.status in :activeStatuses
          and i.scheduledStart < :scheduledEnd
          and i.scheduledEnd > :scheduledStart
          and i.id <> :excludeId
        """)
    boolean existsInterviewerScheduleConflictExcludingId(
        @Param("interviewerIds") Collection<UUID> interviewerIds,
        @Param("activeStatuses") Collection<InterviewStatus> activeStatuses,
        @Param("scheduledStart") OffsetDateTime scheduledStart,
        @Param("scheduledEnd") OffsetDateTime scheduledEnd,
        @Param("excludeId") UUID excludeId
    );

    @Query("""
        select count(i) > 0 from Interview i
        where i.jobApplication.candidate.id = :candidateId
          and i.status in :activeStatuses
          and i.scheduledStart < :scheduledEnd
          and i.scheduledEnd > :scheduledStart
        """)
    boolean existsCandidateScheduleConflict(
        @Param("candidateId") UUID candidateId,
        @Param("activeStatuses") Collection<InterviewStatus> activeStatuses,
        @Param("scheduledStart") OffsetDateTime scheduledStart,
        @Param("scheduledEnd") OffsetDateTime scheduledEnd
    );

    @Query("""
        select count(i) > 0 from Interview i
        where i.jobApplication.candidate.id = :candidateId
          and i.status in :activeStatuses
          and i.scheduledStart < :scheduledEnd
          and i.scheduledEnd > :scheduledStart
          and i.id <> :excludeId
        """)
    boolean existsCandidateScheduleConflictExcludingId(
        @Param("candidateId") UUID candidateId,
        @Param("activeStatuses") Collection<InterviewStatus> activeStatuses,
        @Param("scheduledStart") OffsetDateTime scheduledStart,
        @Param("scheduledEnd") OffsetDateTime scheduledEnd,
        @Param("excludeId") UUID excludeId
    );

    long countByStatusInAndScheduledStartGreaterThanEqual(
        Collection<InterviewStatus> statuses,
        OffsetDateTime from
    );

    @Query("""
        select count(i) from Interview i
        join i.interviewers iv
        where iv.user.id = :userId
          and i.status in :statuses
          and i.scheduledStart >= :from
        """)
    long countUpcomingForInterviewerUser(
        @Param("userId") UUID userId,
        @Param("statuses") Collection<InterviewStatus> statuses,
        @Param("from") OffsetDateTime from
    );
}
