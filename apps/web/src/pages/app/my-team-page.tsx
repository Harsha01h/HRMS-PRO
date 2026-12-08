import { UsersRound } from "lucide-react";
import { ModulePage } from "@/pages/shared/module-page";

export function MyTeamPage() {
  return (
    <ModulePage
      description="Give managers a focused space for team insights, attendance oversight, leave planning, and performance follow-up."
      eyebrow="Manager workspace"
      icon={UsersRound}
      title="My Team"
    />
  );
}

