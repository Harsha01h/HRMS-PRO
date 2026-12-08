import { Button } from "./button";

interface PaginationProps {
  page: number;
  totalPages: number;
  onPrevious: () => void;
  onNext: () => void;
}

export function Pagination({
  page,
  totalPages,
  onPrevious,
  onNext,
}: PaginationProps) {
  return (
    <div className="flex items-center justify-between gap-3">
      <p className="text-sm text-muted-foreground">
        Page {page} of {totalPages}
      </p>
      <div className="flex items-center gap-2">
        <Button
          variant="outline"
          onClick={onPrevious}
          disabled={page <= 1}
          type="button"
        >
          Previous
        </Button>
        <Button
          variant="outline"
          onClick={onNext}
          disabled={page >= totalPages}
          type="button"
        >
          Next
        </Button>
      </div>
    </div>
  );
}

