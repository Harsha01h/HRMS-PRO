import { Settings } from "lucide-react";
import { ModulePage } from "@/pages/shared/module-page";

export function SettingsPage() {
  return (
    <ModulePage
      description="Manage platform-level preferences, policy toggles, access rules, auditability hooks, and organization settings."
      eyebrow="Administration"
      icon={Settings}
      title="Settings"
    />
  );
}

