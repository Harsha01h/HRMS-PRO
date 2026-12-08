import { apiClient } from "@/lib/api-client";
import type { PageResult } from "@/types/payroll";
import type {
  CandidateItem,
  CandidatePayload,
  CandidateSource,
  HireCandidateResult,
  HiringRecommendation,
  HiringReport,
  InterviewFeedbackItem,
  InterviewItem,
  InterviewStatus,
  InterviewType,
  JobApplicationItem,
  JobOfferItem,
  JobOpeningItem,
  JobOpeningPayload,
  JobStatus,
  OfferStatus,
  PipelineReport,
  RecruitmentStage,
  RecruitmentSummary,
  SourcePerformance,
  StageHistoryItem,
} from "@/types/recruitment";
import type { EmploymentType } from "@/types/employee";

export const recruitmentApi = {
  async getSummary() {
    const res = await apiClient.get<RecruitmentSummary>("/recruitment/summary");
    return res.data;
  },

  async listJobs(params: { search?: string; departmentId?: string; status?: JobStatus; page: number; size: number }) {
    const res = await apiClient.get<PageResult<JobOpeningItem>>("/recruitment/jobs", {
      params: {
        search: params.search?.trim() || undefined,
        departmentId: params.departmentId || undefined,
        status: params.status || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return res.data;
  },

  async createJob(payload: JobOpeningPayload) {
    const res = await apiClient.post<JobOpeningItem>("/recruitment/jobs", payload);
    return res.data;
  },

  async updateJob(id: string, payload: JobOpeningPayload) {
    const res = await apiClient.put<JobOpeningItem>(`/recruitment/jobs/${id}`, payload);
    return res.data;
  },

  async updateJobStatus(id: string, status: JobStatus, reason?: string) {
    const res = await apiClient.patch<JobOpeningItem>(`/recruitment/jobs/${id}/status`, {
      status,
      reason: reason?.trim() || undefined,
    });
    return res.data;
  },

  async listCandidates(params: {
    search?: string;
    skill?: string;
    minExperience?: number;
    source?: CandidateSource;
    includeArchived?: boolean;
    page: number;
    size: number;
  }) {
    const res = await apiClient.get<PageResult<CandidateItem>>("/recruitment/candidates", {
      params: {
        search: params.search?.trim() || undefined,
        skill: params.skill?.trim() || undefined,
        minExperience: params.minExperience ?? undefined,
        source: params.source || undefined,
        includeArchived: params.includeArchived ?? false,
        page: params.page,
        size: params.size,
      },
    });
    return res.data;
  },

  async createCandidate(payload: CandidatePayload) {
    const res = await apiClient.post<CandidateItem>("/recruitment/candidates", payload);
    return res.data;
  },

  async updateCandidate(id: string, payload: CandidatePayload) {
    const res = await apiClient.put<CandidateItem>(`/recruitment/candidates/${id}`, payload);
    return res.data;
  },

  async uploadResume(candidateId: string, file: File) {
    const form = new FormData();
    form.append("file", file);
    const res = await apiClient.post<CandidateItem>(`/recruitment/candidates/${candidateId}/resume`, form, {
      headers: { "Content-Type": "multipart/form-data" },
    });
    return res.data;
  },

  async downloadResume(candidateId: string) {
    const res = await apiClient.get<Blob>(`/recruitment/candidates/${candidateId}/resume`, {
      responseType: "blob",
    });
    return res.data;
  },

  async listCandidateApplications(candidateId: string) {
    const res = await apiClient.get<JobApplicationItem[]>(`/recruitment/candidates/${candidateId}/applications`);
    return res.data;
  },

  async createApplication(payload: {
    candidateId: string;
    jobOpeningId: string;
    assignedRecruiterId?: string;
    screeningNotes?: string;
  }) {
    const res = await apiClient.post<JobApplicationItem>("/recruitment/applications", payload);
    return res.data;
  },

  async listApplications(params: {
    jobOpeningId?: string;
    stage?: RecruitmentStage;
    search?: string;
    page: number;
    size: number;
  }) {
    const res = await apiClient.get<PageResult<JobApplicationItem>>("/recruitment/applications", {
      params: {
        jobOpeningId: params.jobOpeningId || undefined,
        stage: params.stage || undefined,
        search: params.search?.trim() || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return res.data;
  },

  async changeStage(id: string, targetStage: RecruitmentStage, reason?: string, screeningNotes?: string) {
    const res = await apiClient.patch<JobApplicationItem>(`/recruitment/applications/${id}/stage`, {
      targetStage,
      reason: reason?.trim() || undefined,
      screeningNotes: screeningNotes?.trim() || undefined,
    });
    return res.data;
  },

  async getApplicationHistory(id: string) {
    const res = await apiClient.get<StageHistoryItem[]>(`/recruitment/applications/${id}/history`);
    return res.data;
  },

  async hireCandidate(
    applicationId: string,
    payload: {
      employeeCode?: string;
      reportingManagerId?: string;
      dateOfJoining?: string;
      workLocation?: string;
      createSalaryAssignment?: boolean;
      salaryStructureId?: string;
      overrideVacancyLimitReason?: string;
    },
  ) {
    const res = await apiClient.post<HireCandidateResult>(`/recruitment/applications/${applicationId}/hire`, payload);
    return res.data;
  },

  async listInterviews(params: { applicationId?: string; status?: InterviewStatus; page: number; size: number }) {
    const res = await apiClient.get<PageResult<InterviewItem>>("/recruitment/interviews", {
      params: {
        applicationId: params.applicationId || undefined,
        status: params.status || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return res.data;
  },

  async listMyInterviews(page = 0, size = 20) {
    const res = await apiClient.get<PageResult<InterviewItem>>("/recruitment/interviews/my", {
      params: { page, size },
    });
    return res.data;
  },

  async scheduleInterview(payload: {
    applicationId: string;
    interviewRound: number;
    interviewType: InterviewType;
    scheduledStart: string;
    scheduledEnd: string;
    interviewerIds: string[];
    meetingLink?: string;
    location?: string;
    instructions?: string;
  }) {
    const res = await apiClient.post<InterviewItem>("/recruitment/interviews", payload);
    return res.data;
  },

  async cancelInterview(id: string, reason: string) {
    const res = await apiClient.post<InterviewItem>(`/recruitment/interviews/${id}/cancel`, { reason });
    return res.data;
  },

  async listFeedback(interviewId: string) {
    const res = await apiClient.get<InterviewFeedbackItem[]>(`/recruitment/interviews/${interviewId}/feedback`);
    return res.data;
  },

  async submitFeedback(
    interviewId: string,
    payload: {
      technicalRating: number;
      communicationRating: number;
      relevantExperienceRating: number;
      roleSuitabilityRating: number;
      overallRating: number;
      strengths?: string;
      improvementAreas?: string;
      comments?: string;
      recommendation: HiringRecommendation;
    },
  ) {
    const res = await apiClient.post<InterviewFeedbackItem>(`/recruitment/interviews/${interviewId}/feedback`, payload);
    return res.data;
  },

  async listOffers(params: { status?: OfferStatus; applicationId?: string; page: number; size: number }) {
    const res = await apiClient.get<PageResult<JobOfferItem>>("/recruitment/offers", {
      params: {
        status: params.status || undefined,
        applicationId: params.applicationId || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return res.data;
  },

  async createOffer(payload: {
    applicationId: string;
    designation: string;
    departmentId: string;
    employmentType: EmploymentType;
    offeredAnnualCtc: number;
    offeredMonthlyGross: number;
    currency?: string;
    proposedJoiningDate: string;
    offerExpiryDate: string;
    terms?: string;
  }) {
    const res = await apiClient.post<JobOfferItem>("/recruitment/offers", payload);
    return res.data;
  },

  async offerAction(
    offerId: string,
    action: "submit" | "approve" | "release" | "accept" | "decline" | "withdraw",
    notes?: string,
  ) {
    const res = await apiClient.post<JobOfferItem>(
      `/recruitment/offers/${offerId}/${action}`,
      action === "submit" ? undefined : { notes: notes?.trim() || undefined },
    );
    return res.data;
  },

  async downloadOfferPdf(offerId: string) {
    const res = await apiClient.get<Blob>(`/recruitment/offers/${offerId}/download`, {
      responseType: "blob",
    });
    return res.data;
  },

  async getPipelineReport(startDate?: string, endDate?: string) {
    const res = await apiClient.get<PipelineReport>("/recruitment/reports/pipeline", {
      params: { startDate: startDate || undefined, endDate: endDate || undefined },
    });
    return res.data;
  },

  async getHiringReport(startDate?: string, endDate?: string) {
    const res = await apiClient.get<HiringReport>("/recruitment/reports/hiring", {
      params: { startDate: startDate || undefined, endDate: endDate || undefined },
    });
    return res.data;
  },

  async getSourcePerformance() {
    const res = await apiClient.get<SourcePerformance[]>("/recruitment/reports/source-performance");
    return res.data;
  },

  async exportCsv(startDate?: string, endDate?: string) {
    const res = await apiClient.get<Blob>("/recruitment/reports/export-csv", {
      params: { startDate: startDate || undefined, endDate: endDate || undefined },
      responseType: "blob",
    });
    return res.data;
  },
};
