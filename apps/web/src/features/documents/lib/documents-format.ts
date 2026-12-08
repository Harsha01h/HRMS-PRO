import type { BadgeProps } from "@/components/ui/badge";
import type { DocumentRequestStatus, DocumentStatus, DocumentVisibility } from "@/types/documents";

export function formatBytes(bytes?: number | null) {
  if (!bytes || bytes <= 0) return "0 B";
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export function getDocumentStatusVariant(status: DocumentStatus): BadgeProps["variant"] {
  switch (status) {
    case "VERIFIED":
      return "success";
    case "PENDING_VERIFICATION":
      return "warning";
    case "REJECTED":
    case "EXPIRED":
      return "danger";
    case "DRAFT":
    case "ARCHIVED":
    default:
      return "outline";
  }
}

export function getRequestStatusVariant(status: DocumentRequestStatus, overdue: boolean): BadgeProps["variant"] {
  if (overdue && status !== "COMPLETED" && status !== "CANCELLED") return "danger";
  switch (status) {
    case "COMPLETED":
      return "success";
    case "UNDER_REVIEW":
    case "SUBMITTED":
    case "PENDING":
      return "warning";
    case "REJECTED":
      return "danger";
    case "CANCELLED":
    default:
      return "outline";
  }
}

export function formatVisibilityLabel(v: DocumentVisibility) {
  switch (v) {
    case "PRIVATE":
      return "Private (Owner)";
    case "OWNER_AND_AUTHORIZED_HR":
      return "Owner & Authorized HR";
    case "AUTHORIZED_DEPARTMENT":
      return "Department Scoped";
    case "COMPANY_WIDE":
      return "Company Wide";
    default:
      return v;
  }
}

export function triggerBlobDownload(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function isPreviewSupportedMime(contentType?: string | null) {
  return contentType === "application/pdf" || contentType === "image/jpeg" || contentType === "image/png";
}
