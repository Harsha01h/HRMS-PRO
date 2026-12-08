import { useState } from "react";
import { Plus, Search, Shield, Ticket } from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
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
import { Pagination } from "@/components/ui/pagination";
import { useMyAttendanceHistoryQuery } from "@/features/attendance/hooks/use-attendance";
import { useMyDocumentsQuery } from "@/features/documents/hooks/use-documents";
import { useEmployeesQuery } from "@/features/employees/hooks/use-employees";
import { useMyLeaveRequestsQuery } from "@/features/leave/hooks/use-leave";
import { useMyPayslipsQuery } from "@/features/payroll/hooks/use-payroll";
import type { RelatedEntityType, TicketItem, TicketPriority, TicketStatus } from "@/types/helpdesk";
import { helpdeskApi } from "../api/helpdesk-api";
import {
  useCreateTicketMutation,
  useMyTicketsQuery,
  useSupportGroupsQuery,
  useSupportQueueQuery,
  useTicketCategoriesQuery,
} from "../hooks/use-helpdesk";
import {
  formatConfidentialityLabel,
  formatMinutesLabel,
  getHelpdeskErrorMessage,
  getTicketPriorityVariant,
  getTicketStatusVariant,
} from "../lib/helpdesk-format";

interface CreateTicketModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  allowOnBehalf: boolean;
  onCreated: (ticket: TicketItem) => void;
}

