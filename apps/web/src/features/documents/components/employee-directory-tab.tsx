import { useMemo, useState } from "react";
import { CheckCircle2, Download, Eye, FileStack, Plus, Search, XCircle } from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { ErrorState } from "@/components/ui/error-state";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import { Modal, ModalContent, ModalDescription, ModalHeader, ModalTitle } from "@/components/ui/modal";
import { Pagination } from "@/components/ui/pagination";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { useDepartmentsQuery } from "@/features/departments/hooks/use-departments";
import { extractApiError } from "@/features/departments/lib/api-error";
import { useEmployeesQuery } from "@/features/employees/hooks/use-employees";
import { formatDate } from "@/lib/utils";
import type { DocumentStatus, DocumentVisibility } from "@/types/documents";
import { documentsApi } from "../api/documents-api";
import {
  useDocumentCategoriesQuery,
  useDocumentsQuery,
  useRejectDocumentMutation,
  useUploadDocumentMutation,
  useVerifyDocumentMutation,
} from "../hooks/use-documents";
import { formatBytes, getDocumentStatusVariant, triggerBlobDownload } from "../lib/documents-format";

interface EmployeeDirectoryTabProps {
  initialStatusFilter?: DocumentStatus;
  onSelectDocument: (id: string) => void;
}

