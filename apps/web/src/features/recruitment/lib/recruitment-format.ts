import type {
  InterviewStatus,
  JobStatus,
  OfferStatus,
  RecruitmentStage,
} from "@/types/recruitment";

export function getJobStatusVariant(status: JobStatus) {
  switch (status) {
    case "OPEN":
      return "success";
    case "ON_HOLD":
      return "warning";
    case "CANCELLED":
    case "CLOSED":
      return "danger";
    default:
      return "default";
  }
}

export function getStageVariant(stage: RecruitmentStage) {
  switch (stage) {
    case "HIRED":
    case "OFFER_ACCEPTED":
    case "SELECTED":
      return "success";
    case "SHORTLISTED":
    case "INTERVIEW_SCHEDULED":
    case "INTERVIEW_IN_PROGRESS":
    case "OFFER_RELEASED":
      return "warning";
    case "REJECTED":
    case "WITHDRAWN":
    case "OFFER_DECLINED":
      return "danger";
    default:
      return "default";
  }
}

export function getInterviewStatusVariant(status: InterviewStatus) {
  switch (status) {
    case "COMPLETED":
      return "success";
    case "RESCHEDULED":
    case "SCHEDULED":
      return "warning";
    case "CANCELLED":
    case "NO_SHOW":
      return "danger";
    default:
      return "default";
  }
}

export function getOfferStatusVariant(status: OfferStatus) {
  switch (status) {
    case "ACCEPTED":
    case "APPROVED":
      return "success";
    case "PENDING_APPROVAL":
    case "RELEASED":
      return "warning";
    case "DECLINED":
    case "EXPIRED":
    case "WITHDRAWN":
      return "danger";
    default:
      return "default";
  }
}

export function formatStageLabel(stage: RecruitmentStage) {
  return stage.replace(/_/g, " ");
}
