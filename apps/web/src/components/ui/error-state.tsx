import { AlertTriangle } from "lucide-react";
import { Button } from "./button";
import { Card, CardContent } from "./card";

interface ErrorStateProps {
  title: string;
  description: string;
  onRetry?: () => void;
}

export function ErrorState({ title, description, onRetry }: ErrorStateProps) {
  return (
    <Card className="border-danger/30">
      <CardContent className="flex flex-col items-center gap-4 py-12 text-center">
        <div className="rounded-2xl bg-danger/10 p-4">
          <AlertTriangle className="h-8 w-8 text-danger" />
        </div>
        <div className="space-y-2">
          <h3 className="text-lg font-semibold">{title}</h3>
          <p className="max-w-md text-sm text-muted-foreground">{description}</p>
        </div>
        {onRetry ? (
          <Button onClick={onRetry} type="button" variant="outline">
            Retry
          </Button>
        ) : null}
      </CardContent>
    </Card>
  );
}

