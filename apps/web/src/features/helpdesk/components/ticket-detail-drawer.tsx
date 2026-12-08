import { useState } from "react";
import {
  AlertTriangle,
  CheckCircle2,
  Clock,
  Download,
  ExternalLink,
  FileUp,
  Lock,
  MessageSquare,
  Paperclip,
  RefreshCw,
  ShieldAlert,
  Star,
  UserCheck,
  XCircle,
} from "lucide-react";
import { useNavigate } from "react-router-dom";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Drawer, DrawerContent } from "@/components/ui/drawer";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import { Pagination } from "@/components/ui/pagination";
import { Skeleton } from "@/components/ui/skeleton";
import { useEmployeesQuery } from "@/features/employees/hooks/use-employees";
import type { TicketPriority, TicketStatus } from "@/types/helpdesk";
import { helpdeskApi } from "../api/helpdesk-api";
import {
  useAssignTicketMutation,
  useCancelTicketMutation,
  useChangeTicketPriorityMutation,
  useChangeTicketStatusMutation,
  useCloseTicketMutation,
  usePostInternalNoteMutation,
  usePostTicketReplyMutation,
  useReopenTicketMutation,
  useResolveTicketMutation,
  useSubmitTicketFeedbackMutation,
  useSupportGroupsQuery,
  useTicketDetailQuery,
  useTicketMessagesQuery,
  useUploadTicketAttachmentMutation,
} from "../hooks/use-helpdesk";
import {
  formatConfidentialityLabel,
  formatMinutesLabel,
  getHelpdeskErrorMessage,
  getTicketPriorityVariant,
  getTicketStatusVariant,
} from "../lib/helpdesk-format";

interface TicketDetailDrawerProps {
  ticketId: string | null;
  onClose: () => void;
}

function formatDateTime(value: string | null | undefined) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(new Date(value));
}

