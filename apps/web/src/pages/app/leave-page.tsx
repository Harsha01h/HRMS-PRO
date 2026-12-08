import { LeaveWorkspace } from "@/features/leave/components/leave-workspace";

export function LeavePage() {
  return (
    <LeaveWorkspace
      description="View your leave balances, submit leave requests, and manage leave policies and approvals."
      eyebrow="Time off"
      initialTab="my"
      title="Leave Management"
    />
  );
}
