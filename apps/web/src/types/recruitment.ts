import type { EmploymentStatus, EmploymentType } from "./employee";

export type JobStatus = "DRAFT" | "OPEN" | "ON_HOLD" | "CLOSED" | "CANCELLED";
export type WorkMode = "ONSITE" | "REMOTE" | "HYBRID";
export type CandidateSource =
  | "DIRECT_APPLICATION"
  | "REFERRAL"
  | "JOB_PORTAL"
  | "LINKEDIN"
  | "CONSULTANCY"
  | "CAMPUS"
  | "OTHER";
export type RecruitmentStage =
  | "APPLIED"
  | "SCREENING"
  | "SHORTLISTED"
  | "INTERVIEW_SCHEDULED"
  | "INTERVIEW_IN_PROGRESS"
  | "SELECTED"
  | "OFFER_RELEASED"
  | "OFFER_ACCEPTED"
  | "OFFER_DECLINED"
  | "HIRED"
  | "REJECTED"
  | "WITHDRAWN";
export type InterviewType = "HR_SCREENING" | "TECHNICAL" | "MANAGERIAL" | "FINAL" | "OTHER";
export type InterviewStatus = "SCHEDULED" | "COMPLETED" | "CANCELLED" | "RESCHEDULED" | "NO_SHOW";
export type HiringRecommendation = "STRONG_HIRE" | "HIRE" | "HOLD" | "NO_HIRE";
export type OfferStatus =
  | "DRAFT"
  | "PENDING_APPROVAL"
  | "APPROVED"
  | "RELEASED"
  | "ACCEPTED"
  | "DECLINED"
  | "EXPIRED"
  | "WITHDRAWN";