export function CreateTicketModal({
  open,
  onOpenChange,
  allowOnBehalf,
  onCreated,
}: CreateTicketModalProps) {
  const [categoryId, setCategoryId] = useState("");
  const [priority, setPriority] = useState<TicketPriority | "">("");
  const [subject, setSubject] = useState("");
  const [description, setDescription] = useState("");
  const [onBehalfOfEmployeeId, setOnBehalfOfEmployeeId] = useState("");
  const [behalfReason, setBehalfReason] = useState("");
  const [relatedEntityType, setRelatedEntityType] = useState<RelatedEntityType | "">("");
  const [relatedEntityId, setRelatedEntityId] = useState("");
  const [file, setFile] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);

  const categoriesQuery = useTicketCategoriesQuery(true);
  const employeesQuery = useEmployeesQuery(
    { page: 0, size: 100, sortBy: "name", sortDir: "asc" },
    allowOnBehalf && open,
  );
  const myAttendanceQuery = useMyAttendanceHistoryQuery(
    { page: 0, size: 20 },
    open && !onBehalfOfEmployeeId && relatedEntityType === "ATTENDANCE_RECORD",
  );
  const myLeavesQuery = useMyLeaveRequestsQuery({ page: 0, size: 20 });
  const myPayslipsQuery = useMyPayslipsQuery(
    0,
    12,
    open && !onBehalfOfEmployeeId && relatedEntityType === "PAYSLIP",
  );
  const myDocsQuery = useMyDocumentsQuery(
    open && !onBehalfOfEmployeeId && relatedEntityType === "DOCUMENT",
  );

  const createMutation = useCreateTicketMutation();
  const categories = categoriesQuery.data ?? [];
  const selectedCategory = categories.find((c) => c.id === categoryId) ?? categories[0];

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const chosenCat = categoryId || categories[0]?.id;
    if (!chosenCat) {
      toast.error("Please select a ticket category.");
      return;
    }
    if (subject.trim().length < 5) {
      toast.error("Subject must be at least 5 characters.");
      return;
    }
    if (description.trim().length < 10) {
      toast.error("Description must be at least 10 characters.");
      return;
    }
    if (relatedEntityType && !relatedEntityId) {
      toast.error("Select a specific linked record or clear the record type.");
      return;
    }

    try {
      const created = await createMutation.mutateAsync({
        categoryId: chosenCat,
        subject: subject.trim(),
        description: description.trim(),
        priority: priority || undefined,
        onBehalfOfEmployeeId: onBehalfOfEmployeeId || undefined,
        behalfReason: behalfReason.trim() || undefined,
        relatedEntityType: relatedEntityType || undefined,
        relatedEntityId: relatedEntityId || undefined,
      });

      if (file) {
        setUploading(true);
        try {
          await helpdeskApi.uploadAttachment(created.id, file);
        } catch (attErr) {
          toast.warning(
            `Ticket ${created.ticketNumber} created, but attachment upload failed: ${getHelpdeskErrorMessage(attErr, "upload failed")}`,
          );
        } finally {
          setUploading(false);
        }
      }

      toast.success(`Ticket ${created.ticketNumber} submitted`);
      setSubject("");
      setDescription("");
      setPriority("");
      setOnBehalfOfEmployeeId("");
      setBehalfReason("");
      setRelatedEntityType("");
      setRelatedEntityId("");
      setFile(null);
      onOpenChange(false);
      onCreated(created);
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to create ticket"));
    }
  };

  return (
    <Modal open={open} onOpenChange={onOpenChange}>
      <ModalContent className="max-h-[90vh] max-w-xl overflow-y-auto">
        <ModalHeader>
          <ModalTitle>Raise Support Ticket</ModalTitle>
          <ModalDescription>
            Submit an IT, HR, Payroll, or Facilities support request. SLA targets are applied automatically.
          </ModalDescription>
        </ModalHeader>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-2">
            <div className="space-y-1">
              <Label>Category</Label>
              <select
                className="h-9 w-full rounded-md border bg-background px-2 text-sm"
                value={categoryId || selectedCategory?.id || ""}
                onChange={(e) => setCategoryId(e.target.value)}
                required
              >
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name} ({c.defaultPriority})
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1">
              <Label>Priority</Label>
              <select
                className="h-9 w-full rounded-md border bg-background px-2 text-sm"
                value={priority || selectedCategory?.defaultPriority || "MEDIUM"}
                onChange={(e) => setPriority(e.target.value as TicketPriority)}
              >
                <option value="LOW">LOW</option>
                <option value="MEDIUM">MEDIUM</option>
                <option value="HIGH">HIGH</option>
                <option value="URGENT">URGENT</option>
              </select>
            </div>
          </div>

          {selectedCategory && selectedCategory.confidentialityLevel !== "STANDARD" && (
            <div className="flex items-center gap-2 rounded-md border border-amber-300 bg-amber-50/70 px-3 py-2 text-xs text-amber-900 dark:border-amber-800 dark:bg-amber-950/30 dark:text-amber-200">
              <Shield className="h-4 w-4 shrink-0" />
              <span>
                Confidentiality: <strong>{formatConfidentialityLabel(selectedCategory.confidentialityLevel)}</strong> — restricted to authorized support staff only.
              </span>
            </div>
          )}

          {allowOnBehalf && (
            <div className="grid gap-3 rounded-md border bg-muted/20 p-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label className="text-xs">On Behalf of Employee (Optional)</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2 text-xs"
                  value={onBehalfOfEmployeeId}
                  onChange={(e) => {
                    setOnBehalfOfEmployeeId(e.target.value);
                    setRelatedEntityType("");
                    setRelatedEntityId("");
                  }}
                >
                  <option value="">Myself</option>
                  {(employeesQuery.data?.items ?? []).map((emp) => (
                    <option key={emp.id} value={emp.id}>
                      {emp.firstName} {emp.lastName} ({emp.employeeCode})
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-1">
                <Label className="text-xs">On-Behalf Note (Optional)</Label>
                <Input
                  value={behalfReason}
                  onChange={(e) => setBehalfReason(e.target.value)}
                  placeholder="Phone call / walk-in request..."
                />
              </div>
            </div>
          )}

          <div className="space-y-1">
            <Label>Subject</Label>
            <Input
              value={subject}
              onChange={(e) => setSubject(e.target.value)}
              placeholder="Concise summary of your issue..."
              maxLength={180}
              required
            />
          </div>

          <div className="space-y-1">
            <Label>Description</Label>
            <textarea
              rows={4}
              className="w-full rounded-md border bg-background px-3 py-2 text-sm"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Provide details, dates, or steps to reproduce..."
              maxLength={4000}
              required
            />
          </div>

          {!onBehalfOfEmployeeId && (
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label className="text-xs">Related HRMS Module (Optional)</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2 text-xs"
                  value={relatedEntityType}
                  onChange={(e) => {
                    setRelatedEntityType(e.target.value as RelatedEntityType | "");
                    setRelatedEntityId("");
                  }}
                >
                  <option value="">None</option>
                  <option value="ATTENDANCE_RECORD">Attendance Record</option>
                  <option value="LEAVE_REQUEST">Leave Request</option>
                  <option value="PAYSLIP">Payslip</option>
                  <option value="DOCUMENT">Employee Document</option>
                </select>
              </div>

              {relatedEntityType && (
                <div className="space-y-1">
                  <Label className="text-xs">Select Record</Label>
                  <select
                    className="h-9 w-full rounded-md border bg-background px-2 text-xs"
                    value={relatedEntityId}
                    onChange={(e) => setRelatedEntityId(e.target.value)}
                    required
                  >
                    <option value="">Choose record...</option>
                    {relatedEntityType === "ATTENDANCE_RECORD" &&
                      (myAttendanceQuery.data?.items ?? []).map((r) => (
                        <option key={r.id} value={r.id}>
                          {r.attendanceDate} ({r.status})
                        </option>
                      ))}
                    {relatedEntityType === "LEAVE_REQUEST" &&
                      (myLeavesQuery.data?.items ?? []).map((l) => (
                        <option key={l.id} value={l.id}>
                          {l.leaveTypeName}: {l.startDate} → {l.endDate} ({l.status})
                        </option>
                      ))}
                    {relatedEntityType === "PAYSLIP" &&
                      (myPayslipsQuery.data?.items ?? []).map((p) => (
                        <option key={p.id} value={p.id}>
                          {p.payslipNumber} ({p.payrollMonth}/{p.payrollYear})
                        </option>
                      ))}
                    {relatedEntityType === "DOCUMENT" &&
                      (myDocsQuery.data ?? []).map((d) => (
                        <option key={d.id} value={d.id}>
                          {d.title} ({d.documentCode})
                        </option>
                      ))}
                  </select>
                </div>
              )}
            </div>
          )}

          <div className="space-y-1">
            <Label className="text-xs">Attachment (Optional — PDF, PNG, JPG, TXT up to 10 MB)</Label>
            <Input
              type="file"
              accept=".pdf,.png,.jpg,.jpeg,.txt"
              onChange={(e) => setFile(e.target.files?.[0] ?? null)}
            />
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
              Cancel
            </Button>
            <Button type="submit" disabled={createMutation.isPending || uploading}>
              {createMutation.isPending || uploading ? "Submitting..." : "Submit Ticket"}
            </Button>
          </div>
        </form>
      </ModalContent>
    </Modal>
  );
}

function TicketTable({
  tickets,
  showRequester,
  onSelect,
}: {
  tickets: TicketItem[];
  showRequester: boolean;
  onSelect: (id: string) => void;
}) {
  return (
    <div className="overflow-x-auto rounded-lg border bg-card">
      <table className="w-full text-left text-xs">
        <thead className="border-b bg-muted/40 text-muted-foreground">
          <tr>
            <th className="px-3 py-2.5 font-semibold">Ticket</th>
            <th className="px-3 py-2.5 font-semibold">Subject & Category</th>
            {showRequester && <th className="px-3 py-2.5 font-semibold">Requester</th>}
            <th className="px-3 py-2.5 font-semibold">Priority</th>
            <th className="px-3 py-2.5 font-semibold">Status</th>
            <th className="px-3 py-2.5 font-semibold">Assignment</th>
            <th className="px-3 py-2.5 font-semibold">SLA Target</th>
          </tr>
        </thead>
        <tbody className="divide-y">
          {tickets.map((t) => (
            <tr
              key={t.id}
              onClick={() => onSelect(t.id)}
              className="cursor-pointer transition-colors hover:bg-accent/40"
            >
              <td className="px-3 py-2.5 font-mono font-semibold text-primary">
                <div>{t.ticketNumber}</div>
                {t.escalationLevel > 0 && (
                  <Badge variant="danger" className="mt-1 text-[10px]">
                    L{t.escalationLevel} Escalated
                  </Badge>
                )}
              </td>
              <td className="px-3 py-2.5">
                <div className="font-medium text-foreground">{t.subject}</div>
                <div className="text-[11px] text-muted-foreground">
                  {t.categoryName} • {formatConfidentialityLabel(t.confidentialityLevel)}
                </div>
              </td>
              {showRequester && (
                <td className="px-3 py-2.5">
                  <div className="font-medium">{t.requesterName}</div>
                  <div className="text-[11px] text-muted-foreground">{t.requesterDepartmentName}</div>
                </td>
              )}
              <td className="px-3 py-2.5">
                <Badge variant={getTicketPriorityVariant(t.priority)}>{t.priority}</Badge>
              </td>
              <td className="px-3 py-2.5">
                <Badge variant={getTicketStatusVariant(t.status)}>{t.status}</Badge>
              </td>
              <td className="px-3 py-2.5">
                <div>{t.assignedToName ?? "Unassigned"}</div>
                <div className="text-[11px] text-muted-foreground">
                  {t.assignedGroupName ?? "No group"}
                </div>
              </td>
              <td className="px-3 py-2.5">
                {t.resolvedAt ? (
                  <Badge variant={t.resolutionBreached ? "danger" : "success"}>
                    {t.resolutionBreached ? "SLA Breached" : "Resolved in SLA"}
                  </Badge>
                ) : t.status === "CANCELLED" || t.status === "CLOSED" ? (
                  <span className="text-muted-foreground">—</span>
                ) : t.slaPaused ? (
                  <Badge variant="warning">Paused (Waiting)</Badge>
                ) : (
                  <Badge variant={t.resolutionOverdueNow ? "danger" : "outline"}>
                    {formatMinutesLabel(t.resolutionRemainingMinutes)}
                  </Badge>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export function MyTicketsTab({
  allowOnBehalf,
  onSelectTicket,
}: {
  allowOnBehalf: boolean;
  onSelectTicket: (id: string) => void;
}) {
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<TicketStatus | "">("");
  const [priority, setPriority] = useState<TicketPriority | "">("");
  const [categoryId, setCategoryId] = useState("");
  const [page, setPage] = useState(0);
  const [createOpen, setCreateOpen] = useState(false);

  const categoriesQuery = useTicketCategoriesQuery(false);
  const myQuery = useMyTicketsQuery({
    status: status || undefined,
    priority: priority || undefined,
    categoryId: categoryId || undefined,
    search: search || undefined,
    page,
    size: 15,
  });

  const rows = myQuery.data?.items ?? [];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2">
          <div className="relative">
            <Search className="absolute top-2.5 left-2.5 h-4 w-4 text-muted-foreground" />
            <Input
              className="h-9 w-56 pl-8 text-xs"
              placeholder="Search number or subject..."
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
            />
          </div>
          <select
            className="h-9 rounded-md border bg-background px-2 text-xs"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value as TicketStatus | "");
              setPage(0);
            }}
          >
            <option value="">All Statuses</option>
            <option value="OPEN">OPEN</option>
            <option value="ASSIGNED">ASSIGNED</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="WAITING_FOR_EMPLOYEE">WAITING_FOR_EMPLOYEE</option>
            <option value="RESOLVED">RESOLVED</option>
            <option value="CLOSED">CLOSED</option>
            <option value="REOPENED">REOPENED</option>
            <option value="CANCELLED">CANCELLED</option>
          </select>
          <select
            className="h-9 rounded-md border bg-background px-2 text-xs"
            value={priority}
            onChange={(e) => {
              setPriority(e.target.value as TicketPriority | "");
              setPage(0);
            }}
          >
            <option value="">All Priorities</option>
            <option value="URGENT">URGENT</option>
            <option value="HIGH">HIGH</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="LOW">LOW</option>
          </select>
          <select
            className="h-9 rounded-md border bg-background px-2 text-xs"
            value={categoryId}
            onChange={(e) => {
              setCategoryId(e.target.value);
              setPage(0);
            }}
          >
            <option value="">All Categories</option>
            {(categoriesQuery.data ?? []).map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </div>

        <Button onClick={() => setCreateOpen(true)} className="gap-1.5">
          <Plus className="h-4 w-4" /> Raise Ticket
        </Button>
      </div>

      {myQuery.isLoading ? (
        <Loader />
      ) : rows.length === 0 ? (
        <EmptyState
          icon={Ticket}
          title="No support tickets found"
          description="You have not raised any tickets matching these filters yet."
          action={
            <Button onClick={() => setCreateOpen(true)} className="gap-1.5">
              <Plus className="h-4 w-4" /> Raise Your First Ticket
            </Button>
          }
        />
      ) : (
        <>
          <TicketTable tickets={rows} showRequester={false} onSelect={onSelectTicket} />
          <Pagination
            page={page + 1}
            totalPages={Math.max(1, myQuery.data?.totalPages ?? 1)}
            onPrevious={() => setPage((p) => Math.max(0, p - 1))}
            onNext={() => setPage((p) => p + 1)}
          />
        </>
      )}

      <CreateTicketModal
        open={createOpen}
        onOpenChange={setCreateOpen}
        allowOnBehalf={allowOnBehalf}
        onCreated={(t) => onSelectTicket(t.id)}
      />
    </div>
  );
}

const QUEUES = [
  { key: "ALL", label: "All Authorized" },
  { key: "UNASSIGNED", label: "Unassigned" },
  { key: "MY_ASSIGNED", label: "My Assigned" },
  { key: "HIGH_PRIORITY", label: "High / Urgent" },
  { key: "OVERDUE", label: "Overdue SLA" },
  { key: "RECENTLY_RESOLVED", label: "Recently Resolved" },
] as const;

export function SupportQueueTab({
  isAdmin,
  onSelectTicket,
}: {
  isAdmin: boolean;
  onSelectTicket: (id: string) => void;
}) {
  const [queue, setQueue] = useState<string>("ALL");
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<TicketStatus | "">("");
  const [priority, setPriority] = useState<TicketPriority | "">("");
  const [categoryId, setCategoryId] = useState("");
  const [groupId, setGroupId] = useState("");
  const [page, setPage] = useState(0);
  const [createOpen, setCreateOpen] = useState(false);

  const categoriesQuery = useTicketCategoriesQuery(false);
  const groupsQuery = useSupportGroupsQuery(true);
  const queueQuery = useSupportQueueQuery(
    {
      queue: queue === "ALL" ? undefined : queue,
      status: status || undefined,
      priority: priority || undefined,
      categoryId: categoryId || undefined,
      groupId: groupId || undefined,
      search: search || undefined,
      page,
      size: 20,
    },
    true,
  );

  const rows = queueQuery.data?.items ?? [];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap gap-1.5">
          {QUEUES.map((q) => (
            <Button
              key={q.key}
              size="sm"
              variant={queue === q.key ? "primary" : "outline"}
              onClick={() => {
                setQueue(q.key);
                setPage(0);
              }}
            >
              {q.label}
            </Button>
          ))}
        </div>
        {isAdmin && (
          <Button size="sm" onClick={() => setCreateOpen(true)} className="gap-1.5">
            <Plus className="h-4 w-4" /> Create on Behalf
          </Button>
        )}
      </div>

      <Card>
        <CardContent className="flex flex-wrap items-center gap-2 pt-4">
          <div className="relative">
            <Search className="absolute top-2.5 left-2.5 h-4 w-4 text-muted-foreground" />
            <Input
              className="h-9 w-60 pl-8 text-xs"
              placeholder="Ticket #, subject, employee..."
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
            />
          </div>
          <select
            className="h-9 rounded-md border bg-background px-2 text-xs"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value as TicketStatus | "");
              setPage(0);
            }}
          >
            <option value="">All Statuses</option>
            <option value="OPEN">OPEN</option>
            <option value="ASSIGNED">ASSIGNED</option>
            <option value="IN_PROGRESS">IN_PROGRESS</option>
            <option value="WAITING_FOR_EMPLOYEE">WAITING_FOR_EMPLOYEE</option>
            <option value="RESOLVED">RESOLVED</option>
            <option value="CLOSED">CLOSED</option>
            <option value="REOPENED">REOPENED</option>
            <option value="CANCELLED">CANCELLED</option>
          </select>
          <select
            className="h-9 rounded-md border bg-background px-2 text-xs"
            value={priority}
            onChange={(e) => {
              setPriority(e.target.value as TicketPriority | "");
              setPage(0);
            }}
          >
            <option value="">All Priorities</option>
            <option value="URGENT">URGENT</option>
            <option value="HIGH">HIGH</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="LOW">LOW</option>
          </select>
          <select
            className="h-9 rounded-md border bg-background px-2 text-xs"
            value={categoryId}
            onChange={(e) => {
              setCategoryId(e.target.value);
              setPage(0);
            }}
          >
            <option value="">All Categories</option>
            {(categoriesQuery.data ?? []).map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
          <select
            className="h-9 rounded-md border bg-background px-2 text-xs"
            value={groupId}
            onChange={(e) => {
              setGroupId(e.target.value);
              setPage(0);
            }}
          >
            <option value="">All Support Groups</option>
            {(groupsQuery.data ?? []).map((g) => (
              <option key={g.id} value={g.id}>
                {g.name}
              </option>
            ))}
          </select>
        </CardContent>
      </Card>

      {queueQuery.isLoading ? (
        <Loader />
      ) : rows.length === 0 ? (
        <EmptyState
          icon={Ticket}
          title="No queue tickets matching filters"
          description="Either no authorized tickets exist in this view or all items have been resolved."
        />
      ) : (
        <>
          <TicketTable tickets={rows} showRequester={true} onSelect={onSelectTicket} />
          <Pagination
            page={page + 1}
            totalPages={Math.max(1, queueQuery.data?.totalPages ?? 1)}
            onPrevious={() => setPage((p) => Math.max(0, p - 1))}
            onNext={() => setPage((p) => p + 1)}
          />
        </>
      )}

      {isAdmin && (
        <CreateTicketModal
          open={createOpen}
          onOpenChange={setCreateOpen}
          allowOnBehalf={true}
          onCreated={(t) => onSelectTicket(t.id)}
        />
      )}
    </div>
  );
}
