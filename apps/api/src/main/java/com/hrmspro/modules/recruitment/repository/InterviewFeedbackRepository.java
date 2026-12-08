package com.hrmspro.modules.recruitment.repository;

import com.hrmspro.modules.recruitment.domain.InterviewFeedback;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewFeedbackRepository extends JpaRepository<InterviewFeedback, UUID> {

    @EntityGraph(attributePaths = {"interviewer", "interviewer.user"})
    List<InterviewFeedback> findByInterview_IdOrderBySubmittedAtDesc(UUID interviewId);

    Optional<InterviewFeedback> findByInterview_IdAndInterviewer_Id(UUID interviewId, UUID interviewerId);

    boolean existsByInterview_IdAndInterviewer_Id(UUID interviewId, UUID interviewerId);
}