export interface JobOpeningItem {
  id: string;
  jobCode: string;
  jobTitle: string;
  departmentId: string;
  departmentName: string;
  designation: string;
  employmentType: EmploymentType;
  workLocation: string;
  workMode: WorkMode;
  numberOfVacancies: number;
  filledVacancies: number;
  remainingVacancies: number;
  minimumExperience: number;
  maximumExperience: number;
  requiredSkills: string;
  qualifications: string | null;
  jobDescription: string;
  responsibilities: string | null;
  salaryRangeMinimum: number | null;
  salaryRangeMaximum: number | null;
  currency: string;
  hiringManagerId: string | null;
  hiringManagerName: string | null;
  recruiterId: string | null;
  recruiterName: string | null;
  applicationDeadline: string | null;
  status: JobStatus;
  publishedAt: string | null;
  closedAt: string | null;
  statusReason: string | null;
  applicationCount: number;
  createdByEmail: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface JobOpeningPayload {
  jobCode: string;
  jobTitle: string;
  departmentId: string;
  designation: string;
  employmentType: EmploymentType;
  workLocation: string;
  workMode: WorkMode;
  numberOfVacancies: number;
  minimumExperience: number;
  maximumExperience: number;
  requiredSkills: string;
  qualifications?: string;
  jobDescription: string;
  responsibilities?: string;
  salaryRangeMinimum?: number | null;
  salaryRangeMaximum?: number | null;
  currency?: string;
  hiringManagerId?: string | null;
  recruiterId?: string | null;
  applicationDeadline?: string | null;
}

export interface CandidateItem {
  id: string;
  candidateCode: string;
  firstName: string;
  lastName: string;
  fullName: string;
  email: string | null;
  phone: string | null;
  currentLocation: string | null;
  currentCompany: string | null;
  currentDesignation: string | null;
  totalExperience: number;
  relevantExperience: number;
  skills: string;
  qualifications: string | null;
  noticePeriodDays: number | null;
  expectedSalary: number | null;
  currency: string | null;
  source: CandidateSource;
  hasResume: boolean;
  resumeOriginalFilename: string | null;
  resumeContentType: string | null;
  resumeSizeBytes: number | null;
  resumeUploadedAt: string | null;
  resumeScanNote: string | null;
  archived: boolean;
  archivedAt: string | null;
  archiveReason: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CandidatePayload {
  candidateCode?: string;
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  currentLocation?: string;
  currentCompany?: string;
  currentDesignation?: string;
  totalExperience: number;
  relevantExperience: number;
  skills: string;
  qualifications?: string;
  noticePeriodDays?: number | null;
  expectedSalary?: number | null;
  currency?: string;
  source: CandidateSource;
}

export interface JobApplicationItem {
  id: string;
  candidateId: string;
  candidateCode: string;
  candidateName: string;
  candidateEmail: string | null;
  relevantExperience: number;
  skills: string;
  hasResume: boolean;
  jobOpeningId: string;
  jobCode: string;
  jobTitle: string;
  departmentId: string;
  departmentName: string;
  applicationDate: string;
  currentStage: RecruitmentStage;
  assignedRecruiterId: string | null;
  assignedRecruiterName: string | null;
  screeningNotes: string | null;
  rejectionReason: string | null;
  hiredEmployeeId: string | null;
  hiredEmployeeCode: string | null;
  hiredAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface StageHistoryItem {
  id: string;
  previousStage: RecruitmentStage | null;
  newStage: RecruitmentStage;
  changedByEmail: string | null;
  changedByName: string;
  reason: string | null;
  changedAt: string;
}

export interface InterviewItem {
  id: string;
  applicationId: string;
  candidateId: string;
  candidateCode: string;
  candidateName: string;
  jobOpeningId: string;
  jobCode: string;
  jobTitle: string;
  interviewRound: number;
  interviewType: InterviewType;
  scheduledStart: string;
  scheduledEnd: string;
  interviewers: Array<{
    employeeId: string;
    employeeCode: string;
    name: string;
    designation: string;
  }>;
  meetingLink: string | null;
  location: string | null;
  instructions: string | null;
  status: InterviewStatus;
  cancellationReason: string | null;
  rescheduleReason: string | null;
  feedbackCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface InterviewFeedbackItem {
  id: string;
  interviewId: string;
  interviewerEmployeeId: string;
  interviewerCode: string;
  interviewerName: string;
  technicalRating: number;
  communicationRating: number;
  relevantExperienceRating: number;
  roleSuitabilityRating: number;
  overallRating: number;
  strengths: string | null;
  improvementAreas: string | null;
  comments: string | null;
  recommendation: HiringRecommendation;
  submittedAt: string;
}

export interface JobOfferItem {
  id: string;
  applicationId: string;
  candidateId: string;
  candidateCode: string;
  candidateName: string;
  candidateEmail: string;
  jobOpeningId: string;
  jobCode: string;
  jobTitle: string;
  offerNumber: string;
  revisionNumber: number;
  designation: string;
  departmentId: string;
  departmentName: string;
  employmentType: EmploymentType;
  offeredAnnualCtc: number;
  offeredMonthlyGross: number;
  currency: string;
  proposedJoiningDate: string;
  offerExpiryDate: string;
  terms: string | null;
  status: OfferStatus;
  approvedByEmail: string | null;
  approvedAt: string | null;
  releasedAt: string | null;
  acceptedAt: string | null;
  declinedAt: string | null;
  withdrawnAt: string | null;
  withdrawalReason: string | null;
  decisionNotes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface HireCandidateResult {
  applicationId: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  employeeEmail: string;
  departmentName: string;
  designation: string;
  dateOfJoining: string;
  employmentStatus: EmploymentStatus;
  salaryAssigned: boolean;
  employeeSalaryId: string | null;
}

export interface RecruitmentSummary {
  openJobsCount: number;
  totalVacancies: number;
  filledVacancies: number;
  totalApplications: number;
  shortlistedCount: number;
  upcomingInterviewsCount: number;
  pendingOffersCount: number;
  acceptedOffersCount: number;
  hiredCount: number;
}

export interface PipelineReport {
  stageCounts: Record<RecruitmentStage, number>;
  jobStatusCounts: Record<JobStatus, number>;
  departmentApplications: Array<{
    departmentName: string;
    applicationCount: number;
    openVacancies: number;
    hiredCount: number;
  }>;
}

export interface HiringReport {
  totalInterviews: number;
  completedInterviews: number;
  interviewCompletionRatePercent: number;
  releasedOrDecidedOffers: number;
  acceptedOffers: number;
  offerAcceptanceRatePercent: number;
  totalVacancies: number;
  filledVacancies: number;
  vacancyFulfillmentRatePercent: number;
  averageTimeToHireDays: number | null;
  averageTimeToFillDays: number | null;
  timeToHireDefinition: string;
  timeToFillDefinition: string;
  monthlyHires: Array<{ month: string; hiresCount: number }>;
}

export interface SourcePerformance {
  source: CandidateSource;
  candidateCount: number;
  applicationCount: number;
  shortlistedOrBeyondCount: number;
  hiredCount: number;
}
