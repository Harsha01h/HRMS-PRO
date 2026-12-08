import { useMemo, useState } from "react";
import { Download, Eye, FileStack, FileUp, UploadCloud } from "lucide-react";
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
import { Skeleton } from "@/components/ui/skeleton";
import { extractApiError } from "@/features/departments/lib/api-error";
import { formatDate } from "@/lib/utils";
import type { DocumentRequestItem } from "@/types/documents";
import { documentsApi } from "../api/documents-api";
import {
  useDocumentCategoriesQuery,
  useMyDocumentRequestsQuery,
  useMyDocumentsQuery,
  useSubmitDocumentRequestMutation,
  useUploadMyDocumentMutation,
} from "../hooks/use-documents";
import {
  formatBytes,
  getDocumentStatusVariant,
  getRequestStatusVariant,
  triggerBlobDownload,
} from "../lib/documents-format";

interface MyDocumentsTabProps {
  onSelectDocument: (id: string) => void;
}

export function MyDocumentsTab({ onSelectDocument }: MyDocumentsTabProps) {
  const myDocsQuery = useMyDocumentsQuery();
  const myReqsQuery = useMyDocumentRequestsQuery();
  const categoriesQuery = useDocumentCategoriesQuery("EMPLOYEE", true);

  const uploadMyMut = useUploadMyDocumentMutation();
  const submitReqMut = useSubmitDocumentRequestMutation();

  const [uploadOpen, setUploadOpen] = useState(false);
  const [catId, setCatId] = useState("");
  const [title, setTitle] = useState("");
  const [desc, setDesc] = useState("");
  const [issueDate, setIssueDate] = useState("");
  const [expiryDate, setExpiryDate] = useState("");
  const [file, setFile] = useState<File | null>(null);
  const [progress, setProgress] = useState<number | null>(null);

  const [activeReq, setActiveReq] = useState<DocumentRequestItem | null>(null);
  const [reqTitle, setReqTitle] = useState("");
  const [reqExpiry, setReqExpiry] = useState("");
  const [reqReason, setReqReason] = useState("");
  const [reqFile, setReqFile] = useState<File | null>(null);
  const [reqProgress, setReqProgress] = useState<number | null>(null);

  const categories = categoriesQuery.data ?? [];
  const selectedCategory = useMemo(
    () => categories.find((c) => c.id === catId) ?? null,
    [categories, catId],
  );

  async function handleUploadOwn(e: React.FormEvent) {
    e.preventDefault();
    if (!catId || !title.trim() || !file) {
      toast.error("Please select category, document title, and file.");
      return;
    }
    if (selectedCategory && file.size > selectedCategory.maximumFileSize) {
      toast.error(`File exceeds allowed limit of ${formatBytes(selectedCategory.maximumFileSize)}.`);
      return;
    }
    try {
      await uploadMyMut.mutateAsync({
        payload: {
          categoryId: catId,
          title: title.trim(),
          description: desc.trim() || undefined,
          issueDate: issueDate || undefined,
          expiryDate: expiryDate || undefined,
          file,
        },
        onProgress: setProgress,
      });
      toast.success("Personal document uploaded and queued if verification is required.");
      setUploadOpen(false);
      setTitle("");
      setDesc("");
      setIssueDate("");
      setExpiryDate("");
      setFile(null);
      setProgress(null);
    } catch (err) {
      toast.error(extractApiError(err, "Upload failed.").message);
      setProgress(null);
    }
  }

  async function handleSubmitRequest(e: React.FormEvent) {
    e.preventDefault();
    if (!activeReq || !reqFile) {
      toast.error("Please attach a valid document file.");
      return;
    }
    try {
      await submitReqMut.mutateAsync({
        requestId: activeReq.id,
        payload: {
          title: reqTitle.trim() || undefined,
          expiryDate: reqExpiry || undefined,
          changeReason: reqReason.trim() || undefined,
          file: reqFile,
        },
        onProgress: setReqProgress,
      });
      toast.success(`Submitted document for request ${activeReq.requestCode}.`);
      setActiveReq(null);
      setReqTitle("");
      setReqExpiry("");
      setReqReason("");
      setReqFile(null);
      setReqProgress(null);
    } catch (err) {
      toast.error(extractApiError(err, "Submission failed.").message);
      setReqProgress(null);
    }
  }

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>Assigned Document Requests</CardTitle>
            <CardDescription>
              Pending or rejected HR collection requests requiring your upload.
            </CardDescription>
          </div>
        </CardHeader>
        <CardContent>
          {myReqsQuery.isLoading ? (
            <Skeleton className="h-28 w-full" />
          ) : !myReqsQuery.data?.length ? (
            <EmptyState
              icon={FileStack}
              title="No assigned requests"
              description="You have no active HR document requests."
            />
          ) : (
            <div className="space-y-3">
              {myReqsQuery.data.map((req) => (
                <div
                  key={req.id}
                  className="flex flex-col justify-between gap-3 rounded-2xl border border-border p-4 sm:flex-row sm:items-center"
                >
                  <div className="space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <Badge variant="outline">{req.requestCode}</Badge>
                      <Badge variant={getRequestStatusVariant(req.status, req.overdue)}>
                        {req.overdue && req.status !== "COMPLETED" && req.status !== "CANCELLED"
                          ? "OVERDUE"
                          : req.status.replace(/_/g, " ")}
                      </Badge>
                      <span className="text-xs text-muted-foreground">{req.documentCategoryName}</span>
                    </div>
                    <div className="font-medium">{req.title}</div>
                    <div className="text-xs text-muted-foreground">{req.instructions}</div>
                    <div className="text-xs text-muted-foreground">
                      Due: <span className={req.overdue ? "font-semibold text-danger" : ""}>{formatDate(req.dueDate)}</span>
                      {req.reviewComment ? ` • Reviewer note: ${req.reviewComment}` : ""}
                    </div>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {req.submittedDocumentId ? (
                      <Button size="sm" variant="outline" onClick={() => onSelectDocument(req.submittedDocumentId!)}>
                        View Submission
                      </Button>
                    ) : null}
                    {req.status === "PENDING" || req.status === "REJECTED" ? (
                      <Button
                        size="sm"
                        onClick={() => {
                          setActiveReq(req);
                          setReqTitle(req.title);
                        }}
                      >
                        <UploadCloud className="mr-1.5 h-3.5 w-3.5" />
                        {req.status === "REJECTED" ? "Resubmit Replacement" : "Upload Requested File"}
                      </Button>
                    ) : null}
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>My Personal Documents</CardTitle>
            <CardDescription>
              View verification statuses, rejection reasons, expiry reminders, and version history.
            </CardDescription>
          </div>
          <Button onClick={() => setUploadOpen(true)}>
            <FileUp className="mr-1.5 h-4 w-4" />
            Upload Personal Document
          </Button>
        </CardHeader>
        <CardContent>
          {myDocsQuery.isLoading ? (
            <Skeleton className="h-44 w-full" />
          ) : myDocsQuery.isError ? (
            <ErrorState
              title="Could not load personal documents"
              description="Please retry loading your documents."
              onRetry={() => myDocsQuery.refetch()}
            />
          ) : !myDocsQuery.data?.length ? (
            <EmptyState
              icon={FileStack}
              title="No documents uploaded yet"
              description="Upload your onboarding or certification documents here."
            />
          ) : (
            <div className="grid gap-3 md:grid-cols-2">
              {myDocsQuery.data.map((doc) => (
                <div key={doc.id} className="space-y-2 rounded-2xl border border-border p-4">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <Badge variant="outline">{doc.documentCode}</Badge>
                      <Badge variant={getDocumentStatusVariant(doc.status)}>
                        {doc.status.replace(/_/g, " ")}
                      </Badge>
                    </div>
                    <Badge variant="default">v{doc.currentVersion}</Badge>
                  </div>
                  <div className="font-semibold">{doc.title}</div>
                  <div className="text-xs text-muted-foreground">
                    {doc.categoryName} • {doc.currentFileName ?? "—"} ({formatBytes(doc.currentFileSize)})
                  </div>
                  {doc.expiryDate ? (
                    <div className={`text-xs ${doc.expired ? "font-semibold text-danger" : "text-muted-foreground"}`}>
                      Expiry: {formatDate(doc.expiryDate)}
                      {!doc.expired && doc.daysUntilExpiry !== null && doc.daysUntilExpiry <= 30
                        ? ` (${doc.daysUntilExpiry} days remaining)`
                        : ""}
                    </div>
                  ) : null}
                  {doc.rejectionReason ? (
                    <div className="rounded-xl bg-danger/10 p-2 text-xs text-danger">
                      Rejected: {doc.rejectionReason}
                    </div>
                  ) : null}
                  <div className="flex flex-wrap gap-2 pt-1">
                    <Button size="sm" variant="outline" onClick={() => onSelectDocument(doc.id)}>
                      <Eye className="mr-1.5 h-3.5 w-3.5" />
                      {doc.status === "REJECTED" ? "Details & Replace" : "Details / Versions"}
                    </Button>
                    <Button
                      size="sm"
                      variant="ghost"
                      onClick={async () => {
                        try {
                          const blob = await documentsApi.fetchBlob(doc.id, undefined, false);
                          triggerBlobDownload(blob, doc.currentFileName || `${doc.documentCode}.pdf`);
                        } catch (err) {
                          toast.error(extractApiError(err, "Download failed.").message);
                        }
                      }}
                    >
                      <Download className="mr-1.5 h-3.5 w-3.5" />
                      Download
                    </Button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      <Modal open={uploadOpen} onOpenChange={setUploadOpen}>
        <ModalContent className="max-w-lg">
          <ModalHeader>
            <ModalTitle>Upload Personal Document</ModalTitle>
            <ModalDescription>
              Accepted files are verified server-side. Documents requiring HR verification enter Pending Verification.
            </ModalDescription>
          </ModalHeader>
          <form className="space-y-3" onSubmit={handleUploadOwn}>
            <div className="space-y-1">
              <Label htmlFor="myUpCat">Document Category *</Label>
              <select
                id="myUpCat"
                className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"
                value={catId}
                onChange={(e) => setCatId(e.target.value)}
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
                  Allowed formats: {selectedCategory.allowedFileTypes} • Max size:{" "}
                  {formatBytes(selectedCategory.maximumFileSize)}
                </p>
              ) : null}
            </div>
            <div className="space-y-1">
              <Label htmlFor="myUpTitle">Document Title *</Label>
              <Input
                id="myUpTitle"
                placeholder="e.g., University Degree Certificate"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                required
              />
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label htmlFor="myUpIssue">Issue Date</Label>
                <Input id="myUpIssue" type="date" value={issueDate} onChange={(e) => setIssueDate(e.target.value)} />
              </div>
              <div className="space-y-1">
                <Label htmlFor="myUpExp">Expiry Date {selectedCategory?.requiresExpiryDate ? "*" : ""}</Label>
                <Input
                  id="myUpExp"
                  type="date"
                  value={expiryDate}
                  onChange={(e) => setExpiryDate(e.target.value)}
                  required={Boolean(selectedCategory?.requiresExpiryDate)}
                />
              </div>
            </div>
            <div className="space-y-1">
              <Label htmlFor="myUpDesc">Notes</Label>
              <Input id="myUpDesc" value={desc} onChange={(e) => setDesc(e.target.value)} />
            </div>
            <div className="space-y-1">
              <Label htmlFor="myUpFile">Document File *</Label>
              <Input id="myUpFile" type="file" onChange={(e) => setFile(e.target.files?.[0] ?? null)} required />
            </div>
            {progress !== null ? <div className="text-xs text-primary">Upload progress: {progress}%</div> : null}
            <div className="flex justify-end gap-2 pt-2">
              <Button type="button" variant="ghost" onClick={() => setUploadOpen(false)}>
                Cancel
              </Button>
              <Button disabled={uploadMyMut.isPending} type="submit">
                {uploadMyMut.isPending ? <Loader /> : "Upload Document"}
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>

      <Modal open={Boolean(activeReq)} onOpenChange={(o) => !o && setActiveReq(null)}>
        <ModalContent className="max-w-lg">
          <ModalHeader>
            <ModalTitle>Submit Requested Document ({activeReq?.requestCode})</ModalTitle>
            <ModalDescription>{activeReq?.instructions}</ModalDescription>
          </ModalHeader>
          <form className="space-y-3" onSubmit={handleSubmitRequest}>
            <div className="space-y-1">
              <Label htmlFor="reqSubTitle">Title</Label>
              <Input id="reqSubTitle" value={reqTitle} onChange={(e) => setReqTitle(e.target.value)} />
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label htmlFor="reqSubExp">Expiry Date (if applicable)</Label>
                <Input id="reqSubExp" type="date" value={reqExpiry} onChange={(e) => setReqExpiry(e.target.value)} />
              </div>
              <div className="space-y-1">
                <Label htmlFor="reqSubReason">Note / Version Reason</Label>
                <Input id="reqSubReason" value={reqReason} onChange={(e) => setReqReason(e.target.value)} />
              </div>
            </div>
            <div className="space-y-1">
              <Label htmlFor="reqSubFile">File *</Label>
              <Input id="reqSubFile" type="file" onChange={(e) => setReqFile(e.target.files?.[0] ?? null)} required />
            </div>
            {reqProgress !== null ? <div className="text-xs text-primary">Upload progress: {reqProgress}%</div> : null}
            <div className="flex justify-end gap-2 pt-2">
              <Button type="button" variant="ghost" onClick={() => setActiveReq(null)}>
                Cancel
              </Button>
              <Button disabled={submitReqMut.isPending} type="submit">
                {submitReqMut.isPending ? <Loader /> : "Submit to HR"}
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>
    </div>
  );
}
