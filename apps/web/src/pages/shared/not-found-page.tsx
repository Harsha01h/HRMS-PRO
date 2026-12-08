import { Compass } from "lucide-react";
import { Link } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/ui/empty-state";

export function NotFoundPage() {
  return (
    <div className="flex min-h-[60vh] items-center justify-center">
      <div className="w-full max-w-2xl">
        <EmptyState
          action={
            <Button asChild>
              <Link to="/dashboard">Go to dashboard</Link>
            </Button>
          }
          description="The page you requested does not exist or has moved to a different part of the platform."
          icon={Compass}
          title="Page not found"
        />
      </div>
    </div>
  );
}
