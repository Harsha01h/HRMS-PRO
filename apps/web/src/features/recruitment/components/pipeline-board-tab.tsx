import { useState } from "react";
import { ArrowRight, History, Kanban } from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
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
import { SearchInput } from "@/components/ui/search-input";
import { extractApiError } from "@/features/departments/lib/api-error";
import {
  useApplicationHistoryQuery,
  useApplicationsQuery,
  useChangeStageMutation,
  useJobsQuery,
} from "@/features/recruitment/hooks/use-recruitment";
import { formatStageLabel, getStageVariant } from "@/features/recruitment/lib/recruitment-format";
import type { JobApplicationItem, RecruitmentStage } from "@/types/recruitment";

const COLUMNS: Array<{ title: string; stages: RecruitmentStage[] }> = [
  { title: "Applied", stages: ["APPLIED"] },
  { title: "Screening", stages: ["SCREENING"] },
  { title: "Shortlisted", stages: ["SHORTLISTED"] },
  { title: "Interview", stages: ["INTERVIEW_SCHEDULED", "INTERVIEW_IN_PROGRESS"] },
  { title: "Selected", stages: ["SELECTED"] },
  { title: "Offer", stages: ["OFFER_RELEASED", "OFFER_ACCEPTED"] },
  { title: "Hired", stages: ["HIRED"] },
  { title: "Rejected / Declined", stages: ["REJECTED", "WITHDRAWN", "OFFER_DECLINED"] },
];

const MANUAL_STAGE_OPTIONS: RecruitmentStage[] = [
  "SCREENING",
  "SHORTLISTED",
  "INTERVIEW_SCHEDULED",
  "INTERVIEW_IN_PROGRESS",
  "SELECTED",
  "REJECTED",
  "WITHDRAWN",
];

