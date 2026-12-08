import { Bell } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useUnreadNotificationsCountQuery } from "../hooks/use-notifications";

interface NotificationBellProps {
  onClick: () => void;
}

export function NotificationBell({ onClick }: NotificationBellProps) {
  const unreadQuery = useUnreadNotificationsCountQuery();
  const unreadCount = unreadQuery.data?.unreadCount ?? 0;

  return (
    <Button
      aria-label={
        unreadCount > 0
          ? `Open notifications (${unreadCount} unread)`
          : "Open notifications"
      }
      className="relative"
      size="icon"
      type="button"
      variant="outline"
      onClick={onClick}
    >
      <Bell className="h-4 w-4" />
      {unreadCount > 0 ? (
        <span
          aria-hidden="true"
          className="absolute -right-1 -top-1 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-danger px-1 text-[10px] font-bold text-white"
        >
          {unreadCount > 99 ? "99+" : unreadCount}
        </span>
      ) : null}
    </Button>
  );
}
