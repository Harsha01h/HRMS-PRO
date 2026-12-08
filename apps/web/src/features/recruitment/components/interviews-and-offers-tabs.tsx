import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { useNavigate } from "react-router-dom";
import {
  CalendarClock,
  CheckCircle2,
  Download,
  FileSignature,
  MessageSquarePlus,
  Plus,
  Send,
  UserCheck,
  XCircle,
} from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { DataGrid, type DataGridColumn } from "@/components/ui/data-grid";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { EmptyState } from "@/components/ui/empty-state";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Pagination } from "@/components/ui/pagination";
import { departmentsApi } from "@/features/departments/api/departments-api";
import { extractApiError } from "@/features/departments/lib/api-error";
import { employeesApi } from "@/features/employees/api/employees-api";
import { useSalaryStructuresQuery } from "@/features/payroll/hooks/use-payroll";
import { formatCurrency, triggerBlobDownload } from "@/features/payroll/lib/payroll-format";
import { recruitmentApi } from "@/features/recruitment/api/recruitment-api";
import {
  useApplicationsQuery,
  useCancelInterviewMutation,
  useCreateOfferMutation,
  useHireCandidateMutation,
  useInterviewFeedbackQuery,
  useInterviewsQuery,
  useMyInterviewsQuery,
  useOfferActionMutation,
  useOffersQuery,
  useScheduleInterviewMutation,
  useSubmitFeedbackMutation,
} from "@/features/recruitment/hooks/use-recruitment";
import {
  getInterviewStatusVariant,
  getOfferStatusVariant,
} from "@/features/recruitment/lib/recruitment-format";
import type { EmploymentType } from "@/types/employee";
import type {
  HiringRecommendation,
  HireCandidateResult,
  InterviewItem,
  InterviewType,
  JobApplicationItem,
  JobOfferItem,
} from "@/types/recruitment";

