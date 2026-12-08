import { ShieldAlert } from "lucide-react";
import { Link } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/ui/empty-state";

export function UnauthorizedPage() {
  return (
    <div className="flex min-h-[60vh] items-center justify-center">
      <div className="w-full max-w-2xl">
        <EmptyState
          action={
            <Button asChild>
              <Link to="/dashboard">Return to dashboard</Link>
            </Button>
          }
          description="Your current role does not have permission to open this page. If this looks wrong, contact your HRMS administrator."
          icon={ShieldAlert}
          title="Access restricted"
        />
      </div>
    </div>
  );
}

