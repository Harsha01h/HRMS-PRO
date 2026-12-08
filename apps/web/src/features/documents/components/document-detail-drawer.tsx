import { useEffect, useState } from "react";
import {
  Archive,
  CheckCircle2,
  Download,
  Eye,
  FileUp,
  RotateCcw,
  ShieldAlert,
  XCircle,
} from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Drawer, DrawerContent } from "@/components/ui/drawer";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import { Skeleton } from "@/components/ui/skeleton";
import { extractApiError } from "@/features/departments/lib/api-error";
import { formatDate } from "@/lib/utils";
import type { DocumentVersionItem } from "@/types/documents";
import { documentsApi } from "../api/documents-api";
import {
  useAddDocumentVersionMutation,
  useArchiveDocumentMutation,
  useDocumentDetailQuery,
  usePublishDocumentMutation,
  useRejectDocumentMutation,
  useRestoreDocumentMutation,
  useVerifyDocumentMutation,
} from "../hooks/use-documents";
import {
  formatBytes,
  formatVisibilityLabel,
  getDocumentStatusVariant,
  isPreviewSupportedMime,
  triggerBlobDownload,
} from "../lib/documents-format";

interface DocumentDetailDrawerProps {
  documentId: string | null;
  open: boolean;
  onOpenChange: (open: boolean) => void;
  isAdmin: boolean;
  canUploadReplacement: boolean;
}

