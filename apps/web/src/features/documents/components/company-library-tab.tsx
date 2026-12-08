import { useState } from "react";
import { CheckCircle2, Download, Eye, FileStack, Plus, Search } from "lucide-react";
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
import { useDepartmentsQuery } from "@/features/departments/hooks/use-departments";
import { extractApiError } from "@/features/departments/lib/api-error";
import { formatDate } from "@/lib/utils";
import type { DocumentVisibility } from "@/types/documents";
import { documentsApi } from "../api/documents-api";
import {
  useAcknowledgeDocumentMutation,
  useCompanyLibraryQuery,
  useDocumentCategoriesQuery,
  usePublishDocumentMutation,
  useUploadCompanyDocumentMutation,
} from "../hooks/use-documents";
import { formatBytes, formatVisibilityLabel, triggerBlobDownload } from "../lib/documents-format";

interface CompanyLibraryTabProps {
  isAdmin: boolean;
  onSelectDocument: (id: string) => void;
}

export function CompanyLibraryTab({ isAdmin, onSelectDocument }: CompanyLibraryTabProps) {
  const [search, setSearch] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [includeAll, setIncludeAll] = useState(false);

  const [uploadOpen, setUploadOpen] = useState(false);
  const [upCategoryId, setUpCategoryId] = useState("");
  const [upTitle, setUpTitle] = useState("");
  const [upDesc, setUpDesc] = useState("");
  const [upIssue, setUpIssue] = useState("");
  const [upVisibility, setUpVisibility] = useState<DocumentVisibility>("COMPANY_WIDE");
  const [upDeptId, setUpDeptId] = useState("");
  const [upRequiresAck, setUpRequiresAck] = useState(true);
  const [upPublishNow, setUpPublishNow] = useState(true);
  const [upFile, setUpFile] = useState<File | null>(null);
  const [progress, setProgress] = useState<number | null>(null);

  const categoriesQuery = useDocumentCategoriesQuery("COMPANY", true);
  const departmentsQuery = useDepartmentsQuery({
    page: 0,
    size: 100,
    sortBy: "departmentName",
    sortDir: "asc",
  });
  const libraryQuery = useCompanyLibraryQuery({
    categoryId: categoryId || undefined,
    search,
    includeAll: isAdmin && includeAll,
  });

  const uploadMut = useUploadCompanyDocumentMutation();
  const ackMut = useAcknowledgeDocumentMutation();
  const publishMut = usePublishDocumentMutation();

  async function handleUploadCompany(e: React.FormEvent) {
    e.preventDefault();
    if (!upCategoryId || !upTitle.trim() || !upFile) {
      toast.error("Please select policy category, title, and file.");
      return;
    }
    try {
      await uploadMut.mutateAsync({
        payload: {
          categoryId: upCategoryId,
          title: upTitle.trim(),
          description: upDesc.trim() || undefined,
          issueDate: upIssue || undefined,
          visibility: upVisibility,
          departmentId: upVisibility === "AUTHORIZED_DEPARTMENT" ? upDeptId || undefined : undefined,
          requiresAcknowledgment: upRequiresAck,
          publishImmediately: upPublishNow,
          file: upFile,
        },
        onProgress: setProgress,
      });
      toast.success(upPublishNow ? "Company policy uploaded & published." : "Draft company document saved.");
      setUploadOpen(false);
      setUpTitle("");
      setUpDesc("");
      setUpFile(null);
      setProgress(null);
    } catch (err) {
      toast.error(extractApiError(err, "Upload failed.").message);
      setProgress(null);
    }
  }

  return (
    <div className="space-y-4">
      <Card>
        <CardHeader className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>Company Document &amp; Policy Library</CardTitle>
            <CardDescription>
              Published handbooks, HR/IT policies, circulars, and employee policy acknowledgment tracking.
            </CardDescription>
          </div>
          {isAdmin ? (
            <Button onClick={() => setUploadOpen(true)}>
              <Plus className="mr-1.5 h-4 w-4" />
              Upload Company Policy
            </Button>
          ) : null}
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid gap-3 md:grid-cols-3">
            <div className="relative md:col-span-2">
              <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
              <Input
                className="pl-9"
                placeholder="Search policies, handbooks, or circulars..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
            <select
              className="h-10 rounded-xl border border-border bg-background px-3 text-sm"
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
            >
              <option value="">All Company Categories</option>
              {(categoriesQuery.data ?? []).map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>

          {isAdmin ? (
            <label className="flex items-center gap-2 text-xs text-muted-foreground">
              <input
                type="checkbox"
                checked={includeAll}
                onChange={(e) => setIncludeAll(e.target.checked)}
              />
              Show draft &amp; archived policies
            </label>
          ) : null}

          {libraryQuery.isLoading ? (
            <Skeleton className="h-44 w-full" />
          ) : libraryQuery.isError ? (
            <ErrorState
              title="Library unavailable"
              description="Unable to load company documents right now."
              onRetry={() => libraryQuery.refetch()}
            />
          ) : !libraryQuery.data?.length ? (
            <EmptyState
              icon={FileStack}
              title="No published company documents"
              description="Published handbooks and policy documents will appear here."
            />
          ) : (
            <div className="grid gap-4 md:grid-cols-2">
              {libraryQuery.data.map((doc) => {
                const pendingAck = doc.published && doc.requiresAcknowledgment && !doc.acknowledgedByCurrentUser;
                return (
                  <div key={doc.id} className="flex flex-col justify-between gap-3 rounded-2xl border border-border p-4">
                    <div className="space-y-2">
                      <div className="flex flex-wrap items-center gap-2">
                        <Badge variant="outline">{doc.documentCode}</Badge>
                        <Badge variant="default">v{doc.currentVersion}</Badge>
                        {!doc.published ? <Badge variant="warning">DRAFT</Badge> : null}
                        {doc.status === "ARCHIVED" ? <Badge variant="outline">ARCHIVED</Badge> : null}
                        {pendingAck ? <Badge variant="warning">Acknowledgment Pending</Badge> : null}
                        {doc.published && doc.requiresAcknowledgment && doc.acknowledgedByCurrentUser ? (
                          <Badge variant="success">Acknowledged</Badge>
                        ) : null}
                      </div>
                      <h3 className="text-base font-semibold">{doc.title}</h3>
                      {doc.description ? (
                        <p className="text-xs text-muted-foreground">{doc.description}</p>
                      ) : null}
                      <div className="text-xs text-muted-foreground">
                        {doc.categoryName} • {formatVisibilityLabel(doc.visibility)}
                        {doc.departmentName ? ` (${doc.departmentName})` : ""} •{" "}
                        {formatBytes(doc.currentFileSize)}
                      </div>
                      {doc.publishedAt ? (
                        <div className="text-xs text-muted-foreground">
                          Published: {formatDate(doc.publishedAt)}
                          {isAdmin && doc.requiresAcknowledgment
                            ? ` • ${doc.acknowledgmentCount} acknowledgment(s)`
                            : ""}
                        </div>
                      ) : null}
                    </div>

                    <div className="flex flex-wrap gap-2 pt-2">
                      <Button size="sm" variant="outline" onClick={() => onSelectDocument(doc.id)}>
                        <Eye className="mr-1.5 h-3.5 w-3.5" />
                        Preview / Details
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
                      {pendingAck ? (
                        <Button
                          size="sm"
                          disabled={ackMut.isPending}
                          onClick={async () => {
                            try {
                              await ackMut.mutateAsync(doc.id);
                              toast.success(`Acknowledged ${doc.title} (v${doc.currentVersion}).`);
                            } catch (err) {
                              toast.error(extractApiError(err, "Acknowledgment failed.").message);
                            }
                          }}
                        >
                          <CheckCircle2 className="mr-1.5 h-3.5 w-3.5" />
                          Acknowledge Policy
                        </Button>
                      ) : null}
                      {isAdmin && !doc.published && doc.status !== "ARCHIVED" ? (
                        <Button
                          size="sm"
                          disabled={publishMut.isPending}
                          onClick={async () => {
                            try {
                              await publishMut.mutateAsync({ id: doc.id, requireNewAcknowledgment: true });
                              toast.success(`Published ${doc.title}.`);
                            } catch (err) {
                              toast.error(extractApiError(err, "Publish failed.").message);
                            }
                          }}
                        >
                          Publish
                        </Button>
                      ) : null}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </CardContent>
      </Card>

      <Modal open={uploadOpen} onOpenChange={setUploadOpen}>
        <ModalContent className="max-w-lg">
          <ModalHeader>
            <ModalTitle>Upload Company Policy / Document</ModalTitle>
            <ModalDescription>
              Organize company policies, optionally scope by department, and track employee acknowledgments.
            </ModalDescription>
          </ModalHeader>
          <form className="space-y-3" onSubmit={handleUploadCompany}>
            <div className="space-y-1">
              <Label htmlFor="compCat">Company Category *</Label>
              <select
                id="compCat"
                className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"
                value={upCategoryId}
                onChange={(e) => setUpCategoryId(e.target.value)}
                required
              >
                <option value="">Select category...</option>
                {(categoriesQuery.data ?? []).map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name} ({c.allowedFileTypes})
                  </option>
                ))}
              </select>
            </div>
            <div className="space-y-1">
              <Label htmlFor="compTitle">Title *</Label>
              <Input id="compTitle" value={upTitle} onChange={(e) => setUpTitle(e.target.value)} required />
            </div>
            <div className="space-y-1">
              <Label htmlFor="compDesc">Description</Label>
              <Input id="compDesc" value={upDesc} onChange={(e) => setUpDesc(e.target.value)} />
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label htmlFor="compVis">Visibility Scope</Label>
                <select
                  id="compVis"
                  className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"
                  value={upVisibility}
                  onChange={(e) => setUpVisibility(e.target.value as DocumentVisibility)}
                >
                  <option value="COMPANY_WIDE">Company Wide</option>
                  <option value="AUTHORIZED_DEPARTMENT">Specific Department</option>
                </select>
              </div>
              <div className="space-y-1">
                <Label htmlFor="compIssue">Effective / Issue Date</Label>
                <Input id="compIssue" type="date" value={upIssue} onChange={(e) => setUpIssue(e.target.value)} />
              </div>
            </div>
            {upVisibility === "AUTHORIZED_DEPARTMENT" ? (
              <div className="space-y-1">
                <Label htmlFor="compDept">Target Department *</Label>
                <select
                  id="compDept"
                  className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"
                  value={upDeptId}
                  onChange={(e) => setUpDeptId(e.target.value)}
                  required
                >
                  <option value="">Select department...</option>
                  {(departmentsQuery.data?.items ?? []).map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.departmentName}
                    </option>
                  ))}
                </select>
              </div>
            ) : null}
            <div className="space-y-1">
              <Label htmlFor="compFile">Policy Document File *</Label>
              <Input id="compFile" type="file" onChange={(e) => setUpFile(e.target.files?.[0] ?? null)} required />
            </div>
            <div className="space-y-2 text-xs text-muted-foreground">
              <label className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={upRequiresAck}
                  onChange={(e) => setUpRequiresAck(e.target.checked)}
                />
                Require employee policy acknowledgment (auditable confirmation, not legal e-signature)
              </label>
              <label className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={upPublishNow}
                  onChange={(e) => setUpPublishNow(e.target.checked)}
                />
                Publish immediately to authorized employees
              </label>
            </div>
            {progress !== null ? <div className="text-xs text-primary">Upload progress: {progress}%</div> : null}
            <div className="flex justify-end gap-2 pt-2">
              <Button type="button" variant="ghost" onClick={() => setUploadOpen(false)}>
                Cancel
              </Button>
              <Button disabled={uploadMut.isPending} type="submit">
                {uploadMut.isPending ? <Loader /> : "Save Policy"}
              </Button>
            </div>
          </form>
        </ModalContent>
      </Modal>
    </div>
  );
}
