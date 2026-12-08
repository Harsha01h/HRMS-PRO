import { BellRing } from "lucide-react";
import { ModulePage } from "@/pages/shared/module-page";

export function HelpdeskPage() {
  return (
    <ModulePage
      description="Lay the groundwork for employee support queues, request categorization, SLAs, and case ownership."
      eyebrow="Support"
      icon={BellRing}
      title="Helpdesk"
    />
  );
}

