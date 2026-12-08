package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import java.util.List;
import java.util.Map;

public record PipelineReportResponse(
    Map<RecruitmentStage, Long> stageCounts,
    Map<JobStatus, Long> jobStatusCounts,
    List<DepartmentCount> departmentApplications
) {
    public record DepartmentCount(
        String departmentName,
        long applicationCount,
        long openVacancies,
        long hiredCount
    ) {
    }
}