export function InterviewsWorkspaceTab({
  isEmployeeOnly,
  isHrOrSuperAdmin,
}: {
  isEmployeeOnly: boolean;
  isHrOrSuperAdmin: boolean;
}) {
  const [page, setPage] = useState(0);
  const [scheduleOpen, setScheduleOpen] = useState(false);
  const [appId, setAppId] = useState("");
  const [round, setRound] = useState("1");
  const [interviewType, setInterviewType] = useState<InterviewType>("TECHNICAL");
  const [startLocal, setStartLocal] = useState(() => {
    const d = new Date(Date.now() + 86400000);
    d.setHours(11, 0, 0, 0);
    return d.toISOString().slice(0, 16);
  });
  const [durationMins, setDurationMins] = useState("60");
  const [interviewerId, setInterviewerId] = useState("");
  const [meetingLink, setMeetingLink] = useState("https://meet.company.internal/panel-1");
  const [location, setLocation] = useState("");
  const [instructions, setInstructions] = useState("Focus on system design and problem solving.");

  const [selectedInterview, setSelectedInterview] = useState<InterviewItem | null>(null);
  const [techRating, setTechRating] = useState("4");
  const [commRating, setCommRating] = useState("4");
  const [relExpRating, setRelExpRating] = useState("4");
  const [fitRating, setFitRating] = useState("4");
  const [overallRating, setOverallRating] = useState("4");
  const [strengths, setStrengths] = useState("");
  const [improvements, setImprovements] = useState("");
  const [comments, setComments] = useState("");
  const [recommendation, setRecommendation] = useState<HiringRecommendation>("HIRE");

  const allInterviewsQuery = useInterviewsQuery({ page, size: 10 }, !isEmployeeOnly);
  const myInterviewsQuery = useMyInterviewsQuery(page, isEmployeeOnly);
  const appsQuery = useApplicationsQuery({ page: 0, size: 100 }, isHrOrSuperAdmin);
  const empsQuery = useQuery({
    queryKey: ["recruitment", "active-interviewers"],
    queryFn: () =>
      employeesApi.list({
        employmentStatus: "ACTIVE",
        page: 0,
        size: 100,
        sortBy: "employeeCode",
        sortDir: "asc",
      }),
    enabled: isHrOrSuperAdmin,
  });
  const feedbackQuery = useInterviewFeedbackQuery(selectedInterview?.id ?? null);

  const scheduleMutation = useScheduleInterviewMutation();
  const cancelMutation = useCancelInterviewMutation();
  const submitFeedbackMutation = useSubmitFeedbackMutation();

  const activeQuery = isEmployeeOnly ? myInterviewsQuery : allInterviewsQuery;
  const rows = activeQuery.data?.items ?? [];

  async function handleSchedule(e: React.FormEvent) {
    e.preventDefault();
    if (!appId || !interviewerId) {
      toast.error("Select both an application and an active interviewer.");
      return;
    }
    const startDate = new Date(startLocal);
    const endDate = new Date(startDate.getTime() + (Number(durationMins) || 60) * 60000);
    try {
      await scheduleMutation.mutateAsync({
        applicationId: appId,
        interviewRound: Number(round) || 1,
        interviewType,
        scheduledStart: startDate.toISOString(),
        scheduledEnd: endDate.toISOString(),
        interviewerIds: [interviewerId],
        meetingLink,
        location,
        instructions,
      });
      toast.success("Interview scheduled and notifications dispatched.");
      setScheduleOpen(false);
    } catch (err) {
      toast.error(extractApiError(err, "Unable to schedule interview.").message);
    }
  }

  async function handleFeedbackSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!selectedInterview) return;
    try {
      await submitFeedbackMutation.mutateAsync({
        interviewId: selectedInterview.id,
        payload: {
          technicalRating: Number(techRating),
          communicationRating: Number(commRating),
          relevantExperienceRating: Number(relExpRating),
          roleSuitabilityRating: Number(fitRating),
          overallRating: Number(overallRating),
          strengths,
          improvementAreas: improvements,
          comments,
          recommendation,
        },
      });
      toast.success("Interview feedback submitted.");
      setSelectedInterview(null);
      setStrengths("");
      setImprovements("");
      setComments("");
    } catch (err) {
      toast.error(extractApiError(err, "Unable to submit feedback.").message);
    }
  }

  const columns: DataGridColumn<InterviewItem>[] = [
    {
      key: "cand",
      header: "Candidate & Role",
      render: (r) => (
        <div>
          <div className="font-semibold text-foreground">{r.candidateName}</div>
          <div className="text-xs text-muted-foreground">
            Round {r.interviewRound} ({r.interviewType}) • {r.jobTitle}
          </div>
        </div>
      ),
    },
    {
      key: "when",
      header: "Schedule",
      render: (r) => (
        <div className="text-xs">
          <div className="font-medium text-foreground">
            {new Date(r.scheduledStart).toLocaleString()}
          </div>
          <div className="text-muted-foreground">
            Panel: {r.interviewers.map((i) => i.name).join(", ") || "—"}
          </div>
        </div>
      ),
    },
    {
      key: "status",
      header: "Status",
      render: (r) => (
        <div className="space-y-1">
          <Badge variant={getInterviewStatusVariant(r.status)}>{r.status}</Badge>
          <div className="text-[11px] text-muted-foreground">{r.feedbackCount} feedback(s)</div>
        </div>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (r) => (
        <div className="flex flex-wrap gap-1.5">
          <Button size="sm" variant="outline" onClick={() => setSelectedInterview(r)}>
            <MessageSquarePlus className="mr-1 h-3.5 w-3.5" />
            Feedback
          </Button>
          {isHrOrSuperAdmin && r.status !== "CANCELLED" && r.status !== "COMPLETED" ? (
            <Button
              size="sm"
              variant="danger"
              onClick={async () => {
                const reason = window.prompt("Enter cancellation reason:") ?? "";
                if (!reason.trim()) return;
                try {
                  await cancelMutation.mutateAsync({ id: r.id, reason });
                  toast.success("Interview cancelled.");
                } catch (err) {
                  toast.error(extractApiError(err, "Failed to cancel interview.").message);
                }
              }}
            >
              <XCircle className="mr-1 h-3.5 w-3.5" />
              Cancel
            </Button>
          ) : null}
        </div>
      ),
    },
  ];

  return (
    <Card>
      <CardHeader>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <CardTitle>
              {isEmployeeOnly ? "My Assigned Interviews" : "Interview Schedule & Scorecards"}
            </CardTitle>
            <CardDescription>
              {isEmployeeOnly
                ? "View interviews assigned to you and submit your evaluation feedback."
                : "Manual meeting links & rooms (external calendar sync is not connected). Conflict detection active."}
            </CardDescription>
          </div>
          {isHrOrSuperAdmin ? (
            <Button
              onClick={() => {
                const firstApp = (appsQuery.data?.items ?? []).find(
                  (a) => a.currentStage !== "HIRED" && a.currentStage !== "REJECTED",
                );
                setAppId(firstApp?.id ?? "");
                setInterviewerId(empsQuery.data?.items?.[0]?.id ?? "");
                setScheduleOpen(true);
              }}
            >
              <Plus className="mr-1.5 h-4 w-4" />
              Schedule Interview
            </Button>
          ) : null}
        </div>
      </CardHeader>
      <CardContent className="space-y-4">
        <DataGrid
          columns={columns}
          emptyState={
            <EmptyState
              description={
                isEmployeeOnly
                  ? "No interviews are currently assigned to your panel."
                  : "Schedule panel interviews directly from eligible applications."
              }
              icon={CalendarClock}
              title="No interviews scheduled"
            />
          }
          getRowKey={(r) => r.id}
          rows={rows}
        />

        {activeQuery.data && activeQuery.data.totalPages > 1 ? (
          <Pagination
            onNext={() => setPage((p) => p + 1)}
            onPrevious={() => setPage((p) => Math.max(0, p - 1))}
            page={activeQuery.data.page + 1}
            totalPages={activeQuery.data.totalPages}
          />
        ) : null}
      </CardContent>

      <Dialog open={scheduleOpen} onOpenChange={setScheduleOpen}>
        <DialogContent className="max-w-lg">
          <DialogHeader>
            <DialogTitle>Schedule Panel Interview</DialogTitle>
            <DialogDescription>
              Overlapping candidate and interviewer time slots are blocked automatically.
            </DialogDescription>
          </DialogHeader>
          <form className="space-y-3" onSubmit={handleSchedule}>
            <div>
              <Label>Candidate Application</Label>
              <select
                className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                required
                value={appId}
                onChange={(e) => setAppId(e.target.value)}
              >
                <option value="">Select application...</option>
                {(appsQuery.data?.items ?? [])
                  .filter((a) => !["HIRED", "REJECTED", "WITHDRAWN"].includes(a.currentStage))
                  .map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.candidateName} — {a.jobTitle} ({a.currentStage})
                    </option>
                  ))}
              </select>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Round</Label>
                <Input min="1" required type="number" value={round} onChange={(e) => setRound(e.target.value)} />
              </div>
              <div>
                <Label>Type</Label>
                <select
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                  value={interviewType}
                  onChange={(e) => setInterviewType(e.target.value as InterviewType)}
                >
                  <option value="HR_SCREENING">HR Screening</option>
                  <option value="TECHNICAL">Technical</option>
                  <option value="MANAGERIAL">Managerial</option>
                  <option value="FINAL">Final</option>
                </select>
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Start Date/Time</Label>
                <Input required type="datetime-local" value={startLocal} onChange={(e) => setStartLocal(e.target.value)} />
              </div>
              <div>
                <Label>Duration (mins)</Label>
                <Input min="15" required type="number" value={durationMins} onChange={(e) => setDurationMins(e.target.value)} />
              </div>
            </div>
            <div>
              <Label>Assigned Interviewer</Label>
              <select
                className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                required
                value={interviewerId}
                onChange={(e) => setInterviewerId(e.target.value)}
              >
                <option value="">Select active employee...</option>
                {(empsQuery.data?.items ?? []).map((emp) => (
                  <option key={emp.id} value={emp.id}>
                    {emp.employeeCode} — {emp.firstName} {emp.lastName} ({emp.designation})
                  </option>
                ))}
              </select>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Meeting Link (optional)</Label>
                <Input value={meetingLink} onChange={(e) => setMeetingLink(e.target.value)} />
              </div>
              <div>
                <Label>Location (optional)</Label>
                <Input value={location} onChange={(e) => setLocation(e.target.value)} />
              </div>
            </div>
            <div>
              <Label>Instructions</Label>
              <Input value={instructions} onChange={(e) => setInstructions(e.target.value)} />
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setScheduleOpen(false)}>
                Cancel
              </Button>
              <Button disabled={scheduleMutation.isPending} type="submit">
                Schedule
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(selectedInterview)}
        onOpenChange={(open) => {
          if (!open) setSelectedInterview(null);
        }}
      >
        <DialogContent className="max-h-[90vh] max-w-2xl overflow-y-auto">
          <DialogHeader>
            <DialogTitle>
              Interview Scorecard — {selectedInterview?.candidateName}
            </DialogTitle>
            <DialogDescription>
              Only assigned interviewers can submit their own scorecard. Ratings never auto-hire or auto-reject.
            </DialogDescription>
          </DialogHeader>

          <div className="space-y-4">
            {(feedbackQuery.data ?? []).length > 0 ? (
              <div className="space-y-2">
                <div className="text-xs font-semibold uppercase text-muted-foreground">
                  Submitted Feedback
                </div>
                {feedbackQuery.data!.map((fb) => (
                  <div key={fb.id} className="rounded-xl border border-border p-3 text-xs">
                    <div className="flex justify-between font-semibold">
                      <span>{fb.interviewerName} ({fb.interviewerCode})</span>
                      <Badge variant="outline">{fb.recommendation}</Badge>
                    </div>
                    <div className="mt-1 text-muted-foreground">
                      Overall {fb.overallRating}/5 (Tech {fb.technicalRating}, Comm {fb.communicationRating}, Exp {fb.relevantExperienceRating}, Fit {fb.roleSuitabilityRating})
                    </div>
                    {fb.comments ? <p className="mt-1 text-foreground">{fb.comments}</p> : null}
                  </div>
                ))}
              </div>
            ) : null}

            <form className="space-y-3 rounded-xl border border-border p-4" onSubmit={handleFeedbackSubmit}>
              <div className="text-xs font-semibold uppercase text-muted-foreground">
                Submit My Scorecard
              </div>
              <div className="grid grid-cols-5 gap-2">
                <div>
                  <Label className="text-xs">Tech (1-5)</Label>
                  <Input max="5" min="1" required type="number" value={techRating} onChange={(e) => setTechRating(e.target.value)} />
                </div>
                <div>
                  <Label className="text-xs">Comm (1-5)</Label>
                  <Input max="5" min="1" required type="number" value={commRating} onChange={(e) => setCommRating(e.target.value)} />
                </div>
                <div>
                  <Label className="text-xs">Exp (1-5)</Label>
                  <Input max="5" min="1" required type="number" value={relExpRating} onChange={(e) => setRelExpRating(e.target.value)} />
                </div>
                <div>
                  <Label className="text-xs">Fit (1-5)</Label>
                  <Input max="5" min="1" required type="number" value={fitRating} onChange={(e) => setFitRating(e.target.value)} />
                </div>
                <div>
                  <Label className="text-xs">Overall</Label>
                  <Input max="5" min="1" required type="number" value={overallRating} onChange={(e) => setOverallRating(e.target.value)} />
                </div>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <Label>Strengths</Label>
                  <Input value={strengths} onChange={(e) => setStrengths(e.target.value)} />
                </div>
                <div>
                  <Label>Improvement Areas</Label>
                  <Input value={improvements} onChange={(e) => setImprovements(e.target.value)} />
                </div>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <Label>Recommendation</Label>
                  <select
                    className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                    value={recommendation}
                    onChange={(e) => setRecommendation(e.target.value as HiringRecommendation)}
                  >
                    <option value="STRONG_HIRE">Strong Hire</option>
                    <option value="HIRE">Hire</option>
                    <option value="HOLD">Hold</option>
                    <option value="NO_HIRE">No Hire</option>
                  </select>
                </div>
                <div>
                  <Label>Evaluation Comments</Label>
                  <Input value={comments} onChange={(e) => setComments(e.target.value)} />
                </div>
              </div>
              <div className="flex justify-end">
                <Button disabled={submitFeedbackMutation.isPending} type="submit">
                  Submit Feedback
                </Button>
              </div>
            </form>
          </div>
        </DialogContent>
      </Dialog>
    </Card>
  );
}

