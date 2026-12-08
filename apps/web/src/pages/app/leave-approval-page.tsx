import { LeaveWorkspace } from "@/features/leave/components/leave-workspace";

export function LeaveApprovalPage() {
  return (
    <LeaveWorkspace
      description="Review team leave applications within your reporting and department scope, and manage your own time off."
      eyebrow="Manager workflow"
      initialTab="pending"
      title="Leave Approval"
    />
  );
}
