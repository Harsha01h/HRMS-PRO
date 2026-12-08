package com.hrmspro.modules.recruitment.repository;

import com.hrmspro.modules.recruitment.domain.RecruitmentStageHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecruitmentStageHistoryRepository extends JpaRepository<RecruitmentStageHistory, UUID> {

    @EntityGraph(attributePaths = {"changedBy"})
    List<RecruitmentStageHistory> findByJobApplication_IdOrderByChangedAtAsc(UUID jobApplicationId);
}
