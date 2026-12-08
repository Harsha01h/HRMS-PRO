import { useState } from "react";
import { AlertTriangle, Download, Eye, FileStack, Plus, RefreshCw } from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import { Modal, ModalContent, ModalDescription, ModalHeader, ModalTitle } from "@/components/ui/modal";
import { Pagination } from "@/components/ui/pagination";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { extractApiError } from "@/features/departments/lib/api-error";
import { useEmployeesQuery } from "@/features/employees/hooks/use-employees";
import { formatDate } from "@/lib/utils";
import type { CategoryType, DocumentRequestStatus } from "@/types/documents";
import { documentsApi } from "../api/documents-api";
import {
  useAcknowledgmentReportQuery,
  useCancelDocumentRequestMutation,
  useComplianceReportQuery,
  useCreateCategoryMutation,
  useCreateDocumentRequestMutation,
  useDocumentCategoriesQuery,
  useDocumentRequestsQuery,
  useExpiryReportQuery,
  useRunExpiryCheckMutation,
} from "../hooks/use-documents";
import { formatBytes, getRequestStatusVariant, triggerBlobDownload } from "../lib/documents-format";

interface DocumentRequestsTabProps {
  onSelectDocument: (id: string) => void;
}

export function DocumentRequestsTab({ onSelectDocument }: DocumentRequestsTabProps) {
  const [statusFilter, setStatusFilter] = useState<string>("");
  const [overdueOnly, setOverdueOnly] = useState(false);
  const [page, setPage] = useState(0);

  const [createOpen, setCreateOpen] = useState(false);
  const [empId, setEmpId] = useState("");
  const [catId, setCatId] = useState("");
  const [title, setTitle] = useState("");
  const [instructions, setInstructions] = useState("");
  const [dueDate, setDueDate] = useState("");

  const [cancelTarget, setCancelTarget] = useState<{ id: string; code: string } | null>(null);
  const [cancelReason, setCancelReason] = useState("");

  const reqsQuery = useDocumentRequestsQuery({
    status: (statusFilter as DocumentRequestStatus) || undefined,
    overdueOnly: overdueOnly || undefined,
    page,
    size: 12,
  });
  const empCategoriesQuery = useDocumentCategoriesQuery("EMPLOYEE", true);
  const employeesQuery = useEmployeesQuery({
    page: 0,
    size: 100,
    sortBy: "name",
    sortDir: "asc",
  });

  const createMut = useCreateDocumentRequestMutation();
  const cancelMut = useCancelDocumentRequestMutation();

  async function handleCreateRequest(e: React.FormEvent) {
    e.preventDefault();
    if (!empId || !catId || !title.trim() || !instructions.trim() || !dueDate) {
      toast.error("All document request fields are required.");
      return;
    }
    try {
      await createMut.mutateAsync({
        employeeId: empId,
        documentCategoryId: catId,
        title: title.trim(),
        instructions: instructions.trim(),
        dueDate,
      });
      toast.success("Document request sent to employee.");
      setCreateOpen(false);
      setTitle("");
      setInstructions("");
      setDueDate("");
    } catch (err) {
      toast.error(extractApiError(err, "Unable to create request.").message);
    }
  }

  async function handleCancelRequest(e: React.FormEvent) {
    e.preventDefault();
    if (!cancelTarget || !cancelReason.trim()) {
      toast.error("Cancellation reason is required.");
      return;
    }
    try {
      await cancelMut.mutateAsync({ requestId: cancelTarget.id, reason: cancelReason.trim() });
      toast.success(`Cancelled request ${cancelTarget.code}.`);
      setCancelTarget(null);
      setCancelReason("");
    } catch (err) {
      toast.error(extractApiError(err, "Cancellation failed.").message);
    }
  }

  return (
    <div className="space-y-4">
      <Card>
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>Document Collection Requests</CardTitle>
            <CardDescription>
              Request documents from employees with due dates and automatic completion upon verification.
            </CardDescription>
          </div>
          <Button onClick={() => setCreateOpen(true)}>
            <Plus className="mr-1.5 h-4 w-4" />
            New Document Request
          </Button>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="flex flex-wrap items-center gap-3">
            <select
              className="h-10 rounded-xl border border-border bg-background px-3 text-sm"
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All Statuses</option>
              <option value="PENDING">Pending</option>
              <option value="UNDER_REVIEW">Under Review</option>
              <option value="REJECTED">Rejected</option>
              <option value="COMPLETED">Completed</option>
              <option value="CANCELLED">Cancelled</option>
            </select>
            <label className="flex items-center gap-2 text-xs text-muted-foreground">
              <input
                type="checkbox"
                checked={overdueOnly}
                onChange={(e) => {
                  setOverdueOnly(e.target.checked);
                  setPage(0);
                }}
              />
              Overdue requests only
            </label>
          </div>

          {reqsQuery.isLoading ? (
            <Skeleton className="h-44 w-full" />
          ) : !reqsQuery.data?.items.length ? (
            <EmptyState
              icon={FileStack}
              title="No document requests found"
              description="Create a document request to collect files from employees."
            />
          ) : (
            <>
              <div className="overflow-x-auto rounded-2xl border border-border">
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Request</TableHead>
                      <TableHead>Employee</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Due Date</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead className="text-right">Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {reqsQuery.data.items.map((r) => (
                      <TableRow key={r.id}>
                        <TableCell>
                          <div className="font-medium">{r.title}</div>
                          <div className="text-xs text-muted-foreground">{r.requestCode}</div>
                        </TableCell>
                        <TableCell>
                          <div className="text-sm font-medium">{r.employeeName}</div>
                          <div className="text-xs text-muted-foreground">
                            {r.employeeCode} • {r.departmentName}
                          </div>
                        </TableCell>
                        <TableCell className="text-sm">{r.documentCategoryName}</TableCell>
                        <TableCell className="text-xs">
                          <span className={r.overdue ? "font-semibold text-danger" : ""}>
                            {formatDate(r.dueDate)}
                          </span>
                        </TableCell>
                        <TableCell>
                          <div className="flex flex-wrap gap-1.5">
                            <Badge variant={getRequestStatusVariant(r.status, r.overdue)}>
                              {r.status.replace(/_/g, " ")}
                            </Badge>
                            {r.overdue ? <Badge variant="danger">Overdue</Badge> : null}
                          </div>
                        </TableCell>
                        <TableCell className="text-right">
                          <div className="flex justify-end gap-1.5">
                            {r.submittedDocumentId ? (
                              <Button
                                size="sm"
                                variant="outline"
                                onClick={() => onSelectDocument(r.submittedDocumentId!)}
                              >
                                <Eye className="mr-1 h-3.5 w-3.5" />
                                Review Submission
                              </Button>
                            ) : null}
                            {r.status !== "COMPLETED" && r.status !== "CANCELLED" ? (
                              <Button
                                size="sm"
                                variant="ghost"
                                onClick={() => setCancelTarget({ id: r.id, code: r.requestCode })}
                              >
                                Cancel
                              </Button>
                            ) : null}
                          </div>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </div>
              <Pagination
                page={reqsQuery.data.page + 1}
                totalPages={Math.max(1, reqsQuery.data.totalPages)}
                onPrevious={() => setPage((p) => Math.max(0, p - 1))}
                onNext={() => setPage((p) => p + 1)}
              />
            </>
          )}
        </CardContent>
      </Card>

      <Modal open={createOpen} onOpenChange={setCreateOpen}>
        <ModalContent className="max-w-lg">
          <ModalHeader>
            <ModalTitle>Create Employee Document Request</ModalTitle>
            <ModalDescription>
              The selected employee will receive an immediate notification and see the task in My Documents.
            </ModalDescription>
          </ModalHeader>
          <form className="space-y-3" onSubmit={handleCreateRequest}>
            <div className="space-y-1">
              <Label htmlFor="reqEmp">Employee *</Label>
              <select
                id="reqEmp"
                className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"
                value={empId}
                onChange={(e) => setEmpId(e.target.value)}
                required
              >
                <option value="">Select employee...</option>
                {(employeesQuery.data?.items ?? []).map((emp) => (
                  <option key={emp.id} value={emp.id}>
                    {emp.employeeCode} — {emp.firstName} {emp.lastName}
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1">
              <Label htmlFor="reqCat">Document Category *</Label>
              <select
                id="reqCat"
                className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"
                value={catId}
                onChange={(e) => setCatId(e.target.value)}
                required
              >
                <option value="">Select employee category...</option>
                {(empCategoriesQuery.data ?? []).map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label htmlFor="reqTitle">Request Title *</Label>
                <Input
                  id="reqTitle"
                  placeholder="e.g., Signed Joining Pack"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  required
                />
              </div>
              <div className="space-y-1">
                <Label htmlFor="reqDue">Due Date *</Label>
                <Input id="reqDue" type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} required />
              </div>
            </div>
            <div className="space-y-1">
              <Label htmlFor="reqInst">Instructions *</Label>
              <Input
                id="reqInst"
                placeholder="Specify what needs to be uploaded..."
                value={instructions}
                onChange={(e) => setInstructions(e.target.value)}
                required
              />
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <Button type="button" variant="ghost" onClick={() => setCreateOpen(false)}>
                Cancel
              </Button>
              <Button disabled={createMut.isPending} type="submit">
                {createMut.isPending ? <Loader /> : "Send Request"}
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>

      <Modal open={Boolean(cancelTarget)} onOpenChange={(o) => !o && setCancelTarget(null)}>
        <ModalContent className="max-w-md">
          <ModalHeader>
            <ModalTitle>Cancel Request {cancelTarget?.code}</ModalTitle>
          </ModalHeader>
          <form className="space-y-3" onSubmit={handleCancelRequest}>
            <div className="space-y-1">
              <Label htmlFor="reqCancelReason">Cancellation Reason *</Label>
              <Input
                id="reqCancelReason"
                value={cancelReason}
                onChange={(e) => setCancelReason(e.target.value)}
                required
              />
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="ghost" onClick={() => setCancelTarget(null)}>
                Back
              </Button>
              <Button variant="danger" disabled={cancelMut.isPending} type="submit">
                Confirm Cancel
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>
    </div>
  );
}

interface ReportsAndCategoriesTabProps {
  onSelectDocument: (id: string) => void;
}

export function ReportsAndCategoriesTab({ onSelectDocument }: ReportsAndCategoriesTabProps) {
  const expiryQuery = useExpiryReportQuery(60);
  const complianceQuery = useComplianceReportQuery();
  const ackReportQuery = useAcknowledgmentReportQuery();
  const categoriesQuery = useDocumentCategoriesQuery(undefined, false);

  const runExpiryMut = useRunExpiryCheckMutation();
  const createCatMut = useCreateCategoryMutation();

  const [catOpen, setCatOpen] = useState(false);
  const [name, setName] = useState("");
  const [code, setCode] = useState("");
  const [desc, setDesc] = useState("");
  const [catType, setCatType] = useState<CategoryType>("EMPLOYEE");
  const [required, setRequired] = useState(false);
  const [requiresVerification, setRequiresVerification] = useState(true);
  const [requiresExpiryDate, setRequiresExpiryDate] = useState(false);
  const [allowedTypes, setAllowedTypes] = useState("PDF,JPEG,PNG");
  const [maxMb, setMaxMb] = useState("10");
  const [sensitive, setSensitive] = useState(false);

  async function handleCreateCategory(e: React.FormEvent) {
    e.preventDefault();
    if (!name.trim() || !code.trim()) {
      toast.error("Category name and code are required.");
      return;
    }
    const maxBytes = Math.min(10 * 1024 * 1024, Math.max(1024, Number(maxMb || "10") * 1024 * 1024));
    try {
      await createCatMut.mutateAsync({
        name: name.trim(),
        code: code.trim().toUpperCase(),
        description: desc.trim() || undefined,
        categoryType: catType,
        required,
        requiresVerification,
        requiresExpiryDate,
        allowedFileTypes: allowedTypes,
        maximumFileSize: maxBytes,
        active: true,
        sensitive,
      });
      toast.success(`Created document category ${code.trim().toUpperCase()}.`);
      setCatOpen(false);
      setName("");
      setCode("");
      setDesc("");
    } catch (err) {
      toast.error(extractApiError(err, "Category creation failed.").message);
    }
  }

  return (
    <div className="space-y-6">
      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between gap-2">
            <div>
              <CardTitle>Expiry &amp; Reminder Tracking</CardTitle>
              <CardDescription>7 / 30 / 60-day expiry windows, expired files, and overdue requests.</CardDescription>
            </div>
            <Button
              size="sm"
              variant="outline"
              disabled={runExpiryMut.isPending}
              onClick={async () => {
                try {
                  const res = await runExpiryMut.mutateAsync();
                  toast.success(
                    `Expiry check complete: ${res.markedExpiredCount} marked expired, ${res.expiryRemindersDispatched + res.requestRemindersDispatched} reminders queued.`,
                  );
                } catch (err) {
                  toast.error(extractApiError(err, "Failed to run expiry check.").message);
                }
              }}
            >
              <RefreshCw className="mr-1.5 h-3.5 w-3.5" />
              Run Expiry Check
            </Button>
          </CardHeader>
          <CardContent className="space-y-4">
            {expiryQuery.data ? (
              <>
                <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 text-center">
                  <div className="rounded-xl border border-border p-3">
                    <div className="text-lg font-bold">{expiryQuery.data.expiring7DaysCount}</div>
                    <div className="text-xs text-muted-foreground">&le; 7 Days</div>
                  </div>
                  <div className="rounded-xl border border-border p-3">
                    <div className="text-lg font-bold">{expiryQuery.data.expiring30DaysCount}</div>
                    <div className="text-xs text-muted-foreground">&le; 30 Days</div>
                  </div>
                  <div className="rounded-xl border border-border p-3">
                    <div className="text-lg font-bold">{expiryQuery.data.expiring60DaysCount}</div>
                    <div className="text-xs text-muted-foreground">&le; 60 Days</div>
                  </div>
                  <div className="rounded-xl border border-border p-3">
                    <div className="text-lg font-bold text-danger">{expiryQuery.data.expiredCount}</div>
                    <div className="text-xs text-muted-foreground">Expired</div>
                  </div>
                </div>
                {expiryQuery.data.expiringWithinWindow.length > 0 || expiryQuery.data.expiredDocuments.length > 0 ? (
                  <div className="space-y-2 text-xs">
                    {[...expiryQuery.data.expiredDocuments, ...expiryQuery.data.expiringWithinWindow]
                      .slice(0, 6)
                      .map((doc) => (
                        <div key={doc.id} className="flex items-center justify-between rounded-xl border border-border p-2.5">
                          <div>
                            <div className="font-medium">
                              {doc.documentCode} — {doc.title}
                            </div>
                            <div className="text-muted-foreground">
                              {doc.ownerEmployeeName ?? "Company"} • Expiry:{" "}
                              {doc.expiryDate ? formatDate(doc.expiryDate) : "—"}
                            </div>
                          </div>
                          <Button size="sm" variant="ghost" onClick={() => onSelectDocument(doc.id)}>
                            Open
                          </Button>
                        </div>
                      ))}
                  </div>
                ) : (
                  <p className="text-xs text-muted-foreground">No expiring or expired documents within 60 days.</p>
                )}
              </>
            ) : (
              <Skeleton className="h-32 w-full" />
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between gap-2">
            <div>
              <CardTitle>Configured Compliance &amp; Completeness</CardTitle>
              <CardDescription>Measured against required EMPLOYEE categories configured by HR.</CardDescription>
            </div>
            <Button
              size="sm"
              variant="outline"
              onClick={async () => {
                try {
                  const blob = await documentsApi.exportComplianceCsv();
                  triggerBlobDownload(blob, "document-compliance-report.csv");
                } catch (err) {
                  toast.error(extractApiError(err, "CSV export failed.").message);
                }
              }}
            >
              <Download className="mr-1.5 h-3.5 w-3.5" />
              Export CSV
            </Button>
          </CardHeader>
          <CardContent className="space-y-3">
            {complianceQuery.data ? (
              <>
                <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-border p-3 text-sm">
                  <span>
                    Overall Employee Coverage:{" "}
                    <strong>
                      {complianceQuery.data.fullyCoveredEmployees} / {complianceQuery.data.totalEvaluatedEmployees}
                    </strong>{" "}
                    employees ({complianceQuery.data.overallCompletenessPercentage}%)
                  </span>
                  <Badge variant="outline">{complianceQuery.data.requiredCategoryCount} required category(s)</Badge>
                </div>
                <div className="flex items-start gap-2 rounded-xl bg-secondary/40 p-2.5 text-xs text-muted-foreground">
                  <AlertTriangle className="mt-0.5 h-3.5 w-3.5 shrink-0 text-warning" />
                  <span>{complianceQuery.data.disclaimer}</span>
                </div>
                <div className="space-y-1.5 text-xs">
                  {complianceQuery.data.departmentCompliance.map((dc) => (
                    <div key={dc.departmentCode} className="flex justify-between border-b border-border/60 py-1.5">
                      <span>{dc.departmentName}</span>
                      <span className="font-medium">
                        {dc.fullyCoveredEmployees}/{dc.employeeCount} ({dc.completenessPercentage}%)
                      </span>
                    </div>
                  ))}
                </div>
              </>
            ) : (
              <Skeleton className="h-32 w-full" />
            )}
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Company Policy Acknowledgment Report</CardTitle>
          <CardDescription>Version-specific acknowledgment coverage across active employees.</CardDescription>
        </CardHeader>
        <CardContent>
          {!ackReportQuery.data?.length ? (
            <EmptyState
              icon={FileStack}
              title="No policies requiring acknowledgment"
              description="Published company documents configured for acknowledgment appear here."
            />
          ) : (
            <div className="overflow-x-auto rounded-2xl border border-border">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Policy</TableHead>
                    <TableHead>Version</TableHead>
                    <TableHead>Acknowledged</TableHead>
                    <TableHead>Pending</TableHead>
                    <TableHead>Completion</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {ackReportQuery.data.map((row) => (
                    <TableRow key={row.documentId}>
                      <TableCell>
                        <div className="font-medium">{row.title}</div>
                        <div className="text-xs text-muted-foreground">{row.documentCode}</div>
                      </TableCell>
                      <TableCell>v{row.requiredVersion}</TableCell>
                      <TableCell>
                        {row.acknowledgedCount} / {row.targetEmployeeCount}
                      </TableCell>
                      <TableCell>{row.pendingCount}</TableCell>
                      <TableCell>
                        <Badge variant={row.completionPercentage === 100 ? "success" : "warning"}>
                          {row.completionPercentage}%
                        </Badge>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>Configurable Document Categories</CardTitle>
            <CardDescription>
              Configure file type constraints, maximum file sizes, verification requirements, and expiry tracking.
            </CardDescription>
          </div>
          <Button onClick={() => setCatOpen(true)}>
            <Plus className="mr-1.5 h-4 w-4" />
            Create Document Category
          </Button>
        </CardHeader>
        <CardContent>
          <div className="overflow-x-auto rounded-2xl border border-border">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Category</TableHead>
                  <TableHead>Type</TableHead>
                  <TableHead>Allowed Formats</TableHead>
                  <TableHead>Max Size</TableHead>
                  <TableHead>Rules</TableHead>
                  <TableHead>Status</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {(categoriesQuery.data ?? []).map((cat) => (
                  <TableRow key={cat.id}>
                    <TableCell>
                      <div className="font-medium">{cat.name}</div>
                      <div className="text-xs text-muted-foreground">{cat.code}</div>
                    </TableCell>
                    <TableCell>
                      <Badge variant="outline">{cat.categoryType}</Badge>
                    </TableCell>
                    <TableCell className="text-xs">{cat.allowedFileTypes}</TableCell>
                    <TableCell className="text-xs">{formatBytes(cat.maximumFileSize)}</TableCell>
                    <TableCell className="text-xs text-muted-foreground">
                      {[
                        cat.required ? "Required" : "Optional",
                        cat.requiresVerification ? "Verify" : "Auto-OK",
                        cat.requiresExpiryDate ? "Expiry Req" : null,
                        cat.sensitive ? "Sensitive" : null,
                      ]
                        .filter(Boolean)
                        .join(" • ")}
                    </TableCell>
                    <TableCell>
                      <Badge variant={cat.active ? "success" : "outline"}>
                        {cat.active ? "Active" : "Inactive"}
                      </Badge>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        </CardContent>
      </Card>

      <Modal open={catOpen} onOpenChange={setCatOpen}>
        <ModalContent className="max-w-lg">
          <ModalHeader>
            <ModalTitle>Create Document Category</ModalTitle>
            <ModalDescription>
              Permitted file formats are restricted server-side to verified PDF, DOCX, XLSX, JPEG, and PNG.
            </ModalDescription>
          </ModalHeader>
          <form className="space-y-3" onSubmit={handleCreateCategory}>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label htmlFor="catName">Name *</Label>
                <Input id="catName" value={name} onChange={(e) => setName(e.target.value)} required />
              </div>
              <div className="space-y-1">
                <Label htmlFor="catCode">Code *</Label>
                <Input
                  id="catCode"
                  placeholder="e.g., EMP_MEDICAL_FITNESS"
                  value={code}
                  onChange={(e) => setCode(e.target.value)}
                  required
                />
              </div>
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label htmlFor="catType">Category Type</Label>
                <select
                  id="catType"
                  className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"
                  value={catType}
                  onChange={(e) => setCatType(e.target.value as CategoryType)}
                >
                  <option value="EMPLOYEE">EMPLOYEE</option>
                  <option value="COMPANY">COMPANY</option>
                  <option value="RECRUITMENT">RECRUITMENT</option>
                  <option value="PAYROLL">PAYROLL</option>
                </select>
              </div>
              <div className="space-y-1">
                <Label htmlFor="catMax">Max Size (MB, up to 10)</Label>
                <Input id="catMax" type="number" min="1" max="10" value={maxMb} onChange={(e) => setMaxMb(e.target.value)} />
              </div>
            </div>
            <div className="space-y-1">
              <Label htmlFor="catAllowed">Allowed Formats (CSV)</Label>
              <Input id="catAllowed" value={allowedTypes} onChange={(e) => setAllowedTypes(e.target.value)} />
            </div>
            <div className="space-y-1">
              <Label htmlFor="catDesc">Description</Label>
              <Input id="catDesc" value={desc} onChange={(e) => setDesc(e.target.value)} />
            </div>
            <div className="grid gap-2 sm:grid-cols-2 text-xs text-muted-foreground">
              <label className="flex items-center gap-2">
                <input type="checkbox" checked={required} onChange={(e) => setRequired(e.target.checked)} />
                Required for completeness
              </label>
              <label className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={requiresVerification}
                  onChange={(e) => setRequiresVerification(e.target.checked)}
                />
                Requires HR verification
              </label>
              <label className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={requiresExpiryDate}
                  onChange={(e) => setRequiresExpiryDate(e.target.checked)}
                />
                Requires expiry date
              </label>
              <label className="flex items-center gap-2">
                <input type="checkbox" checked={sensitive} onChange={(e) => setSensitive(e.target.checked)} />
                Sensitive (never company-wide)
              </label>
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <Button type="button" variant="ghost" onClick={() => setCatOpen(false)}>
                Cancel
              </Button>
              <Button disabled={createCatMut.isPending} type="submit">
                {createCatMut.isPending ? <Loader /> : "Save Category"}
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>
    </div>
  );
}
