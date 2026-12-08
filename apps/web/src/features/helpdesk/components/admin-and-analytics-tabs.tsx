import { useState } from "react";
import { Download, Play, Plus, Settings, Star } from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import {
  Modal,
  ModalContent,
  ModalDescription,
  ModalHeader,
  ModalTitle,
} from "@/components/ui/modal";
import { useDepartmentsQuery } from "@/features/departments/hooks/use-departments";
import { useEmployeesQuery } from "@/features/employees/hooks/use-employees";
import type { ConfidentialityLevel, TicketPriority } from "@/types/helpdesk";
import { helpdeskApi } from "../api/helpdesk-api";
import {
  useCreateSlaPolicyMutation,
  useCreateSupportGroupMutation,
  useCreateTicketCategoryMutation,
  useHelpdeskReportsQueries,
  useRunEscalationsMutation,
  useSlaPoliciesQuery,
  useSupportGroupsQuery,
  useTicketCategoriesQuery,
} from "../hooks/use-helpdesk";
import { formatConfidentialityLabel, getHelpdeskErrorMessage } from "../lib/helpdesk-format";

export function HelpdeskAnalyticsTab({ isAdmin }: { isAdmin: boolean }) {
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");

  const { statusQuery, categoryQuery, slaQuery, agentQuery, satisfactionQuery } =
    useHelpdeskReportsQueries(startDate || undefined, endDate || undefined, true);
  const runEscalationsMutation = useRunEscalationsMutation();

  const handleExportCsv = async () => {
    try {
      const blob = await helpdeskApi.exportCsv(startDate || undefined, endDate || undefined);
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "helpdesk-tickets-report.csv";
      a.click();
      URL.revokeObjectURL(url);
      toast.success("Helpdesk CSV exported");
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to export CSV"));
    }
  };

  const handleRunEscalations = async () => {
    try {
      const res = await runEscalationsMutation.mutateAsync();
      toast.success(
        `Sweep complete: ${res.slaBreachesDetected} breaches, ${res.escalationsTriggered} escalations, ${res.approachingAlerts} approaching alerts`,
      );
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to run escalations"));
    }
  };

  if (statusQuery.isLoading || slaQuery.isLoading) {
    return <Loader />;
  }

  const sla = slaQuery.data;
  const statusReport = statusQuery.data;
  const sat = satisfactionQuery.data;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-3 rounded-lg border bg-card p-4">
        <div className="flex flex-wrap items-end gap-3">
          <div className="space-y-1">
            <Label className="text-xs">Start Date</Label>
            <Input
              type="date"
              className="h-9 text-xs"
              value={startDate}
              onChange={(e) => setStartDate(e.target.value)}
            />
          </div>
          <div className="space-y-1">
            <Label className="text-xs">End Date</Label>
            <Input
              type="date"
              className="h-9 text-xs"
              value={endDate}
              onChange={(e) => setEndDate(e.target.value)}
            />
          </div>
        </div>

        <div className="flex flex-wrap gap-2">
          {isAdmin && (
            <Button
              size="sm"
              variant="outline"
              onClick={handleRunEscalations}
              disabled={runEscalationsMutation.isPending}
              className="gap-1.5"
            >
              <Play className="h-3.5 w-3.5" /> Run SLA & Escalation Check
            </Button>
          )}
          <Button size="sm" onClick={handleExportCsv} className="gap-1.5">
            <Download className="h-3.5 w-3.5" /> Export CSV
          </Button>
        </div>
      </div>

      {/* SLA & Compliance KPIs */}
      {sla && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Card>
            <CardHeader className="pb-1">
              <CardDescription className="text-xs">First Response SLA Compliance</CardDescription>
              <CardTitle className="text-2xl">{sla.firstResponseCompliancePercentage}%</CardTitle>
            </CardHeader>
            <CardContent className="text-xs text-muted-foreground">
              {sla.firstResponseSlaMetCount}/{sla.firstResponseEvaluatedCount} met • Avg{" "}
              {sla.averageFirstResponseMinutes}m
              {sla.firstResponseExcludedMissingCount > 0 &&
                ` (${sla.firstResponseExcludedMissingCount} excluded missing timestamp)`}
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="pb-1">
              <CardDescription className="text-xs">Resolution SLA Compliance</CardDescription>
              <CardTitle className="text-2xl">{sla.resolutionCompliancePercentage}%</CardTitle>
            </CardHeader>
            <CardContent className="text-xs text-muted-foreground">
              {sla.resolutionSlaMetCount}/{sla.resolutionEvaluatedCount} met • Avg{" "}
              {sla.averageResolutionMinutes}m
              {sla.resolutionExcludedMissingCount > 0 &&
                ` (${sla.resolutionExcludedMissingCount} excluded missing timestamp)`}
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="pb-1">
              <CardDescription className="text-xs">Active Unresolved / Overdue</CardDescription>
              <CardTitle className="text-2xl">
                {sla.activeUnresolvedTickets}{" "}
                <span className="text-sm font-normal text-rose-600">
                  ({sla.activeOverdueTickets} overdue)
                </span>
              </CardTitle>
            </CardHeader>
            <CardContent className="text-xs text-muted-foreground">
              Total evaluated scope: {sla.totalTickets} tickets
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="pb-1">
              <CardDescription className="text-xs">Reopened Rate</CardDescription>
              <CardTitle className="text-2xl">{sla.reopenedPercentage}%</CardTitle>
            </CardHeader>
            <CardContent className="text-xs text-muted-foreground">
              {sla.reopenedCount} reopened of {sla.totalTickets} tickets
            </CardContent>
          </Card>
        </div>
      )}

      {sla?.metricDefinition && (
        <p className="text-xs text-muted-foreground">Methodology: {sla.metricDefinition}</p>
      )}

      {/* Status, Priority, Daily Volume */}
      {statusReport && (
        <div className="grid gap-4 lg:grid-cols-2">
          <Card>
            <CardHeader>
              <CardTitle className="text-sm">Distribution by Status & Priority</CardTitle>
            </CardHeader>
            <CardContent className="grid gap-4 sm:grid-cols-2 text-xs">
              <div className="space-y-1.5">
                <p className="font-semibold text-muted-foreground">By Status</p>
                {statusReport.byStatus.map((item) => (
                  <div key={item.status} className="flex justify-between border-b py-1">
                    <span>{item.status}</span>
                    <span className="font-semibold">{item.count}</span>
                  </div>
                ))}
              </div>
              <div className="space-y-1.5">
                <p className="font-semibold text-muted-foreground">By Priority</p>
                {statusReport.byPriority.map((item) => (
                  <div key={item.priority} className="flex justify-between border-b py-1">
                    <span>{item.priority}</span>
                    <span className="font-semibold">{item.count}</span>
                  </div>
                ))}
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle className="text-sm">Daily Volume Trend (Created vs Resolved)</CardTitle>
            </CardHeader>
            <CardContent className="max-h-64 overflow-y-auto text-xs">
              {statusReport.dailyVolume.length === 0 ? (
                <p className="text-muted-foreground">No ticket volume in this date range.</p>
              ) : (
                <table className="w-full text-left">
                  <thead className="border-b text-muted-foreground">
                    <tr>
                      <th className="py-1.5">Date</th>
                      <th className="py-1.5 text-right">Created</th>
                      <th className="py-1.5 text-right">Resolved</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y">
                    {statusReport.dailyVolume.map((d) => (
                      <tr key={d.date}>
                        <td className="py-1.5 font-mono">{d.date}</td>
                        <td className="py-1.5 text-right">{d.createdCount}</td>
                        <td className="py-1.5 text-right">{d.resolvedCount}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </CardContent>
          </Card>
        </div>
      )}

      {/* Category & Agent Tables */}
      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle className="text-sm">Category Volume & SLA Breaches</CardTitle>
          </CardHeader>
          <CardContent className="overflow-x-auto text-xs">
            <table className="w-full text-left">
              <thead className="border-b text-muted-foreground">
                <tr>
                  <th className="py-1.5">Category</th>
                  <th className="py-1.5 text-right">Total</th>
                  <th className="py-1.5 text-right">Active</th>
                  <th className="py-1.5 text-right">Resolved</th>
                  <th className="py-1.5 text-right">Breached</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {(categoryQuery.data ?? []).map((c) => (
                  <tr key={c.categoryCode}>
                    <td className="py-1.5 font-medium">{c.categoryName}</td>
                    <td className="py-1.5 text-right">{c.totalTickets}</td>
                    <td className="py-1.5 text-right">{c.openOrActiveCount}</td>
                    <td className="py-1.5 text-right">{c.resolvedOrClosedCount}</td>
                    <td className="py-1.5 text-right text-rose-600">{c.breachedCount}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-sm">Support Agent Performance</CardTitle>
          </CardHeader>
          <CardContent className="overflow-x-auto text-xs">
            {(agentQuery.data ?? []).length === 0 ? (
              <p className="text-muted-foreground">No assigned ticket metrics yet.</p>
            ) : (
              <table className="w-full text-left">
                <thead className="border-b text-muted-foreground">
                  <tr>
                    <th className="py-1.5">Agent</th>
                    <th className="py-1.5 text-right">Assigned</th>
                    <th className="py-1.5 text-right">Resolved</th>
                    <th className="py-1.5 text-right">Avg Min</th>
                    <th className="py-1.5 text-right">CSAT</th>
                  </tr>
                </thead>
                <tbody className="divide-y">
                  {(agentQuery.data ?? []).map((a) => (
                    <tr key={a.agentCode}>
                      <td className="py-1.5">
                        <div className="font-medium">{a.agentName}</div>
                        <div className="text-[11px] text-muted-foreground">{a.groupNames || a.agentCode}</div>
                      </td>
                      <td className="py-1.5 text-right">{a.totalAssignedTickets}</td>
                      <td className="py-1.5 text-right">{a.resolvedOrClosedTickets}</td>
                      <td className="py-1.5 text-right">{a.averageResolutionMinutes}</td>
                      <td className="py-1.5 text-right">
                        {a.averageSatisfactionRating ?? "—"}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Satisfaction Feedback Summary */}
      {sat && (
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-sm">
              <Star className="h-4 w-4 text-amber-500" /> Satisfaction Ratings ({sat.totalFeedbackCount} responses • Avg {sat.averageRating}/5)
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-3 text-xs">
            <div className="flex flex-wrap gap-2">
              <Badge variant="outline">5★: {sat.rating5Count}</Badge>
              <Badge variant="outline">4★: {sat.rating4Count}</Badge>
              <Badge variant="outline">3★: {sat.rating3Count}</Badge>
              <Badge variant="outline">2★: {sat.rating2Count}</Badge>
              <Badge variant="outline">1★: {sat.rating1Count}</Badge>
            </div>
            {sat.authorizedFeedbackItems.slice(0, 6).map((f) => (
              <div key={f.id} className="rounded border p-2.5">
                <div className="flex items-center justify-between font-semibold">
                  <span>
                    {f.ticketNumber} — {f.submittedByName}
                  </span>
                  <span className="text-amber-500">{"★".repeat(f.rating)}</span>
                </div>
                {f.comments && <p className="mt-1 text-muted-foreground">{f.comments}</p>}
              </div>
            ))}
          </CardContent>
        </Card>
      )}
    </div>
  );
}

export function HelpdeskConfigTab() {
  const categoriesQuery = useTicketCategoriesQuery(false);
  const groupsQuery = useSupportGroupsQuery(true);
  const slaQuery = useSlaPoliciesQuery(true);
  const departmentsQuery = useDepartmentsQuery({
    page: 0,
    size: 100,
    sortBy: "departmentName",
    sortDir: "asc",
  });
  const employeesQuery = useEmployeesQuery(
    { page: 0, size: 100, sortBy: "name", sortDir: "asc" },
    true,
  );

  const createCategoryMut = useCreateTicketCategoryMutation();
  const createGroupMut = useCreateSupportGroupMutation();
  const createSlaMut = useCreateSlaPolicyMutation();

  const [catOpen, setCatOpen] = useState(false);
  const [groupOpen, setGroupOpen] = useState(false);
  const [slaOpen, setSlaOpen] = useState(false);

  // Category form state
  const [catName, setCatName] = useState("");
  const [catCode, setCatCode] = useState("");
  const [catDesc, setCatDesc] = useState("");
  const [catPriority, setCatPriority] = useState<TicketPriority>("MEDIUM");
  const [catGroupId, setCatGroupId] = useState("");
  const [catSlaId, setCatSlaId] = useState("");
  const [catConf, setCatConf] = useState<ConfidentialityLevel>("STANDARD");

  // Support group form state
  const [grpName, setGrpName] = useState("");
  const [grpCode, setGrpCode] = useState("");
  const [grpDeptId, setGrpDeptId] = useState("");
  const [grpLeadId, setGrpLeadId] = useState("");
  const [grpMembers, setGrpMembers] = useState<string[]>([]);

  // SLA form state
  const [slaName, setSlaName] = useState("");
  const [slaPriority, setSlaPriority] = useState<TicketPriority>("MEDIUM");
  const [slaFirstMin, setSlaFirstMin] = useState(120);
  const [slaResMin, setSlaResMin] = useState(1440);
  const [slaPause, setSlaPause] = useState(true);

  const handleCreateCategory = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await createCategoryMut.mutateAsync({
        name: catName.trim(),
        code: catCode.trim().toUpperCase(),
        description: catDesc.trim() || undefined,
        defaultPriority: catPriority,
        defaultSupportGroupId: catGroupId || undefined,
        slaPolicyId: catSlaId || undefined,
        confidentialityLevel: catConf,
        active: true,
      });
      toast.success("Category created");
      setCatName("");
      setCatCode("");
      setCatDesc("");
      setCatOpen(false);
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to create category"));
    }
  };

  const handleCreateGroup = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await createGroupMut.mutateAsync({
        name: grpName.trim(),
        code: grpCode.trim().toUpperCase(),
        departmentId: grpDeptId || undefined,
        groupLeadEmployeeId: grpLeadId || undefined,
        memberEmployeeIds: grpMembers,
        active: true,
      });
      toast.success("Support group created");
      setGrpName("");
      setGrpCode("");
      setGrpMembers([]);
      setGroupOpen(false);
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to create support group"));
    }
  };

  const handleCreateSla = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await createSlaMut.mutateAsync({
        name: slaName.trim(),
        priority: slaPriority,
        firstResponseMinutes: slaFirstMin,
        resolutionMinutes: slaResMin,
        calendarType: "ELAPSED_24X7",
        pauseOnWaitingForEmployee: slaPause,
        escalationEnabled: true,
        active: true,
      });
      toast.success("SLA policy created");
      setSlaName("");
      setSlaOpen(false);
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to create SLA policy"));
    }
  };

  return (
    <div className="space-y-6">
      {/* Categories */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <div>
            <CardTitle className="flex items-center gap-2 text-base">
              <Settings className="h-4 w-4 text-primary" /> Ticket Categories
            </CardTitle>
            <CardDescription className="text-xs">
              Configure support routing groups, confidentiality tiers, and SLA policies.
            </CardDescription>
          </div>
          <Button size="sm" onClick={() => setCatOpen(true)} className="gap-1">
            <Plus className="h-3.5 w-3.5" /> Add Category
          </Button>
        </CardHeader>
        <CardContent className="overflow-x-auto text-xs">
          <table className="w-full text-left">
            <thead className="border-b text-muted-foreground">
              <tr>
                <th className="py-2">Code & Name</th>
                <th className="py-2">Default Priority</th>
                <th className="py-2">Default Support Group</th>
                <th className="py-2">SLA Policy</th>
                <th className="py-2">Confidentiality</th>
              </tr>
            </thead>
            <tbody className="divide-y">
              {(categoriesQuery.data ?? []).map((c) => (
                <tr key={c.id}>
                  <td className="py-2">
                    <span className="font-mono font-semibold">{c.code}</span> — {c.name}
                  </td>
                  <td className="py-2">{c.defaultPriority}</td>
                  <td className="py-2">{c.defaultSupportGroupName ?? "—"}</td>
                  <td className="py-2">{c.slaPolicyName ?? "—"}</td>
                  <td className="py-2">
                    <Badge variant="outline">{formatConfidentialityLabel(c.confidentialityLevel)}</Badge>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </CardContent>
      </Card>

      {/* Support Groups */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <div>
            <CardTitle className="text-base">Support Groups & Agents</CardTitle>
            <CardDescription className="text-xs">
              Only active members of support groups receive support queue permissions (unless Super/HR Admin).
            </CardDescription>
          </div>
          <Button size="sm" onClick={() => setGroupOpen(true)} className="gap-1">
            <Plus className="h-3.5 w-3.5" /> Add Support Group
          </Button>
        </CardHeader>
        <CardContent className="grid gap-3 md:grid-cols-2 text-xs">
          {(groupsQuery.data ?? []).map((g) => (
            <div key={g.id} className="rounded-lg border p-3">
              <div className="flex items-center justify-between font-semibold">
                <span>
                  {g.name} <span className="font-mono text-muted-foreground">({g.code})</span>
                </span>
                <Badge variant={g.active ? "success" : "outline"}>
                  {g.active ? "Active" : "Inactive"}
                </Badge>
              </div>
              <p className="mt-1 text-muted-foreground">
                Lead: {g.groupLeadName ?? "None"} • Dept: {g.departmentName ?? "Cross-org"}
              </p>
              <p className="mt-1">
                Members ({g.members.length}):{" "}
                {g.members.map((m) => m.fullName).join(", ") || "No members assigned"}
              </p>
            </div>
          ))}
        </CardContent>
      </Card>

      {/* SLA Policies */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <div>
            <CardTitle className="text-base">SLA Policies</CardTitle>
            <CardDescription className="text-xs">
              Elapsed 24x7 response and resolution deadlines with optional waiting-state pause.
            </CardDescription>
          </div>
          <Button size="sm" onClick={() => setSlaOpen(true)} className="gap-1">
            <Plus className="h-3.5 w-3.5" /> Add SLA Policy
          </Button>
        </CardHeader>
        <CardContent className="overflow-x-auto text-xs">
          <table className="w-full text-left">
            <thead className="border-b text-muted-foreground">
              <tr>
                <th className="py-2">Name</th>
                <th className="py-2">Priority</th>
                <th className="py-2">First Response</th>
                <th className="py-2">Resolution Target</th>
                <th className="py-2">Pause on Waiting</th>
                <th className="py-2">Escalation</th>
              </tr>
            </thead>
            <tbody className="divide-y">
              {(slaQuery.data ?? []).map((s) => (
                <tr key={s.id}>
                  <td className="py-2 font-medium">{s.name}</td>
                  <td className="py-2">{s.priority}</td>
                  <td className="py-2">{s.firstResponseMinutes} min</td>
                  <td className="py-2">{s.resolutionMinutes} min</td>
                  <td className="py-2">{s.pauseOnWaitingForEmployee ? "Yes" : "No"}</td>
                  <td className="py-2">{s.escalationEnabled ? "Enabled" : "Off"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </CardContent>
      </Card>

      {/* Modals */}
      <Modal open={catOpen} onOpenChange={setCatOpen}>
        <ModalContent>
          <ModalHeader>
            <ModalTitle>Add Ticket Category</ModalTitle>
            <ModalDescription>Create a new helpdesk routing category.</ModalDescription>
          </ModalHeader>
          <form onSubmit={handleCreateCategory} className="space-y-3 text-xs">
            <div className="grid gap-2 sm:grid-cols-2">
              <div className="space-y-1">
                <Label>Name</Label>
                <Input value={catName} onChange={(e) => setCatName(e.target.value)} required />
              </div>
              <div className="space-y-1">
                <Label>Code</Label>
                <Input value={catCode} onChange={(e) => setCatCode(e.target.value)} required />
              </div>
            </div>
            <div className="space-y-1">
              <Label>Description</Label>
              <Input value={catDesc} onChange={(e) => setCatDesc(e.target.value)} />
            </div>
            <div className="grid gap-2 sm:grid-cols-2">
              <div className="space-y-1">
                <Label>Default Priority</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2"
                  value={catPriority}
                  onChange={(e) => setCatPriority(e.target.value as TicketPriority)}
                >
                  <option value="LOW">LOW</option>
                  <option value="MEDIUM">MEDIUM</option>
                  <option value="HIGH">HIGH</option>
                  <option value="URGENT">URGENT</option>
                </select>
              </div>
              <div className="space-y-1">
                <Label>Confidentiality</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2"
                  value={catConf}
                  onChange={(e) => setCatConf(e.target.value as ConfidentialityLevel)}
                >
                  <option value="STANDARD">STANDARD</option>
                  <option value="DEPARTMENT_SCOPED">DEPARTMENT_SCOPED</option>
                  <option value="RESTRICTED_HR">RESTRICTED_HR</option>
                  <option value="CONFIDENTIAL_PAYROLL">CONFIDENTIAL_PAYROLL</option>
                </select>
              </div>
            </div>
            <div className="grid gap-2 sm:grid-cols-2">
              <div className="space-y-1">
                <Label>Default Support Group</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2"
                  value={catGroupId}
                  onChange={(e) => setCatGroupId(e.target.value)}
                >
                  <option value="">None</option>
                  {(groupsQuery.data ?? []).map((g) => (
                    <option key={g.id} value={g.id}>
                      {g.name}
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-1">
                <Label>SLA Policy</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2"
                  value={catSlaId}
                  onChange={(e) => setCatSlaId(e.target.value)}
                >
                  <option value="">Default by Priority</option>
                  {(slaQuery.data ?? []).map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.name}
                    </option>
                  ))}
                </select>
              </div>
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setCatOpen(false)}>
                Cancel
              </Button>
              <Button type="submit" disabled={createCategoryMut.isPending}>
                Create Category
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>

      <Modal open={groupOpen} onOpenChange={setGroupOpen}>
        <ModalContent className="max-h-[85vh] overflow-y-auto">
          <ModalHeader>
            <ModalTitle>Add Support Group</ModalTitle>
            <ModalDescription>Group agents responsible for ticket triage.</ModalDescription>
          </ModalHeader>
          <form onSubmit={handleCreateGroup} className="space-y-3 text-xs">
            <div className="grid gap-2 sm:grid-cols-2">
              <div className="space-y-1">
                <Label>Name</Label>
                <Input value={grpName} onChange={(e) => setGrpName(e.target.value)} required />
              </div>
              <div className="space-y-1">
                <Label>Code</Label>
                <Input value={grpCode} onChange={(e) => setGrpCode(e.target.value)} required />
              </div>
            </div>
            <div className="grid gap-2 sm:grid-cols-2">
              <div className="space-y-1">
                <Label>Department</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2"
                  value={grpDeptId}
                  onChange={(e) => setGrpDeptId(e.target.value)}
                >
                  <option value="">Cross-Department</option>
                  {(departmentsQuery.data?.items ?? []).map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.departmentName}
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-1">
                <Label>Group Lead</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2"
                  value={grpLeadId}
                  onChange={(e) => setGrpLeadId(e.target.value)}
                >
                  <option value="">Select Lead</option>
                  {(employeesQuery.data?.items ?? []).map((emp) => (
                    <option key={emp.id} value={emp.id}>
                      {emp.firstName} {emp.lastName}
                    </option>
                  ))}
                </select>
              </div>
            </div>
            <div className="space-y-1">
              <Label>Active Members</Label>
              <div className="max-h-40 space-y-1 overflow-y-auto rounded border p-2">
                {(employeesQuery.data?.items ?? []).map((emp) => (
                  <label key={emp.id} className="flex items-center gap-2">
                    <input
                      type="checkbox"
                      checked={grpMembers.includes(emp.id)}
                      onChange={(e) =>
                        setGrpMembers((prev) =>
                          e.target.checked
                            ? [...prev, emp.id]
                            : prev.filter((id) => id !== emp.id),
                        )
                      }
                    />
                    <span>
                      {emp.firstName} {emp.lastName} ({emp.employeeCode})
                    </span>
                  </label>
                ))}
              </div>
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setGroupOpen(false)}>
                Cancel
              </Button>
              <Button type="submit" disabled={createGroupMut.isPending}>
                Create Support Group
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>

      <Modal open={slaOpen} onOpenChange={setSlaOpen}>
        <ModalContent>
          <ModalHeader>
            <ModalTitle>Add SLA Policy</ModalTitle>
            <ModalDescription>Define elapsed SLA targets in minutes.</ModalDescription>
          </ModalHeader>
          <form onSubmit={handleCreateSla} className="space-y-3 text-xs">
            <div className="space-y-1">
              <Label>Policy Name</Label>
              <Input value={slaName} onChange={(e) => setSlaName(e.target.value)} required />
            </div>
            <div className="grid gap-2 sm:grid-cols-3">
              <div className="space-y-1">
                <Label>Priority</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2"
                  value={slaPriority}
                  onChange={(e) => setSlaPriority(e.target.value as TicketPriority)}
                >
                  <option value="LOW">LOW</option>
                  <option value="MEDIUM">MEDIUM</option>
                  <option value="HIGH">HIGH</option>
                  <option value="URGENT">URGENT</option>
                </select>
              </div>
              <div className="space-y-1">
                <Label>First Response (min)</Label>
                <Input
                  type="number"
                  min={5}
                  value={slaFirstMin}
                  onChange={(e) => setSlaFirstMin(Number(e.target.value))}
                  required
                />
              </div>
              <div className="space-y-1">
                <Label>Resolution (min)</Label>
                <Input
                  type="number"
                  min={15}
                  value={slaResMin}
                  onChange={(e) => setSlaResMin(Number(e.target.value))}
                  required
                />
              </div>
            </div>
            <label className="flex items-center gap-2">
              <input
                type="checkbox"
                checked={slaPause}
                onChange={(e) => setSlaPause(e.target.checked)}
              />
              Pause resolution SLA while Waiting for Employee
            </label>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setSlaOpen(false)}>
                Cancel
              </Button>
              <Button type="submit" disabled={createSlaMut.isPending}>
                Create SLA Policy
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>
    </div>
  );
}