export function EmployeeDirectoryTab({ initialStatusFilter, onSelectDocument }: EmployeeDirectoryTabProps) {
  const [search, setSearch] = useState("");
  const [departmentId, setDepartmentId] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [statusFilter, setStatusFilter] = useState<string>(initialStatusFilter ?? "");
  const [expiring30, setExpiring30] = useState(false);
  const [includeArchived, setIncludeArchived] = useState(false);
  const [page, setPage] = useState(0);

  const [uploadOpen, setUploadOpen] = useState(false);
  const [empId, setEmpId] = useState("");
  const [uploadCategoryId, setUploadCategoryId] = useState("");
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [issueDate, setIssueDate] = useState("");
  const [expiryDate, setExpiryDate] = useState("");
  const [visibility, setVisibility] = useState<DocumentVisibility>("OWNER_AND_AUTHORIZED_HR");
  const [file, setFile] = useState<File | null>(null);
  const [progress, setProgress] = useState<number | null>(null);

  const [rejectTarget, setRejectTarget] = useState<{ id: string; code: string } | null>(null);
  const [rejectReason, setRejectReason] = useState("");

  const categoriesQuery = useDocumentCategoriesQuery("EMPLOYEE", true);
  const departmentsQuery = useDepartmentsQuery({
    page: 0,
    size: 100,
    sortBy: "departmentName",
    sortDir: "asc",
  });
  const employeesQuery = useEmployeesQuery({
    page: 0,
    size: 100,
    sortBy: "name",
    sortDir: "asc",
  });

  const docsQuery = useDocumentsQuery({
    departmentId: departmentId || undefined,
    categoryId: categoryId || undefined,
    status: (statusFilter as DocumentStatus) || undefined,
    expiringWithinDays30: expiring30 || undefined,
    includeArchived,
    search,
    page,
    size: 12,
  });

  const uploadMut = useUploadDocumentMutation();
  const verifyMut = useVerifyDocumentMutation();
  const rejectMut = useRejectDocumentMutation();

  const categories = categoriesQuery.data ?? [];
  const selectedCategory = useMemo(
    () => categories.find((c) => c.id === uploadCategoryId) ?? null,
    [categories, uploadCategoryId],
  );

  async function handleUpload(e: React.FormEvent) {
    e.preventDefault();
    if (!empId || !uploadCategoryId || !title.trim() || !file) {
      toast.error("Please select employee, category, title, and document file.");
      return;
    }
    if (selectedCategory && file.size > selectedCategory.maximumFileSize) {
      toast.error(`Selected file exceeds category limit (${formatBytes(selectedCategory.maximumFileSize)}).`);
      return;
    }
    try {
      await uploadMut.mutateAsync({
        payload: {
          employeeId: empId,
          categoryId: uploadCategoryId,
          title: title.trim(),
          description: description.trim() || undefined,
          issueDate: issueDate || undefined,
          expiryDate: expiryDate || undefined,
          visibility,
          file,
        },
        onProgress: setProgress,
      });
      toast.success("Document uploaded successfully.");
      setUploadOpen(false);
      setTitle("");
      setDescription("");
      setIssueDate("");
      setExpiryDate("");
      setFile(null);
      setProgress(null);
    } catch (err) {
      toast.error(extractApiError(err, "Upload failed.").message);
      setProgress(null);
    }
  }

  async function handleQuickVerify(id: string, code: string) {
    try {
      await verifyMut.mutateAsync({ id, reason: "Verified by HR" });
      toast.success(`Verified ${code}.`);
    } catch (err) {
      toast.error(extractApiError(err, "Verification failed.").message);
    }
  }

  async function handleQuickReject(e: React.FormEvent) {
    e.preventDefault();
    if (!rejectTarget || !rejectReason.trim()) {
      toast.error("A rejection reason is required.");
      return;
    }
    try {
      await rejectMut.mutateAsync({ id: rejectTarget.id, reason: rejectReason.trim() });
      toast.success(`Rejected ${rejectTarget.code}.`);
      setRejectTarget(null);
      setRejectReason("");
    } catch (err) {
      toast.error(extractApiError(err, "Rejection failed.").message);
    }
  }

  return (
    <div className="space-y-4">
      <Card>
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>
              {initialStatusFilter === "PENDING_VERIFICATION"
                ? "Document Verification Queue"
                : "Employee Document Directory"}
            </CardTitle>
            <CardDescription>
              Filter, preview, verify, reject, and track versioned employee documents securely.
            </CardDescription>
          </div>
          <Button onClick={() => setUploadOpen(true)}>
            <Plus className="mr-1.5 h-4 w-4" />
            Upload Employee Document
          </Button>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid gap-3 md:grid-cols-5">
            <div className="relative md:col-span-2">
              <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
              <Input
                className="pl-9"
                placeholder="Search title, document code, or category..."
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(0);
                }}
              />
            </div>
            <select
              className="h-10 rounded-xl border border-border bg-background px-3 text-sm"
              value={departmentId}
              onChange={(e) => {
                setDepartmentId(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All Departments</option>
              {(departmentsQuery.data?.items ?? []).map((d) => (
                <option key={d.id} value={d.id}>
                  {d.departmentName}
                </option>
              ))}
            </select>
            <select
              className="h-10 rounded-xl border border-border bg-background px-3 text-sm"
              value={categoryId}
              onChange={(e) => {
                setCategoryId(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All Categories</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
            <select
              className="h-10 rounded-xl border border-border bg-background px-3 text-sm"
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All Active Statuses</option>
              <option value="PENDING_VERIFICATION">Pending Verification</option>
              <option value="VERIFIED">Verified</option>
              <option value="REJECTED">Rejected</option>
              <option value="EXPIRED">Expired</option>
              <option value="ARCHIVED">Archived</option>
            </select>
          </div>

          <div className="flex flex-wrap gap-4 text-xs text-muted-foreground">
            <label className="flex items-center gap-1.5">
              <input
                type="checkbox"
                checked={expiring30}
                onChange={(e) => {
                  setExpiring30(e.target.checked);
                  setPage(0);
                }}
              />
              Expiring within 30 days
            </label>
            <label className="flex items-center gap-1.5">
              <input
                type="checkbox"
                checked={includeArchived}
                onChange={(e) => {
                  setIncludeArchived(e.target.checked);
                  setPage(0);
                }}
              />
              Include archived documents
            </label>
          </div>

          {docsQuery.isLoading ? (
            <Skeleton className="h-56 w-full" />
          ) : docsQuery.isError ? (
            <ErrorState
              title="Documents unavailable"
              description="Could not load documents right now."
              onRetry={() => docsQuery.refetch()}
            />
          ) : !docsQuery.data?.items.length ? (
            <EmptyState
              icon={FileStack}
              title="No matching documents"
              description="Adjust filters or upload a document for an employee."
            />
          ) : (
            <>
              <div className="overflow-x-auto rounded-2xl border border-border">
                <Table>
                  <TableHeader>
                    <TableRow>
                      <TableHead>Document</TableHead>
                      <TableHead>Employee</TableHead>
                      <TableHead>Category</TableHead>
                      <TableHead>Version / Size</TableHead>
                      <TableHead>Expiry</TableHead>
                      <TableHead>Status</TableHead>
                      <TableHead className="text-right">Actions</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {docsQuery.data.items.map((doc) => (
                      <TableRow key={doc.id}>
                        <TableCell>
                          <div className="font-medium">{doc.title}</div>
                          <div className="text-xs text-muted-foreground">{doc.documentCode}</div>
                        </TableCell>
                        <TableCell>
                          {doc.ownerEmployeeName ? (
                            <div>
                              <div className="text-sm font-medium">{doc.ownerEmployeeName}</div>
                              <div className="text-xs text-muted-foreground">
                                {doc.ownerEmployeeCode} • {doc.ownerDepartmentName ?? "—"}
                              </div>
                            </div>
                          ) : (
                            <span className="text-xs text-muted-foreground">Organization</span>
                          )}
                        </TableCell>
                        <TableCell className="text-sm">{doc.categoryName}</TableCell>
                        <TableCell className="text-xs text-muted-foreground">
                          <div>v{doc.currentVersion}</div>
                          <div>{formatBytes(doc.currentFileSize)}</div>
                        </TableCell>
                        <TableCell className="text-xs">
                          {doc.expiryDate ? (
                            <span className={doc.expired ? "font-semibold text-danger" : ""}>
                              {formatDate(doc.expiryDate)}
                            </span>
                          ) : (
                            "—"
                          )}
                        </TableCell>
                        <TableCell>
                          <Badge variant={getDocumentStatusVariant(doc.status)}>
                            {doc.status.replace(/_/g, " ")}
                          </Badge>
                        </TableCell>
                        <TableCell className="text-right">
                          <div className="flex justify-end gap-1.5">
                            <Button
                              size="sm"
                              variant="ghost"
                              onClick={() => onSelectDocument(doc.id)}
                              title="Details & Preview"
                            >
                              <Eye className="h-3.5 w-3.5" />
                            </Button>
                            <Button
                              size="sm"
                              variant="ghost"
                              title="Download"
                              onClick={async () => {
                                try {
                                  const blob = await documentsApi.fetchBlob(doc.id, undefined, false);
                                  triggerBlobDownload(blob, doc.currentFileName || `${doc.documentCode}.pdf`);
                                } catch (err) {
                                  toast.error(extractApiError(err, "Download failed.").message);
                                }
                              }}
                            >
                              <Download className="h-3.5 w-3.5" />
                            </Button>
                            {doc.status === "PENDING_VERIFICATION" ? (
                              <>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  disabled={verifyMut.isPending}
                                  onClick={() => handleQuickVerify(doc.id, doc.documentCode)}
                                  title="Verify"
                                >
                                  <CheckCircle2 className="h-3.5 w-3.5 text-success" />
                                </Button>
                                <Button
                                  size="sm"
                                  variant="outline"
                                  onClick={() => setRejectTarget({ id: doc.id, code: doc.documentCode })}
                                  title="Reject"
                                >
                                  <XCircle className="h-3.5 w-3.5 text-danger" />
                                </Button>
                              </>
                            ) : null}
                          </div>
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </div>
              <Pagination
                page={docsQuery.data.page + 1}
                totalPages={Math.max(1, docsQuery.data.totalPages)}
                onPrevious={() => setPage((p) => Math.max(0, p - 1))}
                onNext={() => setPage((p) => p + 1)}
              />
            </>
          )}
        </CardContent>
      </Card>

      <Modal open={uploadOpen} onOpenChange={setUploadOpen}>
        <ModalContent className="max-w-lg">
          <ModalHeader>
            <ModalTitle>Upload Employee Document</ModalTitle>
            <ModalDescription>
              Files are validated by signature, hashed with SHA-256, and stored outside web roots.
            </ModalDescription>
          </ModalHeader>
          <form className="space-y-3" onSubmit={handleUpload}>
            <div className="space-y-1">
              <Label htmlFor="hrUpEmp">Employee *</Label>
              <select
                id="hrUpEmp"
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
              <Label htmlFor="hrUpCat">Category *</Label>
              <select
                id="hrUpCat"
                className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"
                value={uploadCategoryId}
                onChange={(e) => setUploadCategoryId(e.target.value)}
                required
              >
                <option value="">Select category...</option>
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name} {c.requiresExpiryDate ? "(Expiry Required)" : ""}
                  </option>
                ))}
              </select>
              {selectedCategory ? (
                <p className="text-xs text-muted-foreground">
                  Allowed: {selectedCategory.allowedFileTypes} • Max:{" "}
                  {formatBytes(selectedCategory.maximumFileSize)}
                </p>
              ) : null}
            </div>
            <div className="space-y-1">
              <Label htmlFor="hrUpTitle">Document Title *</Label>
              <Input
                id="hrUpTitle"
                placeholder="e.g., B.Tech Degree Certificate"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                required
              />
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label htmlFor="hrUpIssue">Issue Date</Label>
                <Input id="hrUpIssue" type="date" value={issueDate} onChange={(e) => setIssueDate(e.target.value)} />
              </div>
              <div className="space-y-1">
                <Label htmlFor="hrUpExp">Expiry Date {selectedCategory?.requiresExpiryDate ? "*" : ""}</Label>
                <Input
                  id="hrUpExp"
                  type="date"
                  value={expiryDate}
                  onChange={(e) => setExpiryDate(e.target.value)}
                  required={Boolean(selectedCategory?.requiresExpiryDate)}
                />
              </div>
            </div>
            <div className="space-y-1">
              <Label htmlFor="hrUpVis">Visibility</Label>
              <select
                id="hrUpVis"
                className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"
                value={visibility}
                onChange={(e) => setVisibility(e.target.value as DocumentVisibility)}
              >
                <option value="OWNER_AND_AUTHORIZED_HR">Owner &amp; Authorized HR</option>
                <option value="PRIVATE">Private (Owner Only)</option>
                {!selectedCategory?.sensitive ? (
                  <option value="AUTHORIZED_DEPARTMENT">Authorized Department</option>
                ) : null}
              </select>
            </div>
            <div className="space-y-1">
              <Label htmlFor="hrUpDesc">Description</Label>
              <Input
                id="hrUpDesc"
                placeholder="Optional notes"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
              />
            </div>
            <div className="space-y-1">
              <Label htmlFor="hrUpFile">File *</Label>
              <Input id="hrUpFile" type="file" onChange={(e) => setFile(e.target.files?.[0] ?? null)} required />
            </div>
            {progress !== null ? (
              <div className="text-xs text-primary">Upload progress: {progress}%</div>
            ) : null}
            <div className="flex justify-end gap-2 pt-2">
              <Button type="button" variant="ghost" onClick={() => setUploadOpen(false)}>
                Cancel
              </Button>
              <Button disabled={uploadMut.isPending} type="submit">
                {uploadMut.isPending ? <Loader /> : "Upload Document"}
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>

      <Modal open={Boolean(rejectTarget)} onOpenChange={(o) => !o && setRejectTarget(null)}>
        <ModalContent className="max-w-md">
          <ModalHeader>
            <ModalTitle>Reject Document {rejectTarget?.code}</ModalTitle>
            <ModalDescription>
              Provide a clear reason so the employee can upload a replacement version.
            </ModalDescription>
          </ModalHeader>
          <form className="space-y-3" onSubmit={handleQuickReject}>
            <div className="space-y-1">
              <Label htmlFor="quickRejectReason">Rejection Reason *</Label>
              <Input
                id="quickRejectReason"
                value={rejectReason}
                onChange={(e) => setRejectReason(e.target.value)}
                required
              />
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="ghost" onClick={() => setRejectTarget(null)}>
                Cancel
              </Button>
              <Button variant="danger" disabled={rejectMut.isPending} type="submit">
                Confirm Rejection
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>
    </div>
  );
}
