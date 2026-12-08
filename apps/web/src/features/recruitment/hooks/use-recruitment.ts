import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { recruitmentApi } from "@/features/recruitment/api/recruitment-api";
import type {
  CandidatePayload,
  CandidateSource,
  HiringRecommendation,
  InterviewStatus,
  InterviewType,
  JobOpeningPayload,
  JobStatus,
  OfferStatus,
  RecruitmentStage,
} from "@/types/recruitment";
import type { EmploymentType } from "@/types/employee";

export const recruitmentKeys = {
  all: ["recruitment"] as const,
  summary: () => [...recruitmentKeys.all, "summary"] as const,
  jobs: (params: Record<string, unknown>) => [...recruitmentKeys.all, "jobs", params] as const,
  candidates: (params: Record<string, unknown>) => [...recruitmentKeys.all, "candidates", params] as const,
  applications: (params: Record<string, unknown>) => [...recruitmentKeys.all, "applications", params] as const,
  appHistory: (id: string) => [...recruitmentKeys.all, "app-history", id] as const,
  interviews: (params: Record<string, unknown>) => [...recruitmentKeys.all, "interviews", params] as const,
  myInterviews: (page: number) => [...recruitmentKeys.all, "my-interviews", page] as const,
  feedback: (interviewId: string) => [...recruitmentKeys.all, "feedback", interviewId] as const,
  offers: (params: Record<string, unknown>) => [...recruitmentKeys.all, "offers", params] as const,
  pipelineReport: (from?: string, to?: string) => [...recruitmentKeys.all, "pipeline-report", from, to] as const,
  hiringReport: (from?: string, to?: string) => [...recruitmentKeys.all, "hiring-report", from, to] as const,
  sourcePerformance: () => [...recruitmentKeys.all, "source-performance"] as const,
};

export function useRecruitmentSummaryQuery(enabled = true) {
  return useQuery({
    queryKey: recruitmentKeys.summary(),
    queryFn: () => recruitmentApi.getSummary(),
    enabled,
  });
}

export function useJobsQuery(
  params: { search?: string; departmentId?: string; status?: JobStatus; page: number; size: number },
  enabled = true,
) {
  return useQuery({
    queryKey: recruitmentKeys.jobs(params),
    queryFn: () => recruitmentApi.listJobs(params),
    enabled,
  });
}

export function useSaveJobMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id?: string; payload: JobOpeningPayload }) =>
      id ? recruitmentApi.updateJob(id, payload) : recruitmentApi.createJob(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
      qc.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });
}

export function useUpdateJobStatusMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, status, reason }: { id: string; status: JobStatus; reason?: string }) =>
      recruitmentApi.updateJobStatus(id, status, reason),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
      qc.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });
}

export function useCandidatesQuery(
  params: {
    search?: string;
    skill?: string;
    minExperience?: number;
    source?: CandidateSource;
    page: number;
    size: number;
  },
  enabled = true,
) {
  return useQuery({
    queryKey: recruitmentKeys.candidates(params),
    queryFn: () => recruitmentApi.listCandidates(params),
    enabled,
  });
}

export function useSaveCandidateMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id?: string; payload: CandidatePayload }) =>
      id ? recruitmentApi.updateCandidate(id, payload) : recruitmentApi.createCandidate(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
    },
  });
}

export function useUploadResumeMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ candidateId, file }: { candidateId: string; file: File }) =>
      recruitmentApi.uploadResume(candidateId, file),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
    },
  });
}

export function useApplicationsQuery(
  params: { jobOpeningId?: string; stage?: RecruitmentStage; search?: string; page: number; size: number },
  enabled = true,
) {
  return useQuery({
    queryKey: recruitmentKeys.applications(params),
    queryFn: () => recruitmentApi.listApplications(params),
    enabled,
  });
}

export function useCreateApplicationMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: { candidateId: string; jobOpeningId: string; screeningNotes?: string }) =>
      recruitmentApi.createApplication(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
      qc.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });
}

export function useChangeStageMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      targetStage,
      reason,
      screeningNotes,
    }: {
      id: string;
      targetStage: RecruitmentStage;
      reason?: string;
      screeningNotes?: string;
    }) => recruitmentApi.changeStage(id, targetStage, reason, screeningNotes),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
      qc.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });
}

