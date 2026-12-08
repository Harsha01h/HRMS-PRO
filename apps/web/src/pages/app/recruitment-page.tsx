import { useState } from "react";
import { ShieldCheck } from "lucide-react";
import { useAppSelector } from "@/app/hooks";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { selectCurrentUser } from "@/features/auth/selectors";
import {
  InterviewsWorkspaceTab,
  OffersAndHiringTab,
} from "@/features/recruitment/components/interviews-and-offers-tabs";
import {
  CandidatesTab,
  JobOpeningsTab,
} from "@/features/recruitment/components/jobs-and-candidates-tabs";
import { PipelineBoardTab } from "@/features/recruitment/components/pipeline-board-tab";
import { RecruitmentAnalyticsTab } from "@/features/recruitment/components/recruitment-analytics-tab";
import { useRecruitmentSummaryQuery } from "@/features/recruitment/hooks/use-recruitment";

type AtsTab = "pipeline" | "jobs" | "candidates" | "interviews" | "offers" | "analytics";

export function RecruitmentPage() {
  const user = useAppSelector(selectCurrentUser);
  const role = user?.role;
  const isSuperAdmin = role === "SUPER_ADMIN";
  const isHrOrSuperAdmin = role === "SUPER_ADMIN" || role === "HR_ADMIN";
  const isManager = role === "SENIOR_MANAGER";
  const isEmployee = role === "EMPLOYEE";

  const [tab, setTab] = useState<AtsTab>(
    isEmployee ? "interviews" : isManager ? "jobs" : "pipeline",
  );

  const summaryQuery = useRecruitmentSummaryQuery(isHrOrSuperAdmin);
  const sum = summaryQuery.data;

  const tabs: Array<{ key: AtsTab; label: string }> = isHrOrSuperAdmin
    ? [
        { key: "pipeline", label: "Pipeline Board" },
        { key: "jobs", label: "Job Openings" },
        { key: "candidates", label: "Candidates & Resumes" },
        { key: "interviews", label: "Interviews & Feedback" },
        { key: "offers", label: "Offers & Onboarding" },
        { key: "analytics", label: "Hiring Analytics" },
      ]
    : isManager
      ? [
          { key: "jobs", label: "Assigned Requisitions" },
          { key: "pipeline", label: "Scoped Pipeline" },
          { key: "interviews", label: "Interviews & Feedback" },
        ]
      : [{ key: "interviews", label: "My Assigned Interviews" }];

  return (
    <div className="space-y-6">
      <PageHeader
        actions={
          <Badge variant="outline" className="gap-1.5">
            <ShieldCheck className="h-3.5 w-3.5 text-primary" />
            {isSuperAdmin
              ? "Full ATS & Offer Approval Authority"
              : isHrOrSuperAdmin
                ? "HR Recruitment Operations"
                : isManager
                  ? "Hiring Manager Scoped Access"
                  : "Interviewer Panel Access"}
          </Badge>
        }
        description={
          isHrOrSuperAdmin
            ? "Manage job openings, candidates, secure resumes, interview panels, offer approvals, and employee onboarding conversions."
            : isManager
              ? "Review candidates and submit interview evaluations for requisitions assigned to your team."
              : "Review your assigned interview schedule and submit evaluation scorecards."
        }
        eyebrow="Talent Acquisition"
        title="Recruitment & Applicant Tracking"
      />

      {isHrOrSuperAdmin && sum ? (
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4 xl:grid-cols-8">
          <KpiChip label="Open Jobs" value={sum.openJobsCount} />
          <KpiChip label="Total Vacancies" value={sum.totalVacancies} />
          <KpiChip label="Applications" value={sum.totalApplications} />
          <KpiChip label="Shortlisted" value={sum.shortlistedCount} />
          <KpiChip label="Interviews" value={sum.upcomingInterviewsCount} />
          <KpiChip label="Pending Offers" value={sum.pendingOffersCount} />
          <KpiChip label="Accepted" value={sum.acceptedOffersCount} />
          <KpiChip label="Hired" value={sum.hiredCount} />
        </div>
      ) : null}

      {tabs.length > 1 ? (
        <div className="flex flex-wrap gap-2 border-b border-border pb-3">
          {tabs.map((item) => (
            <button
              key={item.key}
              type="button"
              onClick={() => setTab(item.key)}
              className={`rounded-lg px-3.5 py-2 text-sm font-medium transition ${
                tab === item.key
                  ? "bg-primary text-primary-foreground shadow-sm"
                  : "bg-card text-muted-foreground hover:bg-accent hover:text-foreground"
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>
      ) : null}

      {!isEmployee && tab === "pipeline" ? <PipelineBoardTab /> : null}
      {!isEmployee && tab === "jobs" ? (
        <JobOpeningsTab isHrOrSuperAdmin={isHrOrSuperAdmin} />
      ) : null}
      {isHrOrSuperAdmin && tab === "candidates" ? <CandidatesTab /> : null}
      {tab === "interviews" ? (
        <InterviewsWorkspaceTab
          isEmployeeOnly={isEmployee}
          isHrOrSuperAdmin={isHrOrSuperAdmin}
        />
      ) : null}
      {isHrOrSuperAdmin && tab === "offers" ? (
        <OffersAndHiringTab isSuperAdmin={isSuperAdmin} />
      ) : null}
      {isHrOrSuperAdmin && tab === "analytics" ? <RecruitmentAnalyticsTab /> : null}
    </div>
  );
}

function KpiChip({ label, value }: { label: string; value: number }) {
  return (
    <Card>
      <CardContent className="p-3.5">
        <div className="text-[11px] font-medium uppercase tracking-wider text-muted-foreground">
          {label}
        </div>
        <div className="mt-1 text-2xl font-bold text-foreground">{value}</div>
      </CardContent>
    </Card>
  );
}
