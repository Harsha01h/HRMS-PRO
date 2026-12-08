import { useState } from "react";
import { FileStack } from "lucide-react";
import { useAppSelector } from "@/app/hooks";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { selectCurrentUser } from "@/features/auth/selectors";
import { CompanyLibraryTab } from "@/features/documents/components/company-library-tab";
import { DocumentDetailDrawer } from "@/features/documents/components/document-detail-drawer";
import { EmployeeDirectoryTab } from "@/features/documents/components/employee-directory-tab";
import { MyDocumentsTab } from "@/features/documents/components/my-documents-tab";
import {
  DocumentRequestsTab,
  ReportsAndCategoriesTab,
} from "@/features/documents/components/requests-and-compliance-tabs";
import { useDocumentSummaryQuery } from "@/features/documents/hooks/use-documents";

type DocTab = "directory" | "verification" | "my" | "company" | "requests" | "reports";

export function DocumentsPage() {
  const user = useAppSelector(selectCurrentUser);
  const role = user?.role;
  const isAdmin = role === "SUPER_ADMIN" || role === "HR_ADMIN";

  const [tab, setTab] = useState<DocTab>(isAdmin ? "directory" : "my");
  const [selectedDocId, setSelectedDocId] = useState<string | null>(null);

  const summaryQuery = useDocumentSummaryQuery();
  const sum = summaryQuery.data;

  const tabs: Array<{ key: DocTab; label: string }> = isAdmin
    ? [
        { key: "directory", label: "Employee Documents" },
        { key: "verification", label: "Verification Queue" },
        { key: "requests", label: "Document Requests" },
        { key: "company", label: "Company Library" },
        { key: "my", label: "My Documents" },
        { key: "reports", label: "Reports & Categories" },
      ]
    : [
        { key: "my", label: "My Documents & Requests" },
        { key: "company", label: "Company Policy Library" },
      ];

  return (
    <div className="space-y-6">
      <PageHeader
        actions={
          <Badge variant="outline" className="gap-1.5">
            <FileStack className="h-3.5 w-3.5 text-primary" />
            {isAdmin
              ? "Authorized HR Document Control"
              : role === "SENIOR_MANAGER"
                ? "Manager Scoped Library & Self-Service"
                : "Employee Self-Service Vault"}
          </Badge>
        }
        description={
          isAdmin
            ? "Manage employee documents, version control, HR verification queues, collection requests, expiry reminders, and published policies."
            : "Upload requested documents, track verification and expiry dates, and acknowledge company policies."
        }
        eyebrow="Knowledge & Records"
        title="Documents Management"
      />

      {sum ? (
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4 xl:grid-cols-8">
          <KpiChip label="Authorized Docs" value={sum.totalAuthorizedDocuments} />
          <KpiChip label="Verified" value={sum.verifiedDocuments} />
          <KpiChip label="Pending Review" value={sum.pendingVerificationDocuments} />
          <KpiChip label="Rejected" value={sum.rejectedDocuments} />
          <KpiChip label="Expiring (30d)" value={sum.expiringSoonDocuments} />
          <KpiChip label="Expired" value={sum.expiredDocuments} />
          <KpiChip label="Open Requests" value={sum.pendingDocumentRequests} />
          <KpiChip label="Pending Ack" value={sum.pendingPolicyAcknowledgments} />
        </div>
      ) : null}

      <div className="flex flex-wrap gap-2 border-b border-border pb-3">
        {tabs.map((item) => (
          <button
            key={item.key}
            className={`rounded-full px-4 py-1.5 text-sm font-medium transition ${
              tab === item.key
                ? "bg-primary text-primary-foreground shadow-sm"
                : "bg-secondary/60 text-muted-foreground hover:bg-secondary hover:text-foreground"
            }`}
            onClick={() => setTab(item.key)}
            type="button"
          >
            {item.label}
          </button>
        ))}
      </div>

      {tab === "directory" && isAdmin ? (
        <EmployeeDirectoryTab onSelectDocument={setSelectedDocId} />
      ) : null}
      {tab === "verification" && isAdmin ? (
        <EmployeeDirectoryTab
          initialStatusFilter="PENDING_VERIFICATION"
          onSelectDocument={setSelectedDocId}
        />
      ) : null}
      {tab === "requests" && isAdmin ? (
        <DocumentRequestsTab onSelectDocument={setSelectedDocId} />
      ) : null}
      {tab === "reports" && isAdmin ? (
        <ReportsAndCategoriesTab onSelectDocument={setSelectedDocId} />
      ) : null}
      {tab === "company" ? (
        <CompanyLibraryTab isAdmin={isAdmin} onSelectDocument={setSelectedDocId} />
      ) : null}
      {tab === "my" ? <MyDocumentsTab onSelectDocument={setSelectedDocId} /> : null}

      <DocumentDetailDrawer
        documentId={selectedDocId}
        open={Boolean(selectedDocId)}
        onOpenChange={(o) => !o && setSelectedDocId(null)}
        isAdmin={isAdmin}
        canUploadReplacement={tab === "my" || isAdmin}
      />
    </div>
  );
}

function KpiChip({ label, value }: { label: string; value: number }) {
  return (
    <Card>
      <CardContent className="p-3.5">
        <div className="text-xs text-muted-foreground">{label}</div>
        <div className="mt-1 text-xl font-bold">{value}</div>
      </CardContent>
    </Card>
  );
}
