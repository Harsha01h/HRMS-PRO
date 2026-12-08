import { BarChart3 } from "lucide-react";
import { ModulePage } from "@/pages/shared/module-page";

export function ReportsPage() {
  return (
    <ModulePage
      description="Introduce KPI dashboards, exports, operational analytics, and executive snapshots on top of the existing reporting shell."
      eyebrow="Insights"
      icon={BarChart3}
      title="Reports"
    />
  );
}