export function OffersAndHiringTab({ isSuperAdmin }: { isSuperAdmin: boolean }) {
  const navigate = useNavigate();
  const [offerOpen, setOfferOpen] = useState(false);
  const [appId, setAppId] = useState("");
  const [designation, setDesignation] = useState("Senior Software Engineer");
  const [departmentId, setDepartmentId] = useState("");
  const [employmentType, setEmploymentType] = useState<EmploymentType>("FULL_TIME");
  const [annualCtc, setAnnualCtc] = useState("1800000");
  const [monthlyGross, setMonthlyGross] = useState("150000");
  const [joiningDate, setJoiningDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [expiryDate, setExpiryDate] = useState(() => {
    const d = new Date();
    d.setDate(d.getDate() + 14);
    return d.toISOString().slice(0, 10);
  });
  const [terms, setTerms] = useState("Full-time permanent appointment subject to background verification.");

  const [hireApp, setHireApp] = useState<JobApplicationItem | null>(null);
  const [hireEmpCode, setHireEmpCode] = useState("");
  const [hireManagerId, setHireManagerId] = useState("");
  const [hireLocation, setHireLocation] = useState("");
  const [hireDoj, setHireDoj] = useState(() => new Date().toISOString().slice(0, 10));
  const [assignSalary, setAssignSalary] = useState(false);
  const [salaryStructureId, setSalaryStructureId] = useState("");
  const [hiredSuccess, setHiredSuccess] = useState<HireCandidateResult | null>(null);

  const offersQuery = useOffersQuery({ page: 0, size: 20 }, true);
  const appsQuery = useApplicationsQuery({ page: 0, size: 100 }, true);
  const deptsQuery = useQuery({
    queryKey: ["recruitment", "depts-offer"],
    queryFn: () => departmentsApi.list({ page: 0, size: 100, sortBy: "departmentName", sortDir: "asc" }),
  });
  const empsQuery = useQuery({
    queryKey: ["recruitment", "managers-hire"],
    queryFn: () => employeesApi.list({ employmentStatus: "ACTIVE", page: 0, size: 100, sortBy: "employeeCode", sortDir: "asc" }),
  });
  const structuresQuery = useSalaryStructuresQuery(true);

  const createOfferMutation = useCreateOfferMutation();
  const offerActionMutation = useOfferActionMutation();
  const hireMutation = useHireCandidateMutation();

  const apps = appsQuery.data?.items ?? [];
  const offerEligibleApps = apps.filter((a) =>
    ["SHORTLISTED", "INTERVIEW_SCHEDULED", "INTERVIEW_IN_PROGRESS", "SELECTED", "OFFER_DECLINED"].includes(a.currentStage),
  );
  const readyToHireApps = apps.filter((a) => a.currentStage === "OFFER_ACCEPTED");

  async function handleCreateOffer(e: React.FormEvent) {
    e.preventDefault();
    try {
      await createOfferMutation.mutateAsync({
        applicationId: appId,
        designation,
        departmentId,
        employmentType,
        offeredAnnualCtc: Number(annualCtc),
        offeredMonthlyGross: Number(monthlyGross),
        proposedJoiningDate: joiningDate,
        offerExpiryDate: expiryDate,
        terms,
      });
      toast.success("Draft offer created.");
      setOfferOpen(false);
    } catch (err) {
      toast.error(extractApiError(err, "Unable to create offer.").message);
    }
  }

  async function handleOfferAction(
    offerId: string,
    action: "submit" | "approve" | "release" | "accept" | "decline" | "withdraw",
    label: string,
    notes?: string,
  ) {
    try {
      await offerActionMutation.mutateAsync({ offerId, action, notes });
      toast.success(`Offer ${label}.`);
    } catch (err) {
      toast.error(extractApiError(err, `Failed to ${action} offer.`).message);
    }
  }

  async function handleConvert(e: React.FormEvent) {
    e.preventDefault();
    if (!hireApp) return;
    try {
      const result = await hireMutation.mutateAsync({
        applicationId: hireApp.id,
        payload: {
          employeeCode: hireEmpCode.trim() || undefined,
          reportingManagerId: hireManagerId || undefined,
          dateOfJoining: hireDoj || undefined,
          workLocation: hireLocation.trim() || undefined,
          createSalaryAssignment: assignSalary,
          salaryStructureId: assignSalary ? salaryStructureId || undefined : undefined,
        },
      });
      setHiredSuccess(result);
      setHireApp(null);
      toast.success(`Converted ${result.employeeName} to Employee ${result.employeeCode}.`);
    } catch (err) {
      toast.error(extractApiError(err, "Employee conversion failed.").message);
    }
  }

  const offerColumns: DataGridColumn<JobOfferItem>[] = [
    {
      key: "num",
      header: "Offer & Candidate",
      render: (r) => (
        <div>
          <div className="font-semibold text-foreground">
            {r.offerNumber} — {r.candidateName}
          </div>
          <div className="text-xs text-muted-foreground">
            {r.designation} • {r.departmentName} • Joining {r.proposedJoiningDate}
          </div>
        </div>
      ),
    },
    {
      key: "comp",
      header: "Compensation",
      render: (r) => (
        <div className="text-xs">
          <div className="font-semibold text-foreground">
            {formatCurrency(r.offeredAnnualCtc, r.currency)} / yr
          </div>
          <div className="text-muted-foreground">
            {formatCurrency(r.offeredMonthlyGross, r.currency)} / mo
          </div>
        </div>
      ),
    },
    {
      key: "status",
      header: "Status",
      render: (r) => <Badge variant={getOfferStatusVariant(r.status)}>{r.status}</Badge>,
    },
    {
      key: "actions",
      header: "Actions",
      render: (r) => (
        <div className="flex flex-wrap gap-1.5">
          {r.status === "DRAFT" ? (
            <Button size="sm" variant="primary" onClick={() => handleOfferAction(r.id, "submit", "submitted")}>
              Submit
            </Button>
          ) : null}
          {isSuperAdmin && r.status === "PENDING_APPROVAL" ? (
            <Button size="sm" variant="primary" onClick={() => handleOfferAction(r.id, "approve", "approved")}>
              <CheckCircle2 className="mr-1 h-3.5 w-3.5" />
              Approve
            </Button>
          ) : null}
          {r.status === "APPROVED" ? (
            <Button size="sm" variant="primary" onClick={() => handleOfferAction(r.id, "release", "released")}>
              <Send className="mr-1 h-3.5 w-3.5" />
              Release
            </Button>
          ) : null}
          {r.status === "RELEASED" ? (
            <>
              <Button
                size="sm"
                variant="primary"
                onClick={() =>
                  handleOfferAction(r.id, "accept", "accepted", "Manual HR acceptance confirmation")
                }
              >
                Mark Accepted
              </Button>
              <Button
                size="sm"
                variant="outline"
                onClick={() => handleOfferAction(r.id, "decline", "declined", "Candidate declined")}
              >
                Decline
              </Button>
            </>
          ) : null}
          {["APPROVED", "RELEASED", "ACCEPTED"].includes(r.status) ? (
            <Button
              size="sm"
              variant="outline"
              onClick={async () => {
                const blob = await recruitmentApi.downloadOfferPdf(r.id);
                triggerBlobDownload(blob, `${r.offerNumber}.pdf`);
              }}
            >
              <Download className="mr-1 h-3.5 w-3.5" />
              PDF
            </Button>
          ) : null}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {hiredSuccess ? (
        <Card className="border-success/40 bg-success/5">
          <CardContent className="flex flex-wrap items-center justify-between gap-4 pt-6">
            <div>
              <div className="font-semibold text-foreground">
                Candidate Converted to Employee: {hiredSuccess.employeeName} ({hiredSuccess.employeeCode})
              </div>
              <div className="text-xs text-muted-foreground">
                {hiredSuccess.departmentName} • {hiredSuccess.designation} • Status:{" "}
                {hiredSuccess.employmentStatus} • DOJ: {hiredSuccess.dateOfJoining}
              </div>
            </div>
            <Button size="sm" onClick={() => navigate("/employees")}>
              Open Employee Management
            </Button>
          </CardContent>
        </Card>
      ) : null}

      <Card>
        <CardHeader>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <CardTitle>Offers & Hiring Conversion</CardTitle>
              <CardDescription>
                Prepare offers, enforce approval sign-off, download signed offer PDFs, and convert accepted candidates into employees.
              </CardDescription>
            </div>
            <Button
              onClick={() => {
                const first = offerEligibleApps[0];
                setAppId(first?.id ?? "");
                setDepartmentId(first?.departmentId ?? deptsQuery.data?.items?.[0]?.id ?? "");
                setOfferOpen(true);
              }}
            >
              <Plus className="mr-1.5 h-4 w-4" />
              Draft Job Offer
            </Button>
          </div>
        </CardHeader>
        <CardContent>
          <DataGrid
            columns={offerColumns}
            emptyState={
              <EmptyState
                description="Draft an employment offer once a candidate is selected or shortlisted."
                icon={FileSignature}
                title="No job offers created"
              />
            }
            getRowKey={(r) => r.id}
            rows={offersQuery.data?.items ?? []}
          />
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Accepted Offers Ready for Onboarding</CardTitle>
          <CardDescription>
            Convert accepted candidates into Employee records with vacancy lock validation and optional compensation setup.
          </CardDescription>
        </CardHeader>
        <CardContent>
          {readyToHireApps.length === 0 ? (
            <EmptyState
              description="Once an offer is marked ACCEPTED, the candidate will appear here ready for Employee Management onboarding."
              icon={UserCheck}
              title="No pending conversions"
            />
          ) : (
            <div className="grid gap-3 md:grid-cols-2">
              {readyToHireApps.map((app) => (
                <div
                  key={app.id}
                  className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-border p-4"
                >
                  <div>
                    <div className="font-semibold text-foreground">{app.candidateName}</div>
                    <div className="text-xs text-muted-foreground">
                      {app.jobTitle} ({app.jobCode}) • {app.departmentName}
                    </div>
                  </div>
                  <Button
                    size="sm"
                    onClick={() => {
                      setHireApp(app);
                      setHireEmpCode("");
                      setHireManagerId(empsQuery.data?.items?.[0]?.id ?? "");
                      setSalaryStructureId(structuresQuery.data?.[0]?.id ?? "");
                    }}
                  >
                    <UserCheck className="mr-1.5 h-3.5 w-3.5" />
                    Convert to Employee
                  </Button>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      <Dialog open={offerOpen} onOpenChange={setOfferOpen}>
        <DialogContent className="max-w-lg">
          <DialogHeader>
            <DialogTitle>Draft Employment Offer</DialogTitle>
            <DialogDescription>Offers follow Draft -&gt; Pending Approval -&gt; Approved -&gt; Released -&gt; Accepted.</DialogDescription>
          </DialogHeader>
          <form className="space-y-3" onSubmit={handleCreateOffer}>
            <div>
              <Label>Eligible Application</Label>
              <select
                className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                required
                value={appId}
                onChange={(e) => {
                  const chosen = offerEligibleApps.find((a) => a.id === e.target.value);
                  setAppId(e.target.value);
                  if (chosen) setDepartmentId(chosen.departmentId);
                }}
              >
                <option value="">Select application...</option>
                {offerEligibleApps.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.candidateName} — {a.jobTitle} ({a.currentStage})
                  </option>
                ))}
              </select>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Designation</Label>
                <Input required value={designation} onChange={(e) => setDesignation(e.target.value)} />
              </div>
              <div>
                <Label>Department</Label>
                <select
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                  required
                  value={departmentId}
                  onChange={(e) => setDepartmentId(e.target.value)}
                >
                  <option value="">Select dept...</option>
                  {(deptsQuery.data?.items ?? []).map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.departmentName}
                    </option>
                  ))}
                </select>
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Annual CTC</Label>
                <Input min="1" required step="0.01" type="number" value={annualCtc} onChange={(e) => setAnnualCtc(e.target.value)} />
              </div>
              <div>
                <Label>Monthly Gross</Label>
                <Input min="1" required step="0.01" type="number" value={monthlyGross} onChange={(e) => setMonthlyGross(e.target.value)} />
              </div>
            </div>
            <div className="grid grid-cols-3 gap-3">
              <div>
                <Label>Employment Type</Label>
                <select
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-2 text-sm"
                  value={employmentType}
                  onChange={(e) => setEmploymentType(e.target.value as EmploymentType)}
                >
                  <option value="FULL_TIME">Full Time</option>
                  <option value="PART_TIME">Part Time</option>
                  <option value="CONTRACT">Contract</option>
                  <option value="INTERN">Intern</option>
                </select>
              </div>
              <div>
                <Label>Joining Date</Label>
                <Input required type="date" value={joiningDate} onChange={(e) => setJoiningDate(e.target.value)} />
              </div>
              <div>
                <Label>Offer Expiry</Label>
                <Input required type="date" value={expiryDate} onChange={(e) => setExpiryDate(e.target.value)} />
              </div>
            </div>
            <div>
              <Label>Offer Terms</Label>
              <textarea
                className="mt-1 w-full rounded-lg border border-input bg-background p-2 text-sm"
                rows={2}
                value={terms}
                onChange={(e) => setTerms(e.target.value)}
              />
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setOfferOpen(false)}>
                Cancel
              </Button>
              <Button disabled={createOfferMutation.isPending} type="submit">
                Save Draft Offer
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(hireApp)}
        onOpenChange={(open) => {
          if (!open) setHireApp(null);
        }}
      >
        <DialogContent className="max-w-md">
          <DialogHeader>
            <DialogTitle>Confirm Onboarding Conversion</DialogTitle>
            <DialogDescription>
              Create Employee & User (ROLE_EMPLOYEE) for {hireApp?.candidateName} and increment job vacancy usage.
            </DialogDescription>
          </DialogHeader>
          <form className="space-y-3" onSubmit={handleConvert}>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Employee Code (optional)</Label>
                <Input placeholder="Auto-generated" value={hireEmpCode} onChange={(e) => setHireEmpCode(e.target.value.toUpperCase())} />
              </div>
              <div>
                <Label>Date of Joining</Label>
                <Input type="date" value={hireDoj} onChange={(e) => setHireDoj(e.target.value)} />
              </div>
            </div>
            <div>
              <Label>Reporting Manager</Label>
              <select
                className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                value={hireManagerId}
                onChange={(e) => setHireManagerId(e.target.value)}
              >
                <option value="">Use Hiring Manager / None</option>
                {(empsQuery.data?.items ?? []).map((emp) => (
                  <option key={emp.id} value={emp.id}>
                    {emp.employeeCode} — {emp.firstName} {emp.lastName}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <Label>Work Location</Label>
              <Input placeholder="Default from requisition" value={hireLocation} onChange={(e) => setHireLocation(e.target.value)} />
            </div>
            <label className="flex items-center gap-2 text-sm">
              <input
                checked={assignSalary}
                type="checkbox"
                onChange={(e) => setAssignSalary(e.target.checked)}
              />
              Assign baseline salary in Payroll from accepted offer
            </label>
            {assignSalary ? (
              <div>
                <Label>Salary Structure</Label>
                <select
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                  required
                  value={salaryStructureId}
                  onChange={(e) => setSalaryStructureId(e.target.value)}
                >
                  {(structuresQuery.data ?? []).map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.name} ({s.code})
                    </option>
                  ))}
                </select>
              </div>
            ) : null}
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setHireApp(null)}>
                Cancel
              </Button>
              <Button disabled={hireMutation.isPending} type="submit">
                {hireMutation.isPending ? "Converting..." : "Confirm & Hire"}
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
