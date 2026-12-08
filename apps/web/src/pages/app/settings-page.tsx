import { useState } from "react";
import { ShieldCheck } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { ErrorState } from "@/components/ui/error-state";
import { Loader } from "@/components/ui/loader";
import { PageHeader } from "@/components/ui/page-header";
import { extractApiError } from "@/features/departments/lib/api-error";
import {
  HolidayCalendarTab,
  OrganizationAndGeneralTab,
  PersonalPreferencesTab,
  PolicyHubAndAuditTabs,
  UserAdministrationTab,
} from "@/features/settings/components/settings-tabs";
import { useSettingsWorkspaceQuery } from "@/features/settings/hooks/use-settings";

type SettingsTabKey = "personal" | "company" | "holidays" | "users" | "policies" | "audit";

export function SettingsPage() {
  const workspaceQuery = useSettingsWorkspaceQuery();
  const ws = workspaceQuery.data;

  const [tab, setTab] = useState<SettingsTabKey | null>(null);

  if (workspaceQuery.isLoading) return <Loader />;
  if (workspaceQuery.isError || !ws) {
    return (
      <ErrorState
        title="Unable to load Settings"
        description={extractApiError(workspaceQuery.error, "Failed to load configuration workspace.").message}
      />
    );
  }

  const tabs: Array<{ key: SettingsTabKey; label: string }> = [
    ...(ws.canManageCompanyAndGeneral ? [{ key: "company" as const, label: "Company & General" }] : []),
    { key: "holidays" as const, label: "Holiday Calendar" },
    ...(ws.canManageHolidaysAndUsers ? [{ key: "users" as const, label: "User Administration" }] : []),
    ...(ws.canManageHolidaysAndUsers ? [{ key: "policies" as const, label: "Module Policy Hub" }] : []),
    ...(ws.canViewAudit ? [{ key: "audit" as const, label: "Config Audit Log" }] : []),
    { key: "personal" as const, label: "Personal Preferences" },
  ];

  const defaultTab: SettingsTabKey = ws.canManageCompanyAndGeneral
    ? "company"
    : ws.canManageHolidaysAndUsers
      ? "holidays"
      : "personal";
  const effectiveTab = tab && tabs.some((t) => t.key === tab) ? tab : defaultTab;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Configuration & Governance"
        title="Settings"
        description="Manage organization identity, regional defaults, holidays, user accounts, module policy links, audit logs, and personal preferences."
        actions={
          <Badge variant="outline" className="gap-1.5 px-2.5 py-1 text-xs">
            <ShieldCheck className="h-3.5 w-3.5 text-primary" /> {ws.viewerRole}
          </Badge>
        }
      />

      <div className="flex flex-wrap gap-1.5 border-b pb-3">
        {tabs.map((item) => (
          <button
            key={item.key}
            type="button"
            onClick={() => setTab(item.key)}
            className={`rounded-md px-3 py-1.5 text-sm font-medium transition-colors ${
              effectiveTab === item.key
                ? "bg-primary text-primary-foreground"
                : "text-muted-foreground hover:bg-accent hover:text-foreground"
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      {effectiveTab === "company" && ws.canManageCompanyAndGeneral && (
        <OrganizationAndGeneralTab workspace={ws} />
      )}
      {effectiveTab === "holidays" && (
        <HolidayCalendarTab canManage={ws.canManageHolidaysAndUsers} />
      )}
      {effectiveTab === "users" && ws.canManageHolidaysAndUsers && (
        <UserAdministrationTab canManageRoles={ws.canManageRoles} />
      )}
      {effectiveTab === "policies" && ws.canManageHolidaysAndUsers && (
        <PolicyHubAndAuditTabs workspace={ws} mode="policies" />
      )}
      {effectiveTab === "audit" && ws.canViewAudit && (
        <PolicyHubAndAuditTabs workspace={ws} mode="audit" />
      )}
      {effectiveTab === "personal" && <PersonalPreferencesTab workspace={ws} />}
    </div>
  );
}