function formatBytes(bytes: number) {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export function TicketDetailDrawer({ ticketId, onClose }: TicketDetailDrawerProps) {
  const navigate = useNavigate();
  const [msgPage, setMsgPage] = useState(0);
  const [replyText, setReplyText] = useState("");
  const [requestInfo, setRequestInfo] = useState(false);
  const [internalNoteText, setInternalNoteText] = useState("");
  const [resolutionSummary, setResolutionSummary] = useState("");
  const [actionReason, setActionReason] = useState("");
  const [selectedGroupId, setSelectedGroupId] = useState("");
  const [selectedAssigneeId, setSelectedAssigneeId] = useState("");
  const [selectedPriority, setSelectedPriority] = useState<TicketPriority>("MEDIUM");
  const [selectedStatus, setSelectedStatus] = useState<TicketStatus>("IN_PROGRESS");
  const [uploadPct, setUploadPct] = useState<number | null>(null);
  const [rating, setRating] = useState<number>(5);
  const [feedbackComment, setFeedbackComment] = useState("");

  const detailQuery = useTicketDetailQuery(ticketId);
  const messagesQuery = useTicketMessagesQuery(ticketId, msgPage);
  const detail = detailQuery.data;
  const ticket = detail?.ticket;

  const isSupport = Boolean(detail?.viewerIsSupportStaff);
  const groupsQuery = useSupportGroupsQuery(isSupport);
  const employeesQuery = useEmployeesQuery({ page: 0, size: 100, sortBy: "name", sortDir: "asc" }, isSupport);

  const assignMutation = useAssignTicketMutation();
  const priorityMutation = useChangeTicketPriorityMutation();
  const statusMutation = useChangeTicketStatusMutation();
  const resolveMutation = useResolveTicketMutation();
  const closeMutation = useCloseTicketMutation();
  const reopenMutation = useReopenTicketMutation();
  const cancelMutation = useCancelTicketMutation();
  const replyMutation = usePostTicketReplyMutation();
  const internalNoteMutation = usePostInternalNoteMutation();
  const uploadMutation = useUploadTicketAttachmentMutation();
  const feedbackMutation = useSubmitTicketFeedbackMutation();

  const isTerminal = ticket?.status === "CLOSED" || ticket?.status === "CANCELLED";

  const handleAssign = async () => {
    if (!ticket) return;
    if (!selectedGroupId && !selectedAssigneeId) {
      toast.error("Select a support group or assignee employee.");
      return;
    }
    try {
      await assignMutation.mutateAsync({
        id: ticket.id,
        payload: {
          supportGroupId: selectedGroupId || undefined,
          assigneeEmployeeId: selectedAssigneeId || undefined,
          reason: actionReason.trim() || undefined,
        },
      });
      toast.success("Ticket assignment updated");
      setActionReason("");
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to assign ticket"));
    }
  };

  const handlePriorityChange = async () => {
    if (!ticket) return;
    try {
      await priorityMutation.mutateAsync({
        id: ticket.id,
        priority: selectedPriority,
        reason: actionReason.trim() || undefined,
      });
      toast.success("Priority updated");
      setActionReason("");
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to update priority"));
    }
  };

  const handleStatusChange = async () => {
    if (!ticket) return;
    try {
      await statusMutation.mutateAsync({
        id: ticket.id,
        status: selectedStatus,
        reason: actionReason.trim() || undefined,
      });
      toast.success(`Status updated to ${selectedStatus}`);
      setActionReason("");
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to update status"));
    }
  };

  const handleResolve = async () => {
    if (!ticket) return;
    if (resolutionSummary.trim().length < 5) {
      toast.error("Provide a brief resolution summary (at least 5 characters).");
      return;
    }
    try {
      await resolveMutation.mutateAsync({ id: ticket.id, summary: resolutionSummary.trim() });
      toast.success("Ticket marked resolved");
      setResolutionSummary("");
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to resolve ticket"));
    }
  };

  const handleClose = async () => {
    if (!ticket) return;
    try {
      await closeMutation.mutateAsync({ id: ticket.id, reason: actionReason.trim() || undefined });
      toast.success("Ticket closed");
      setActionReason("");
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to close ticket"));
    }
  };

  const handleReopen = async () => {
    if (!ticket) return;
    if (actionReason.trim().length < 5) {
      toast.error("Enter a reason (min 5 characters) to reopen the ticket.");
      return;
    }
    try {
      await reopenMutation.mutateAsync({ id: ticket.id, reason: actionReason.trim() });
      toast.success("Ticket reopened");
      setActionReason("");
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to reopen ticket"));
    }
  };

  const handleCancel = async () => {
    if (!ticket) return;
    if (actionReason.trim().length < 5) {
      toast.error("Enter a cancellation reason (min 5 characters).");
      return;
    }
    try {
      await cancelMutation.mutateAsync({ id: ticket.id, reason: actionReason.trim() });
      toast.success("Ticket cancelled");
      setActionReason("");
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to cancel ticket"));
    }
  };

  const handlePostReply = async () => {
    if (!ticket || !replyText.trim()) return;
    try {
      await replyMutation.mutateAsync({
        ticketId: ticket.id,
        message: replyText.trim(),
        requestAdditionalInfo: isSupport && requestInfo,
      });
      toast.success("Reply posted");
      setReplyText("");
      setRequestInfo(false);
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to post reply"));
    }
  };

  const handlePostInternalNote = async () => {
    if (!ticket || !internalNoteText.trim()) return;
    try {
      await internalNoteMutation.mutateAsync({
        ticketId: ticket.id,
        message: internalNoteText.trim(),
      });
      toast.success("Private internal note added");
      setInternalNoteText("");
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to save internal note"));
    }
  };

  const handleUploadFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file || !ticket) return;
    try {
      setUploadPct(0);
      await uploadMutation.mutateAsync({
        ticketId: ticket.id,
        file,
        onProgress: setUploadPct,
      });
      toast.success(`Uploaded ${file.name}`);
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to upload attachment"));
    } finally {
      setUploadPct(null);
    }
  };

  const handleDownloadAttachment = async (attachmentId: string, fileName: string) => {
    if (!ticket) return;
    try {
      const blob = await helpdeskApi.downloadAttachment(ticket.id, attachmentId);
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = fileName;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to download attachment"));
    }
  };

  const handleSubmitFeedback = async () => {
    if (!ticket) return;
    try {
      await feedbackMutation.mutateAsync({
        ticketId: ticket.id,
        rating,
        comments: feedbackComment.trim() || undefined,
      });
      toast.success("Thank you for your feedback");
      setFeedbackComment("");
    } catch (err) {
      toast.error(getHelpdeskErrorMessage(err, "Unable to submit feedback"));
    }
  };

  return (
    <Drawer open={Boolean(ticketId)} onOpenChange={(open) => !open && onClose()}>
      <DrawerContent className="max-w-3xl overflow-y-auto p-6">
        {detailQuery.isLoading ? (
          <div className="space-y-4">
            <Skeleton className="h-8 w-2/3" />
            <Skeleton className="h-24 w-full" />
            <Skeleton className="h-48 w-full" />
          </div>
        ) : !detail || !ticket ? (
          <div className="py-12 text-center text-sm text-muted-foreground">
            Unable to load ticket details or you are not authorized to view this ticket.
          </div>
        ) : (
          <div className="space-y-6">
            {/* Header */}
            <div className="space-y-2 border-b pb-4">
              <div className="flex flex-wrap items-center gap-2">
                <span className="font-mono text-sm font-semibold text-primary">
                  {ticket.ticketNumber}
                </span>
                <Badge variant={getTicketStatusVariant(ticket.status)}>{ticket.status}</Badge>
                <Badge variant={getTicketPriorityVariant(ticket.priority)}>{ticket.priority}</Badge>
                <Badge variant="outline">{formatConfidentialityLabel(ticket.confidentialityLevel)}</Badge>
                {ticket.escalationLevel > 0 && (
                  <Badge variant="danger">Escalation L{ticket.escalationLevel}</Badge>
                )}
                {ticket.slaPaused && (
                  <Badge variant="warning">SLA Paused (Waiting)</Badge>
                )}
              </div>
              <h2 className="text-xl font-bold">{ticket.subject}</h2>
              <p className="text-xs text-muted-foreground">
                Requester: <span className="font-medium text-foreground">{ticket.requesterName}</span> (
                {ticket.requesterEmployeeCode}, {ticket.requesterDepartmentName}) • Category:{" "}
                <span className="font-medium text-foreground">{ticket.categoryName}</span> • Created{" "}
                {formatDateTime(ticket.createdAt)}
              </p>
              {ticket.createdByUserId && ticket.createdByName !== ticket.requesterName && (
                <p className="text-xs text-amber-700 dark:text-amber-400">
                  Submitted on behalf by {ticket.createdByName}
                </p>
              )}
              <div className="mt-2 rounded-md border bg-muted/30 p-3 text-sm whitespace-pre-wrap">
                {ticket.description}
              </div>
              {ticket.relatedRecordLabel && (
                <div className="flex items-center justify-between rounded-md border px-3 py-2 text-xs">
                  <span>
                    Linked HRMS Record:{" "}
                    <strong className="text-foreground">{ticket.relatedRecordLabel}</strong>
                  </span>
                  {detail.relatedNavigationPath && (
                    <Button
                      size="sm"
                      variant="ghost"
                      className="h-7 gap-1 text-xs"
                      onClick={() => {
                        onClose();
                        navigate(detail.relatedNavigationPath!);
                      }}
                    >
                      Open Module <ExternalLink className="h-3 w-3" />
                    </Button>
                  )}
                </div>
              )}
            </div>

            {/* SLA & Assignment Info */}
            <div className="grid gap-4 md:grid-cols-2">
              <Card>
                <CardHeader className="pb-2">
                  <CardTitle className="flex items-center gap-2 text-sm">
                    <Clock className="h-4 w-4 text-primary" /> SLA Tracking
                  </CardTitle>
                  <CardDescription className="text-xs">
                    Policy: {ticket.slaPolicyName ?? "Standard"} ({ticket.slaCalendarType})
                  </CardDescription>
                </CardHeader>
                <CardContent className="space-y-2 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="text-muted-foreground">First Response Due:</span>
                    <span>{formatDateTime(ticket.firstResponseDueAt)}</span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-muted-foreground">First Response Status:</span>
                    {ticket.firstRespondedAt ? (
                      <Badge variant={ticket.firstResponseBreached ? "danger" : "success"}>
                        {ticket.firstResponseBreached ? "Breached" : "Met"} ({formatDateTime(ticket.firstRespondedAt)})
                      </Badge>
                    ) : (
                      <Badge variant={ticket.firstResponseOverdueNow ? "danger" : "outline"}>
                        {formatMinutesLabel(ticket.firstResponseRemainingMinutes)}
                      </Badge>
                    )}
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-muted-foreground">Resolution Due:</span>
                    <span>{formatDateTime(ticket.resolutionDueAt)}</span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-muted-foreground">Resolution Status:</span>
                    {ticket.resolvedAt ? (
                      <Badge variant={ticket.resolutionBreached ? "danger" : "success"}>
                        {ticket.resolutionBreached ? "Breached" : "Met"} ({formatDateTime(ticket.resolvedAt)})
                      </Badge>
                    ) : (
                      <Badge
                        variant={
                          ticket.slaPaused
                            ? "warning"
                            : ticket.resolutionOverdueNow
                              ? "danger"
                              : "outline"
                        }
                      >
                        {ticket.slaPaused
                          ? "Paused"
                          : formatMinutesLabel(ticket.resolutionRemainingMinutes)}
                      </Badge>
                    )}
                  </div>
                  {ticket.totalPausedSeconds > 0 && (
                    <p className="text-[11px] text-muted-foreground">
                      Total paused time: {Math.round(ticket.totalPausedSeconds / 60)} min
                    </p>
                  )}
                </CardContent>
              </Card>

              <Card>
                <CardHeader className="pb-2">
                  <CardTitle className="flex items-center gap-2 text-sm">
                    <UserCheck className="h-4 w-4 text-primary" /> Ownership & Resolution
                  </CardTitle>
                </CardHeader>
                <CardContent className="space-y-2 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="text-muted-foreground">Support Group:</span>
                    <span className="font-medium">{ticket.assignedGroupName ?? "Unassigned"}</span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-muted-foreground">Assigned Agent:</span>
                    <span className="font-medium">
                      {ticket.assignedToName
                        ? `${ticket.assignedToName} (${ticket.assignedToEmployeeCode})`
                        : "Unassigned"}
                    </span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-muted-foreground">Reopen Count:</span>
                    <span>{ticket.reopenCount}</span>
                  </div>
                  {ticket.resolutionSummary && (
                    <div className="mt-2 rounded border border-emerald-200 bg-emerald-50/70 p-2 text-xs dark:border-emerald-900 dark:bg-emerald-950/40">
                      <span className="font-semibold">Resolution Summary:</span> {ticket.resolutionSummary}
                    </div>
                  )}
                  {ticket.cancellationReason && (
                    <div className="mt-2 rounded border border-rose-200 bg-rose-50/70 p-2 text-xs dark:border-rose-900 dark:bg-rose-950/40">
                      <span className="font-semibold">Cancellation Reason:</span> {ticket.cancellationReason}
                    </div>
                  )}
                </CardContent>
              </Card>
            </div>

            {/* Support Staff Workflow Controls */}
            {isSupport && !isTerminal && (
              <Card>
                <CardHeader className="pb-2">
                  <CardTitle className="text-sm">Support Triage & Resolution Actions</CardTitle>
                </CardHeader>
                <CardContent className="space-y-4">
                  <div className="grid gap-3 md:grid-cols-3">
                    <div className="space-y-1">
                      <Label className="text-xs">Support Group</Label>
                      <select
                        className="h-9 w-full rounded-md border bg-background px-2 text-xs"
                        value={selectedGroupId}
                        onChange={(e) => setSelectedGroupId(e.target.value)}
                      >
                        <option value="">Keep / Unchanged</option>
                        {(groupsQuery.data ?? []).map((g) => (
                          <option key={g.id} value={g.id}>
                            {g.name}
                          </option>
                        ))}
                      </select>
                    </div>
                    <div className="space-y-1">
                      <Label className="text-xs">Assign Agent</Label>
                      <select
                        className="h-9 w-full rounded-md border bg-background px-2 text-xs"
                        value={selectedAssigneeId}
                        onChange={(e) => setSelectedAssigneeId(e.target.value)}
                      >
                        <option value="">Select Employee</option>
                        {(employeesQuery.data?.items ?? []).map((emp) => (
                          <option key={emp.id} value={emp.id}>
                            {emp.firstName} {emp.lastName} ({emp.employeeCode})
                          </option>
                        ))}
                      </select>
                    </div>
                    <div className="flex items-end">
                      <Button
                        size="sm"
                        className="w-full"
                        onClick={handleAssign}
                        disabled={assignMutation.isPending}
                      >
                        Assign / Reassign
                      </Button>
                    </div>
                  </div>

                  <div className="grid gap-3 md:grid-cols-2">
                    <div className="flex items-end gap-2">
                      <div className="flex-1 space-y-1">
                        <Label className="text-xs">Priority</Label>
                        <select
                          className="h-9 w-full rounded-md border bg-background px-2 text-xs"
                          value={selectedPriority}
                          onChange={(e) => setSelectedPriority(e.target.value as TicketPriority)}
                        >
                          <option value="LOW">LOW</option>
                          <option value="MEDIUM">MEDIUM</option>
                          <option value="HIGH">HIGH</option>
                          <option value="URGENT">URGENT</option>
                        </select>
                      </div>
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={handlePriorityChange}
                        disabled={priorityMutation.isPending}
                      >
                        Update Priority
                      </Button>
                    </div>

                    <div className="flex items-end gap-2">
                      <div className="flex-1 space-y-1">
                        <Label className="text-xs">Workflow Status</Label>
                        <select
                          className="h-9 w-full rounded-md border bg-background px-2 text-xs"
                          value={selectedStatus}
                          onChange={(e) => setSelectedStatus(e.target.value as TicketStatus)}
                        >
                          <option value="IN_PROGRESS">IN_PROGRESS</option>
                          <option value="WAITING_FOR_EMPLOYEE">WAITING_FOR_EMPLOYEE</option>
                          <option value="ASSIGNED">ASSIGNED</option>
                        </select>
                      </div>
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={handleStatusChange}
                        disabled={statusMutation.isPending}
                      >
                        Set Status
                      </Button>
                    </div>
                  </div>

                  <div className="space-y-2 border-t pt-3">
                    <Label className="text-xs">Resolution Summary</Label>
                    <textarea
                      rows={2}
                      className="w-full rounded-md border bg-background px-3 py-2 text-xs"
                      placeholder="Describe the fix or resolution provided..."
                      value={resolutionSummary}
                      onChange={(e) => setResolutionSummary(e.target.value)}
                    />
                    <div className="flex flex-wrap gap-2">
                      {ticket.status !== "RESOLVED" && (
                        <Button
                          size="sm"
                          onClick={handleResolve}
                          disabled={resolveMutation.isPending}
                          className="gap-1"
                        >
                          <CheckCircle2 className="h-3.5 w-3.5" /> Resolve Ticket
                        </Button>
                      )}
                      {ticket.status === "RESOLVED" && (
                        <Button
                          size="sm"
                          variant="secondary"
                          onClick={handleClose}
                          disabled={closeMutation.isPending}
                        >
                          Close Ticket
                        </Button>
                      )}
                    </div>
                  </div>
                </CardContent>
              </Card>
            )}

            {/* Requester Self-Service Lifecycle Actions & Feedback */}
            {(detail.viewerIsRequester || detail.feedback) && (
              <Card>
                <CardHeader className="pb-2">
                  <CardTitle className="text-sm">Requester Actions & Satisfaction Feedback</CardTitle>
                </CardHeader>
                <CardContent className="space-y-3">
                  {detail.viewerIsRequester &&
                    (ticket.status === "OPEN" || ticket.status === "ASSIGNED" || detail.canReopen) && (
                      <div className="space-y-2">
                        <Input
                          placeholder="Reason (required for cancel or reopen)..."
                          value={actionReason}
                          onChange={(e) => setActionReason(e.target.value)}
                        />
                        <div className="flex flex-wrap gap-2">
                          {(ticket.status === "OPEN" || ticket.status === "ASSIGNED") && (
                            <Button
                              size="sm"
                              variant="danger"
                              onClick={handleCancel}
                              disabled={cancelMutation.isPending}
                              className="gap-1"
                            >
                              <XCircle className="h-3.5 w-3.5" /> Cancel Ticket
                            </Button>
                          )}
                          {ticket.status === "RESOLVED" && (
                            <Button
                              size="sm"
                              onClick={handleClose}
                              disabled={closeMutation.isPending}
                            >
                              Confirm Resolution & Close
                            </Button>
                          )}
                          {detail.canReopen && (
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={handleReopen}
                              disabled={reopenMutation.isPending}
                              className="gap-1"
                            >
                              <RefreshCw className="h-3.5 w-3.5" /> Reopen Ticket
                            </Button>
                          )}
                        </div>
                      </div>
                    )}

                  {detail.canSubmitFeedback && !detail.feedback && (
                    <div className="space-y-2 border-t pt-3">
                      <Label className="text-xs font-semibold">Rate Support Experience (1–5 Stars)</Label>
                      <div className="flex items-center gap-1">
                        {[1, 2, 3, 4, 5].map((star) => (
                          <button
                            key={star}
                            type="button"
                            onClick={() => setRating(star)}
                            className="p-1"
                            aria-label={`Rate ${star} stars`}
                          >
                            <Star
                              className={`h-5 w-5 ${
                                star <= rating
                                  ? "fill-amber-400 text-amber-500"
                                  : "text-muted-foreground"
                              }`}
                            />
                          </button>
                        ))}
                        <span className="ml-2 text-xs text-muted-foreground">{rating} / 5</span>
                      </div>
                      <textarea
                        rows={2}
                        className="w-full rounded-md border bg-background px-3 py-2 text-xs"
                        placeholder="Optional feedback comments..."
                        value={feedbackComment}
                        onChange={(e) => setFeedbackComment(e.target.value)}
                      />
                      <Button
                        size="sm"
                        onClick={handleSubmitFeedback}
                        disabled={feedbackMutation.isPending}
                      >
                        Submit Feedback
                      </Button>
                    </div>
                  )}

                  {detail.feedback && (
                    <div className="rounded-md border bg-muted/30 p-3 text-xs">
                      <div className="flex items-center gap-2 font-semibold">
                        <span>CSAT Rating: {detail.feedback.rating} / 5</span>
                        <span className="text-amber-500">{"★".repeat(detail.feedback.rating)}</span>
                      </div>
                      {detail.feedback.comments && (
                        <p className="mt-1 text-muted-foreground">{detail.feedback.comments}</p>
                      )}
                      <p className="mt-1 text-[11px] text-muted-foreground">
                        Submitted by {detail.feedback.submittedByName} on{" "}
                        {formatDateTime(detail.feedback.submittedAt)}
                      </p>
                    </div>
                  )}
                </CardContent>
              </Card>
            )}

            {/* Attachments */}
            <Card>
              <CardHeader className="pb-2">
                <div className="flex items-center justify-between">
                  <CardTitle className="flex items-center gap-2 text-sm">
                    <Paperclip className="h-4 w-4 text-primary" /> Attachments (
                    {detail.attachments.length})
                  </CardTitle>
                  {!isTerminal && (
                    <label className="inline-flex cursor-pointer items-center gap-1 rounded-md border px-2.5 py-1 text-xs font-medium hover:bg-accent">
                      <FileUp className="h-3.5 w-3.5" />
                      Upload File
                      <input
                        type="file"
                        className="hidden"
                        accept=".pdf,.png,.jpg,.jpeg,.txt"
                        onChange={handleUploadFile}
                        disabled={uploadMutation.isPending}
                      />
                    </label>
                  )}
                </div>
                <CardDescription className="text-xs">
                  Allowed: PDF, PNG, JPG, TXT (max 10 MB). Stored privately in authenticated storage.
                </CardDescription>
              </CardHeader>
              <CardContent className="space-y-2">
                {uploadPct !== null && (
                  <p className="text-xs text-primary">Uploading attachment... {uploadPct}%</p>
                )}
                {detail.attachments.length === 0 ? (
                  <p className="text-xs text-muted-foreground">No attachments uploaded yet.</p>
                ) : (
                  detail.attachments.map((att) => (
                    <div
                      key={att.id}
                      className="flex items-center justify-between rounded-md border px-3 py-2 text-xs"
                    >
                      <div>
                        <p className="font-medium">{att.originalFileName}</p>
                        <p className="text-[11px] text-muted-foreground">
                          {formatBytes(att.fileSize)} • {att.uploadedByName} •{" "}
                          {formatDateTime(att.createdAt)}
                        </p>
                      </div>
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={() => handleDownloadAttachment(att.id, att.originalFileName)}
                      >
                        <Download className="h-3.5 w-3.5" />
                      </Button>
                    </div>
                  ))
                )}
              </CardContent>
            </Card>

            {/* Conversation Thread */}
            <Card>
              <CardHeader className="pb-2">
                <CardTitle className="flex items-center gap-2 text-sm">
                  <MessageSquare className="h-4 w-4 text-primary" /> Conversation Thread
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-3">
                {messagesQuery.isLoading ? (
                  <Loader />
                ) : (
                  <div className="space-y-2">
                    {(messagesQuery.data?.items ?? []).map((m) => (
                      <div
                        key={m.id}
                        className={`rounded-md border p-3 text-xs ${
                          m.visibility === "SUPPORT_ONLY"
                            ? "border-amber-300 bg-amber-50/70 dark:border-amber-800 dark:bg-amber-950/40"
                            : m.messageType === "SYSTEM_EVENT"
                              ? "border-dashed bg-muted/40 text-muted-foreground"
                              : "bg-background"
                        }`}
                      >
                        <div className="mb-1 flex items-center justify-between gap-2">
                          <div className="flex items-center gap-1.5 font-semibold">
                            <span>{m.authorName}</span>
                            <Badge variant="outline" className="text-[10px]">
                              {m.authorRoleLabel}
                            </Badge>
                            {m.visibility === "SUPPORT_ONLY" && (
                              <Badge variant="warning" className="gap-1 text-[10px]">
                                <Lock className="h-2.5 w-2.5" /> Internal Support Note
                              </Badge>
                            )}
                          </div>
                          <span className="text-[11px] text-muted-foreground">
                            {formatDateTime(m.createdAt)}
                          </span>
                        </div>
                        <p className="whitespace-pre-wrap">{m.message}</p>
                      </div>
                    ))}
                    {messagesQuery.data && messagesQuery.data.totalPages > 1 && (
                      <Pagination
                        page={msgPage + 1}
                        totalPages={messagesQuery.data.totalPages}
                        onPrevious={() => setMsgPage((p) => Math.max(0, p - 1))}
                        onNext={() => setMsgPage((p) => p + 1)}
                      />
                    )}
                  </div>
                )}

                {!isTerminal && (
                  <div className="space-y-2 border-t pt-3">
                    <Label className="text-xs">Public Reply</Label>
                    <textarea
                      rows={3}
                      className="w-full rounded-md border bg-background px-3 py-2 text-xs"
                      placeholder="Write a reply visible to participants..."
                      value={replyText}
                      onChange={(e) => setReplyText(e.target.value)}
                    />
                    <div className="flex items-center justify-between">
                      {isSupport ? (
                        <label className="flex items-center gap-2 text-xs text-muted-foreground">
                          <input
                            type="checkbox"
                            checked={requestInfo}
                            onChange={(e) => setRequestInfo(e.target.checked)}
                          />
                          Mark status WAITING_FOR_EMPLOYEE (pauses SLA if configured)
                        </label>
                      ) : (
                        <span />
                      )}
                      <Button
                        size="sm"
                        onClick={handlePostReply}
                        disabled={replyMutation.isPending || !replyText.trim()}
                      >
                        Send Reply
                      </Button>
                    </div>
                  </div>
                )}

                {isSupport && !isTerminal && (
                  <div className="space-y-2 border-t pt-3">
                    <Label className="flex items-center gap-1 text-xs text-amber-700 dark:text-amber-400">
                      <Lock className="h-3 w-3" /> Private Support Note (Hidden from Requester)
                    </Label>
                    <textarea
                      rows={2}
                      className="w-full rounded-md border border-amber-300 bg-amber-50/30 px-3 py-2 text-xs dark:border-amber-800 dark:bg-amber-950/20"
                      placeholder="Add internal triage note visible only to authorized support staff..."
                      value={internalNoteText}
                      onChange={(e) => setInternalNoteText(e.target.value)}
                    />
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={handlePostInternalNote}
                      disabled={internalNoteMutation.isPending || !internalNoteText.trim()}
                    >
                      Save Internal Note
                    </Button>
                  </div>
                )}
              </CardContent>
            </Card>

            {/* Escalations & Audit Trail */}
            {detail.escalations.length > 0 && (
              <Card>
                <CardHeader className="pb-2">
                  <CardTitle className="flex items-center gap-2 text-sm text-rose-600">
                    <AlertTriangle className="h-4 w-4" /> Escalations ({detail.escalations.length})
                  </CardTitle>
                </CardHeader>
                <CardContent className="space-y-2 text-xs">
                  {detail.escalations.map((esc) => (
                    <div key={esc.id} className="rounded border border-rose-200 p-2 dark:border-rose-900">
                      <div className="flex items-center justify-between font-semibold">
                        <span>
                          Level {esc.escalationLevel} ({esc.escalationKind})
                        </span>
                        <Badge variant="danger">{esc.status}</Badge>
                      </div>
                      <p className="mt-1 text-muted-foreground">{esc.escalationReason}</p>
                      <p className="mt-0.5 text-[11px] text-muted-foreground">
                        Escalated to {esc.escalatedToName ?? "Admin"} at{" "}
                        {formatDateTime(esc.escalatedAt)}
                      </p>
                    </div>
                  ))}
                </CardContent>
              </Card>
            )}

            <Card>
              <CardHeader className="pb-2">
                <CardTitle className="flex items-center gap-2 text-sm">
                  <ShieldAlert className="h-4 w-4 text-primary" /> Audit History ({detail.history.length})
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-1.5 text-xs">
                {detail.history.map((h) => (
                  <div key={h.id} className="flex items-start justify-between border-b pb-1 last:border-0">
                    <div>
                      <span className="font-semibold">{h.action}</span>
                      {h.previousValue || h.newValue ? (
                        <span className="ml-1 text-muted-foreground">
                          ({h.previousValue ?? "—"} → {h.newValue ?? "—"})
                        </span>
                      ) : null}
                      {h.reason && <p className="text-[11px] text-muted-foreground">{h.reason}</p>}
                    </div>
                    <div className="text-right text-[11px] text-muted-foreground">
                      <div>{h.performedByName ?? "System"}</div>
                      <div>{formatDateTime(h.performedAt)}</div>
                    </div>
                  </div>
                ))}
              </CardContent>
            </Card>
          </div>
        )}
      </DrawerContent>
    </Drawer>
  );
}