export function DocumentDetailDrawer({
  documentId,
  open,
  onOpenChange,
  isAdmin,
  canUploadReplacement,
}: DocumentDetailDrawerProps) {
  const detailQuery = useDocumentDetailQuery(open ? documentId : null);
  const verifyMut = useVerifyDocumentMutation();
  const rejectMut = useRejectDocumentMutation();
  const archiveMut = useArchiveDocumentMutation();
  const restoreMut = useRestoreDocumentMutation();
  const publishMut = usePublishDocumentMutation();
  const addVerMut = useAddDocumentVersionMutation();

  const [rejectReason, setRejectReason] = useState("");
  const [showRejectBox, setShowRejectBox] = useState(false);

  const [newVerFile, setNewVerFile] = useState<File | null>(null);
  const [newVerReason, setNewVerReason] = useState("");
  const [newVerExpiry, setNewVerExpiry] = useState("");
  const [requireNewAck, setRequireNewAck] = useState(false);
  const [uploadPct, setUploadPct] = useState<number | null>(null);

  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [previewMime, setPreviewMime] = useState<string | null>(null);
  const [previewTitle, setPreviewTitle] = useState<string>("");
  const [loadingPreview, setLoadingPreview] = useState(false);

  // Revoke object URL whenever preview changes or drawer closes
  useEffect(() => {
    return () => {
      if (previewUrl) {
        URL.revokeObjectURL(previewUrl);
      }
    };
  }, [previewUrl]);

  useEffect(() => {
    if (!open) {
      setShowRejectBox(false);
      setRejectReason("");
      setNewVerFile(null);
      setNewVerReason("");
      setNewVerExpiry("");
      setRequireNewAck(false);
      setUploadPct(null);
      if (previewUrl) {
        URL.revokeObjectURL(previewUrl);
        setPreviewUrl(null);
      }
    }
  }, [open, previewUrl]);

  const detail = detailQuery.data;
  const doc = detail?.document;

  async function handlePreview(version?: DocumentVersionItem) {
    if (!doc) return;
    const mime = version ? version.contentType : doc.currentContentType;
    const name = version ? version.originalFileName : doc.currentFileName || doc.title;
    if (!isPreviewSupportedMime(mime)) {
      toast.info("Inline preview is supported only for PDF, JPEG, and PNG. Use Download for Office files.");
      return;
    }
    setLoadingPreview(true);
    try {
      const blob = await documentsApi.fetchBlob(doc.id, version?.id, true);
      if (previewUrl) {
        URL.revokeObjectURL(previewUrl);
      }
      const nextUrl = URL.createObjectURL(blob);
      setPreviewUrl(nextUrl);
      setPreviewMime(mime || "application/pdf");
      setPreviewTitle(`${name} (v${version ? version.versionNumber : doc.currentVersion})`);
    } catch (err) {
      toast.error(extractApiError(err, "Unable to load authenticated preview.").message);
    } finally {
      setLoadingPreview(false);
    }
  }

  async function handleDownload(version?: DocumentVersionItem) {
    if (!doc) return;
    try {
      const blob = await documentsApi.fetchBlob(doc.id, version?.id, false);
      const name = version
        ? `v${version.versionNumber}_${version.originalFileName}`
        : doc.currentFileName || `${doc.documentCode}.pdf`;
      triggerBlobDownload(blob, name);
    } catch (err) {
      toast.error(extractApiError(err, "Failed to download document.").message);
    }
  }

  async function handleVerify() {
    if (!doc) return;
    try {
      await verifyMut.mutateAsync({ id: doc.id, reason: "Verified in Document Review Drawer" });
      toast.success(`Verified ${doc.documentCode} (v${doc.currentVersion}).`);
    } catch (err) {
      toast.error(extractApiError(err, "Verification failed.").message);
    }
  }

  async function handleReject() {
    if (!doc) return;
    if (!rejectReason.trim()) {
      toast.error("Please enter a meaningful rejection reason.");
      return;
    }
    try {
      await rejectMut.mutateAsync({ id: doc.id, reason: rejectReason.trim() });
      toast.success(`Rejected ${doc.documentCode}.`);
      setShowRejectBox(false);
      setRejectReason("");
    } catch (err) {
      toast.error(extractApiError(err, "Rejection failed.").message);
    }
  }

  async function handleArchiveToggle() {
    if (!doc) return;
    try {
      if (doc.status === "ARCHIVED") {
        await restoreMut.mutateAsync({ id: doc.id, reason: "Restored by HR" });
        toast.success(`Restored ${doc.documentCode}.`);
      } else {
        await archiveMut.mutateAsync({ id: doc.id, reason: "Archived from review drawer" });
        toast.success(`Archived ${doc.documentCode}.`);
      }
    } catch (err) {
      toast.error(extractApiError(err, "Action failed.").message);
    }
  }

  async function handlePublish() {
    if (!doc) return;
    try {
      await publishMut.mutateAsync({ id: doc.id, requireNewAcknowledgment: true });
      toast.success(`Published ${doc.documentCode} to company library.`);
    } catch (err) {
      toast.error(extractApiError(err, "Publish failed.").message);
    }
  }

  async function handleUploadVersion(e: React.FormEvent) {
    e.preventDefault();
    if (!doc || !newVerFile) {
      toast.error("Select a file to upload as the new version.");
      return;
    }
    try {
      await addVerMut.mutateAsync({
        documentId: doc.id,
        payload: {
          changeReason: newVerReason.trim() || undefined,
          newExpiryDate: newVerExpiry || undefined,
          requireNewAcknowledgment: requireNewAck,
          file: newVerFile,
        },
        onProgress: setUploadPct,
      });
      toast.success(`Uploaded version v${doc.currentVersion + 1}.`);
      setNewVerFile(null);
      setNewVerReason("");
      setNewVerExpiry("");
      setUploadPct(null);
    } catch (err) {
      toast.error(extractApiError(err, "Version upload failed.").message);
      setUploadPct(null);
    }
  }

  return (
    <Drawer open={open} onOpenChange={onOpenChange}>
      <DrawerContent className="max-w-2xl overflow-y-auto">
        {detailQuery.isLoading ? (
          <div className="space-y-4 pt-6">
            <Skeleton className="h-8 w-2/3" />
            <Skeleton className="h-32 w-full" />
            <Skeleton className="h-44 w-full" />
          </div>
        ) : detailQuery.isError || !doc ? (
          <div className="pt-8 text-sm text-danger">Unable to load document details.</div>
        ) : (
          <div className="space-y-5 pt-2 pb-6">
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <Badge variant="outline">{doc.documentCode}</Badge>
                <Badge variant={getDocumentStatusVariant(doc.status)}>{doc.status.replace(/_/g, " ")}</Badge>
                <Badge variant="default">v{doc.currentVersion}</Badge>
                <Badge variant="outline">{doc.categoryType}</Badge>
                {doc.expired ? <Badge variant="danger">EXPIRED</Badge> : null}
              </div>
              <h2 className="mt-3 text-xl font-semibold">{doc.title}</h2>
              {doc.description ? <p className="mt-1 text-sm text-muted-foreground">{doc.description}</p> : null}
            </div>

            <div className="flex flex-wrap gap-2">
              {isPreviewSupportedMime(doc.currentContentType) ? (
                <Button size="sm" variant="secondary" disabled={loadingPreview} onClick={() => handlePreview()}>
                  <Eye className="mr-1.5 h-3.5 w-3.5" />
                  {loadingPreview ? "Loading Preview..." : "Secure Preview"}
                </Button>
              ) : null}
              <Button size="sm" variant="secondary" onClick={() => handleDownload()}>
                <Download className="mr-1.5 h-3.5 w-3.5" />
                Download Latest
              </Button>
              {isAdmin && doc.status !== "ARCHIVED" && doc.status !== "VERIFIED" ? (
                <Button size="sm" disabled={verifyMut.isPending} onClick={handleVerify}>
                  <CheckCircle2 className="mr-1.5 h-3.5 w-3.5" />
                  Verify v{doc.currentVersion}
                </Button>
              ) : null}
              {isAdmin && doc.status !== "ARCHIVED" && doc.categoryType !== "COMPANY" ? (
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => setShowRejectBox((prev) => !prev)}
                >
                  <XCircle className="mr-1.5 h-3.5 w-3.5 text-danger" />
                  Reject
                </Button>
              ) : null}
              {isAdmin && doc.categoryType === "COMPANY" && !doc.published && doc.status !== "ARCHIVED" ? (
                <Button size="sm" disabled={publishMut.isPending} onClick={handlePublish}>
                  Publish to Library
                </Button>
              ) : null}
              {isAdmin ? (
                <Button size="sm" variant="outline" disabled={archiveMut.isPending || restoreMut.isPending} onClick={handleArchiveToggle}>
                  {doc.status === "ARCHIVED" ? (
                    <>
                      <RotateCcw className="mr-1.5 h-3.5 w-3.5" />
                      Restore
                    </>
                  ) : (
                    <>
                      <Archive className="mr-1.5 h-3.5 w-3.5" />
                      Archive
                    </>
                  )}
                </Button>
              ) : null}
            </div>

            {showRejectBox ? (
              <Card className="border-danger/40">
                <CardContent className="space-y-3 pt-4">
                  <Label htmlFor="docRejectReason">Mandatory Rejection Reason</Label>
                  <Input
                    id="docRejectReason"
                    placeholder="Explain what needs correction or clearer scan..."
                    value={rejectReason}
                    onChange={(e) => setRejectReason(e.target.value)}
                  />
                  <div className="flex justify-end gap-2">
                    <Button size="sm" variant="ghost" onClick={() => setShowRejectBox(false)}>
                      Cancel
                    </Button>
                    <Button size="sm" variant="danger" disabled={rejectMut.isPending} onClick={handleReject}>
                      Confirm Reject
                    </Button>
                  </div>
                </CardContent>
              </Card>
            ) : null}

            {doc.rejectionReason ? (
              <div className="rounded-2xl border border-danger/40 bg-danger/10 p-3 text-sm text-danger">
                <span className="font-semibold">Rejection Reason:</span> {doc.rejectionReason}
              </div>
            ) : null}

            {previewUrl ? (
              <Card>
                <CardHeader className="flex flex-row items-center justify-between pb-2">
                  <div>
                    <CardTitle className="text-sm">Authenticated Preview: {previewTitle}</CardTitle>
                    <CardDescription>Rendered via transient memory blob URL (auto-revoked on close).</CardDescription>
                  </div>
                  <Button
                    size="sm"
                    variant="ghost"
                    onClick={() => {
                      URL.revokeObjectURL(previewUrl);
                      setPreviewUrl(null);
                    }}
                  >
                    Close Preview
                  </Button>
                </CardHeader>
                <CardContent>
                  {previewMime === "application/pdf" ? (
                    <iframe
                      title={previewTitle}
                      src={previewUrl}
                      className="h-96 w-full rounded-xl border border-border bg-white"
                    />
                  ) : (
                    <img
                      alt={previewTitle}
                      src={previewUrl}
                      className="max-h-96 w-full rounded-xl border border-border object-contain"
                    />
                  )}
                </CardContent>
              </Card>
            ) : null}

            <Card>
              <CardHeader className="pb-3">
                <CardTitle className="text-base">Metadata &amp; Verification Record</CardTitle>
              </CardHeader>
              <CardContent className="grid gap-2.5 text-sm sm:grid-cols-2">
                <div>
                  <span className="text-muted-foreground">Category: </span>
                  <span className="font-medium">{doc.categoryName}</span>
                </div>
                <div>
                  <span className="text-muted-foreground">Visibility: </span>
                  <span className="font-medium">{formatVisibilityLabel(doc.visibility)}</span>
                </div>
                <div>
                  <span className="text-muted-foreground">Owner: </span>
                  <span className="font-medium">
                    {doc.ownerEmployeeName ? `${doc.ownerEmployeeName} (${doc.ownerEmployeeCode})` : "Organization"}
                  </span>
                </div>
                <div>
                  <span className="text-muted-foreground">Current File: </span>
                  <span className="font-medium">
                    {doc.currentFileName ?? "—"} ({formatBytes(doc.currentFileSize)})
                  </span>
                </div>
                <div>
                  <span className="text-muted-foreground">Issue Date: </span>
                  <span>{doc.issueDate ? formatDate(doc.issueDate) : "—"}</span>
                </div>
                <div>
                  <span className="text-muted-foreground">Expiry Date: </span>
                  <span>{doc.expiryDate ? formatDate(doc.expiryDate) : "No expiry"}</span>
                </div>
                <div>
                  <span className="text-muted-foreground">Last Verification State: </span>
                  <span className="font-medium">{doc.lastVerificationStatus ?? "—"}</span>
                </div>
                <div>
                  <span className="text-muted-foreground">Verified By / Version: </span>
                  <span>
                    {doc.verifiedByName ? `${doc.verifiedByName} (v${doc.verifiedVersionNumber ?? doc.currentVersion})` : "Pending"}
                  </span>
                </div>
              </CardContent>
            </Card>

            {(isAdmin || canUploadReplacement) && doc.status !== "ARCHIVED" ? (
              <Card>
                <CardHeader className="pb-3">
                  <CardTitle className="flex items-center gap-2 text-base">
                    <FileUp className="h-4 w-4 text-primary" />
                    Upload New Version (v{doc.currentVersion + 1})
                  </CardTitle>
                  <CardDescription>
                    Historical versions remain immutable. Employee documents reset to Pending Verification upon new version upload.
                  </CardDescription>
                </CardHeader>
                <CardContent>
                  <form className="space-y-3" onSubmit={handleUploadVersion}>
                    <div className="grid gap-3 sm:grid-cols-2">
                      <div className="space-y-1">
                        <Label htmlFor="verFile">Replacement File</Label>
                        <Input
                          id="verFile"
                          type="file"
                          onChange={(e) => setNewVerFile(e.target.files?.[0] ?? null)}
                        />
                      </div>
                      <div className="space-y-1">
                        <Label htmlFor="verExpiry">Updated Expiry Date (Optional)</Label>
                        <Input
                          id="verExpiry"
                          type="date"
                          value={newVerExpiry}
                          onChange={(e) => setNewVerExpiry(e.target.value)}
                        />
                      </div>
                    </div>
                    <div className="space-y-1">
                      <Label htmlFor="verReason">Change Reason</Label>
                      <Input
                        id="verReason"
                        placeholder="e.g., Renewed certificate / clearer scan"
                        value={newVerReason}
                        onChange={(e) => setNewVerReason(e.target.value)}
                      />
                    </div>
                    {isAdmin && doc.categoryType === "COMPANY" && doc.requiresAcknowledgment ? (
                      <label className="flex items-center gap-2 text-xs text-muted-foreground">
                        <input
                          type="checkbox"
                          checked={requireNewAck}
                          onChange={(e) => setRequireNewAck(e.target.checked)}
                        />
                        Require fresh employee policy acknowledgment for v{doc.currentVersion + 1}
                      </label>
                    ) : null}
                    <div className="flex items-center justify-between pt-1">
                      <span className="text-xs text-muted-foreground">
                        {uploadPct !== null ? `Uploading: ${uploadPct}%` : ""}
                      </span>
                      <Button size="sm" disabled={addVerMut.isPending} type="submit">
                        {addVerMut.isPending ? <Loader /> : `Upload v${doc.currentVersion + 1}`}
                      </Button>
                    </div>
                  </form>
                </CardContent>
              </Card>
            ) : null}

            <Card>
              <CardHeader className="pb-3">
                <CardTitle className="text-base">Version History ({detail.versions.length})</CardTitle>
              </CardHeader>
              <CardContent className="space-y-2">
                {detail.versions.map((ver) => (
                  <div
                    key={ver.id}
                    className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-border p-3 text-xs"
                  >
                    <div>
                      <div className="font-semibold">
                        v{ver.versionNumber} — {ver.originalFileName} ({formatBytes(ver.fileSize)})
                      </div>
                      <div className="text-muted-foreground">
                        Uploaded by {ver.uploadedByName ?? "System"} on {formatDate(ver.uploadDate)}
                        {ver.changeReason ? ` • ${ver.changeReason}` : ""}
                      </div>
                      <div className="mt-0.5 font-mono text-[10px] text-muted-foreground">
                        SHA-256: {ver.checksum.slice(0, 16)}…
                      </div>
                    </div>
                    <div className="flex gap-1.5">
                      {isPreviewSupportedMime(ver.contentType) ? (
                        <Button size="sm" variant="ghost" onClick={() => handlePreview(ver)}>
                          Preview
                        </Button>
                      ) : null}
                      <Button size="sm" variant="outline" onClick={() => handleDownload(ver)}>
                        Download
                      </Button>
                    </div>
                  </div>
                ))}
              </CardContent>
            </Card>

            {isAdmin && detail.auditLogs.length > 0 ? (
              <Card>
                <CardHeader className="pb-3">
                  <CardTitle className="flex items-center gap-2 text-base">
                    <ShieldAlert className="h-4 w-4 text-primary" />
                    Audit Trail ({detail.auditLogs.length})
                  </CardTitle>
                </CardHeader>
                <CardContent className="space-y-2 text-xs">
                  {detail.auditLogs.slice(0, 12).map((log) => (
                    <div key={log.id} className="flex justify-between gap-2 border-b border-border/60 pb-2">
                      <div>
                        <span className="font-semibold">{log.action}</span>
                        {log.reason ? ` — ${log.reason}` : ""}
                        <div className="text-muted-foreground">By {log.performedByName ?? "System"}</div>
                      </div>
                      <span className="whitespace-nowrap text-muted-foreground">{formatDate(log.performedAt)}</span>
                    </div>
                  ))}
                </CardContent>
              </Card>
            ) : null}
          </div>
        )}
      </DrawerContent>
    </Drawer>
  );
}