export function useApplicationHistoryQuery(applicationId: string | null) {
  return useQuery({
    queryKey: recruitmentKeys.appHistory(applicationId ?? ""),
    queryFn: () => recruitmentApi.getApplicationHistory(applicationId!),
    enabled: Boolean(applicationId),
  });
}

export function useInterviewsQuery(
  params: { applicationId?: string; status?: InterviewStatus; page: number; size: number },
  enabled = true,
) {
  return useQuery({
    queryKey: recruitmentKeys.interviews(params),
    queryFn: () => recruitmentApi.listInterviews(params),
    enabled,
  });
}

export function useMyInterviewsQuery(page = 0, enabled = true) {
  return useQuery({
    queryKey: recruitmentKeys.myInterviews(page),
    queryFn: () => recruitmentApi.listMyInterviews(page, 20),
    enabled,
  });
}

export function useScheduleInterviewMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: {
      applicationId: string;
      interviewRound: number;
      interviewType: InterviewType;
      scheduledStart: string;
      scheduledEnd: string;
      interviewerIds: string[];
      meetingLink?: string;
      location?: string;
      instructions?: string;
    }) => recruitmentApi.scheduleInterview(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
      qc.invalidateQueries({ queryKey: ["notifications"] });
      qc.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });
}

export function useCancelInterviewMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) => recruitmentApi.cancelInterview(id, reason),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
      qc.invalidateQueries({ queryKey: ["notifications"] });
    },
  });
}

export function useInterviewFeedbackQuery(interviewId: string | null) {
  return useQuery({
    queryKey: recruitmentKeys.feedback(interviewId ?? ""),
    queryFn: () => recruitmentApi.listFeedback(interviewId!),
    enabled: Boolean(interviewId),
  });
}

export function useSubmitFeedbackMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      interviewId,
      payload,
    }: {
      interviewId: string;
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
      };
    }) => recruitmentApi.submitFeedback(interviewId, payload),
    onSuccess: (_d, vars) => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.feedback(vars.interviewId) });
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
    },
  });
}

export function useOffersQuery(params: { status?: OfferStatus; page: number; size: number }, enabled = true) {
  return useQuery({
    queryKey: recruitmentKeys.offers(params),
    queryFn: () => recruitmentApi.listOffers(params),
    enabled,
  });
}

export function useCreateOfferMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: {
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
    }) => recruitmentApi.createOffer(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
      qc.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });
}

export function useOfferActionMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      offerId,
      action,
      notes,
    }: {
      offerId: string;
      action: "submit" | "approve" | "release" | "accept" | "decline" | "withdraw";
      notes?: string;
    }) => recruitmentApi.offerAction(offerId, action, notes),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
      qc.invalidateQueries({ queryKey: ["notifications"] });
      qc.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });
}

export function useHireCandidateMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      applicationId,
      payload,
    }: {
      applicationId: string;
      payload: {
        employeeCode?: string;
        reportingManagerId?: string;
        dateOfJoining?: string;
        workLocation?: string;
        createSalaryAssignment?: boolean;
        salaryStructureId?: string;
        overrideVacancyLimitReason?: string;
      };
    }) => recruitmentApi.hireCandidate(applicationId, payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: recruitmentKeys.all });
      qc.invalidateQueries({ queryKey: ["employees"] });
      qc.invalidateQueries({ queryKey: ["dashboard"] });
      qc.invalidateQueries({ queryKey: ["notifications"] });
    },
  });
}

export function usePipelineReportQuery(enabled = true) {
  return useQuery({
    queryKey: recruitmentKeys.pipelineReport(),
    queryFn: () => recruitmentApi.getPipelineReport(),
    enabled,
  });
}

export function useHiringReportQuery(enabled = true) {
  return useQuery({
    queryKey: recruitmentKeys.hiringReport(),
    queryFn: () => recruitmentApi.getHiringReport(),
    enabled,
  });
}

export function useSourcePerformanceQuery(enabled = true) {
  return useQuery({
    queryKey: recruitmentKeys.sourcePerformance(),
    queryFn: () => recruitmentApi.getSourcePerformance(),
    enabled,
  });
}