export function PipelineBoardTab() {
  const [jobOpeningId, setJobOpeningId] = useState("");
  const [search, setSearch] = useState("");

  const [moveApp, setMoveApp] = useState<JobApplicationItem | null>(null);
  const [targetStage, setTargetStage] = useState<RecruitmentStage>("SCREENING");
  const [reason, setReason] = useState("");
  const [notes, setNotes] = useState("");
  const [historyAppId, setHistoryAppId] = useState<string | null>(null);

  const jobsQuery = useJobsQuery({ page: 0, size: 100 }, true);
  const appsQuery = useApplicationsQuery(
    { jobOpeningId: jobOpeningId || undefined, search, page: 0, size: 100 },
    true,
  );
  const historyQuery = useApplicationHistoryQuery(historyAppId);
  const changeStageMutation = useChangeStageMutation();

  function openMoveDialog(app: JobApplicationItem) {
    setMoveApp(app);
    const defaultNext: RecruitmentStage =
      app.currentStage === "APPLIED"
        ? "SCREENING"
        : app.currentStage === "SCREENING"
          ? "SHORTLISTED"
          : app.currentStage === "INTERVIEW_SCHEDULED" || app.currentStage === "INTERVIEW_IN_PROGRESS"
            ? "SELECTED"
            : "SCREENING";
    setTargetStage(defaultNext);
    setReason("");
    setNotes(app.screeningNotes ?? "");
  }

  async function handleMoveSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!moveApp) return;
    try {
      await changeStageMutation.mutateAsync({
        id: moveApp.id,
        targetStage,
        reason,
        screeningNotes: notes,
      });
      toast.success(`Moved ${moveApp.candidateName} to ${formatStageLabel(targetStage)}.`);
      setMoveApp(null);
    } catch (err) {
      toast.error(extractApiError(err, "Stage transition blocked.").message);
    }
  }

  const apps = appsQuery.data?.items ?? [];

  return (
    <div className="space-y-4">
      <Card>
        <CardHeader>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <CardTitle>Recruitment Pipeline Board</CardTitle>
              <CardDescription>
                Validated stage workflow with immutable transition audit logs. Use Move Stage buttons to advance or reject applications.
              </CardDescription>
            </div>
            <div className="flex flex-wrap gap-2">
              <SearchInput
                className="w-56"
                placeholder="Search candidate or job..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
              <select
                className="h-10 rounded-lg border border-input bg-background px-3 text-sm"
                value={jobOpeningId}
                onChange={(e) => setJobOpeningId(e.target.value)}
              >
                <option value="">All Job Openings</option>
                {(jobsQuery.data?.items ?? []).map((j) => (
                  <option key={j.id} value={j.id}>
                    {j.jobCode} — {j.jobTitle}
                  </option>
                ))}
              </select>
            </div>
          </div>
        </CardHeader>
        <CardContent>
          {apps.length === 0 ? (
            <EmptyState
              description="Associate candidates with an open job to populate your recruitment pipeline."
              icon={Kanban}
              title="Pipeline empty"
            />
          ) : (
            <div className="grid gap-3 overflow-x-auto pb-2 md:grid-cols-2 xl:grid-cols-4">
              {COLUMNS.map((col) => {
                const colApps = apps.filter((a) => col.stages.includes(a.currentStage));
                return (
                  <div
                    key={col.title}
                    className="flex min-h-[200px] flex-col rounded-xl border border-border bg-muted/30 p-3"
                  >
                    <div className="mb-3 flex items-center justify-between">
                      <span className="text-xs font-semibold uppercase tracking-wider text-foreground">
                        {col.title}
                      </span>
                      <Badge variant="outline">{colApps.length}</Badge>
                    </div>
                    <div className="space-y-2.5">
                      {colApps.map((app) => (
                        <div
                          key={app.id}
                          className="rounded-lg border border-border bg-card p-3 shadow-sm"
                        >
                          <div className="flex items-start justify-between gap-2">
                            <div className="font-semibold text-foreground text-sm">
                              {app.candidateName}
                            </div>
                            <Badge variant={getStageVariant(app.currentStage)} className="text-[10px]">
                              {formatStageLabel(app.currentStage)}
                            </Badge>
                          </div>
                          <div className="mt-1 text-xs text-muted-foreground">
                            {app.jobTitle} ({app.jobCode})
                          </div>
                          <div className="mt-1 text-[11px] text-muted-foreground">
                            Exp: {app.relevantExperience}y • Applied {app.applicationDate}
                            {app.assignedRecruiterName ? ` • ${app.assignedRecruiterName}` : ""}
                          </div>
                          {app.hiredEmployeeCode ? (
                            <div className="mt-1.5 text-xs font-semibold text-success">
                              Employee: {app.hiredEmployeeCode}
                            </div>
                          ) : null}
                          <div className="mt-3 flex flex-wrap gap-1.5">
                            {app.currentStage !== "HIRED" && app.currentStage !== "WITHDRAWN" ? (
                              <Button size="sm" variant="outline" onClick={() => openMoveDialog(app)}>
                                Move
                                <ArrowRight className="ml-1 h-3 w-3" />
                              </Button>
                            ) : null}
                            <Button
                              size="sm"
                              variant="ghost"
                              onClick={() => setHistoryAppId(app.id)}
                            >
                              <History className="mr-1 h-3 w-3" />
                              Log
                            </Button>
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </CardContent>
      </Card>

      <Dialog
        open={Boolean(moveApp)}
        onOpenChange={(open) => {
          if (!open) setMoveApp(null);
        }}
      >
        <DialogContent className="max-w-md">
          <DialogHeader>
            <DialogTitle>Update Stage — {moveApp?.candidateName}</DialogTitle>
            <DialogDescription>
              Current stage: {moveApp ? formatStageLabel(moveApp.currentStage) : ""} (Offer stages & HIRED are enforced via Offer & Hire actions).
            </DialogDescription>
          </DialogHeader>
          <form className="space-y-4" onSubmit={handleMoveSubmit}>
            <div>
              <Label>Target Stage</Label>
              <select
                className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                value={targetStage}
                onChange={(e) => setTargetStage(e.target.value as RecruitmentStage)}
              >
                {MANUAL_STAGE_OPTIONS.map((st) => (
                  <option key={st} value={st}>
                    {formatStageLabel(st)}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <Label>Transition / Rejection Reason</Label>
              <Input
                placeholder="Required for REJECTED or reopening REJECTED"
                required={targetStage === "REJECTED" || moveApp?.currentStage === "REJECTED"}
                value={reason}
                onChange={(e) => setReason(e.target.value)}
              />
            </div>
            <div>
              <Label>Screening Notes</Label>
              <Input value={notes} onChange={(e) => setNotes(e.target.value)} />
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setMoveApp(null)}>
                Cancel
              </Button>
              <Button disabled={changeStageMutation.isPending} type="submit">
                Confirm Transition
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(historyAppId)}
        onOpenChange={(open) => {
          if (!open) setHistoryAppId(null);
        }}
      >
        <DialogContent className="max-w-lg">
          <DialogHeader>
            <DialogTitle>Audit Stage Transition History</DialogTitle>
            <DialogDescription>Every stage movement and authorized user is permanently recorded.</DialogDescription>
          </DialogHeader>
          <div className="max-h-[60vh] space-y-2 overflow-y-auto">
            {(historyQuery.data ?? []).map((h) => (
              <div key={h.id} className="rounded-lg border border-border p-3 text-xs">
                <div className="flex items-center justify-between font-semibold text-foreground">
                  <span>
                    {h.previousStage ? `${formatStageLabel(h.previousStage)} -> ` : ""}
                    {formatStageLabel(h.newStage)}
                  </span>
                  <span className="text-muted-foreground">
                    {new Date(h.changedAt).toLocaleString()}
                  </span>
                </div>
                <div className="mt-1 text-muted-foreground">
                  By {h.changedByName} {h.reason ? `• ${h.reason}` : ""}
                </div>
              </div>
            ))}
          </div>
        </DialogContent>
      </Dialog>
    </div>
  );
}
