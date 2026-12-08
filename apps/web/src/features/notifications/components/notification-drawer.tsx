import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  BellOff,
  Check,
  CheckCheck,
  ExternalLink,
  Trash2,
} from "lucide-react";
import { toast } from "sonner";
import { useAppSelector } from "@/app/hooks";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Drawer, DrawerContent } from "@/components/ui/drawer";
import { EmptyState } from "@/components/ui/empty-state";
import { ErrorState } from "@/components/ui/error-state";
import { Skeleton } from "@/components/ui/skeleton";
import { navigationItems } from "@/constants/navigation";
import { selectCurrentUser } from "@/features/auth/selectors";
import { extractApiError } from "@/features/departments/lib/api-error";
import type { NotificationItem, NotificationType } from "@/types/notification";
import {
  useDeleteNotificationMutation,
  useMarkAllNotificationsReadMutation,
  useMarkNotificationReadMutation,
  useNotificationsQuery,
  useUnreadNotificationsCountQuery,
} from "../hooks/use-notifications";

interface NotificationDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

const PAGE_SIZE = 10;

function formatNotificationBadge(type: NotificationType): {
  label: string;
  variant: "default" | "success" | "warning" | "danger" | "outline";
} {
  switch (type) {
    case "LEAVE_APPROVED":
      return { label: "Approved", variant: "success" };
    case "LEAVE_REJECTED":
      return { label: "Rejected", variant: "danger" };
    case "LEAVE_REQUESTED":
      return { label: "Approval", variant: "warning" };
    case "LEAVE_CANCELLED":
      return { label: "Cancelled", variant: "outline" };
    case "ATTENDANCE_CORRECTED":
      return { label: "Attendance", variant: "warning" };
    case "EMPLOYEE_CREATED":
    case "EMPLOYEE_STATUS_CHANGED":
      return { label: "Employee", variant: "default" };
    case "DEPARTMENT_UPDATED":
      return { label: "Department", variant: "outline" };
    default:
      return { label: "System", variant: "outline" };
  }
}

export function NotificationDrawer({ open, onOpenChange }: NotificationDrawerProps) {
  const navigate = useNavigate();
  const currentUser = useAppSelector(selectCurrentUser);
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [page, setPage] = useState(0);

  const notificationsQuery = useNotificationsQuery(unreadOnly, page, PAGE_SIZE, open);
  const unreadCountQuery = useUnreadNotificationsCountQuery();
  const markReadMutation = useMarkNotificationReadMutation();
  const markAllMutation = useMarkAllNotificationsReadMutation();
  const deleteMutation = useDeleteNotificationMutation();

  useEffect(() => {
    if (open) {
      notificationsQuery.refetch();
      unreadCountQuery.refetch();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open]);

  function canNavigateTo(actionUrl: string | null): boolean {
    if (!actionUrl || !currentUser) {
      return false;
    }
    if (actionUrl === "/dashboard" || actionUrl === "/my-profile") {
      return true;
    }
    const navMatch = navigationItems.find((item) => item.to === actionUrl);
    return navMatch ? navMatch.roles.includes(currentUser.role) : false;
  }

  async function handleNotificationClick(item: NotificationItem) {
    if (!item.read) {
      try {
        await markReadMutation.mutateAsync(item.id);
      } catch {
        // Navigate only if permitted even if mark-read fails transiently
      }
    }
    if (canNavigateTo(item.actionUrl)) {
      onOpenChange(false);
      navigate(item.actionUrl!);
    }
  }

  async function handleMarkRead(item: NotificationItem) {
    try {
      await markReadMutation.mutateAsync(item.id);
    } catch (error) {
      toast.error(extractApiError(error, "Unable to mark notification as read.").message);
    }
  }

  async function handleMarkAllRead() {
    try {
      await markAllMutation.mutateAsync();
      toast.success("All notifications marked as read.");
    } catch (error) {
      toast.error(extractApiError(error, "Unable to mark notifications as read.").message);
    }
  }

  async function handleDelete(item: NotificationItem) {
    try {
      await deleteMutation.mutateAsync(item.id);
      toast.success("Notification removed.");
    } catch (error) {
      toast.error(extractApiError(error, "Unable to delete notification.").message);
    }
  }

  const unreadCount = unreadCountQuery.data?.unreadCount ?? 0;
  const pageData = notificationsQuery.data;

  return (
    <Drawer open={open} onOpenChange={onOpenChange}>
      <DrawerContent className="flex max-w-md flex-col">
        <div className="space-y-4 border-b border-border pb-4 pr-6">
          <div>
            <p className="text-xs font-semibold uppercase tracking-[0.18em] text-primary">
              Inbox
            </p>
            <div className="mt-1 flex items-center justify-between gap-2">
              <h2 className="text-xl font-bold text-foreground">Notifications</h2>
              <Badge variant={unreadCount > 0 ? "warning" : "outline"}>
                {unreadCount} unread
              </Badge>
            </div>
            <p className="mt-1 text-xs text-muted-foreground">
              Authenticated polling refreshes alerts automatically every 20 seconds while active.
            </p>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex gap-2">
              <Button
                size="sm"
                type="button"
                variant={!unreadOnly ? "primary" : "outline"}
                onClick={() => {
                  setUnreadOnly(false);
                  setPage(0);
                }}
              >
                All
              </Button>
              <Button
                size="sm"
                type="button"
                variant={unreadOnly ? "primary" : "outline"}
                onClick={() => {
                  setUnreadOnly(true);
                  setPage(0);
                }}
              >
                Unread
              </Button>
            </div>

            <Button
              disabled={unreadCount === 0 || markAllMutation.isPending}
              size="sm"
              type="button"
              variant="outline"
              onClick={handleMarkAllRead}
            >
              <CheckCheck className="mr-1.5 h-3.5 w-3.5" />
              Mark all read
            </Button>
          </div>
        </div>

        <div className="mt-4 flex-1 space-y-3 overflow-y-auto pr-1">
          {notificationsQuery.isLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-24 w-full" />
              <Skeleton className="h-24 w-full" />
              <Skeleton className="h-24 w-full" />
            </div>
          ) : notificationsQuery.isError ? (
            <ErrorState
              description={extractApiError(notificationsQuery.error, "Unable to fetch notifications.").message}
              title="Notifications unavailable"
              onRetry={() => notificationsQuery.refetch()}
            />
          ) : !pageData || pageData.items.length === 0 ? (
            <EmptyState
              description={
                unreadOnly
                  ? "You have no unread notifications right now."
                  : "Activity and workflow updates will appear here automatically."
              }
              icon={BellOff}
              title={unreadOnly ? "All caught up" : "No notifications yet"}
            />
          ) : (
            pageData.items.map((item) => {
              const typeBadge = formatNotificationBadge(item.notificationType);
              const navigable = canNavigateTo(item.actionUrl);

              return (
                <Card
                  className={`p-4 transition ${
                    item.read
                      ? "border-border/70 bg-card/60"
                      : "border-primary/40 bg-primary/5"
                  }`}
                  key={item.id}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-center gap-2">
                      {!item.read ? (
                        <span
                          aria-label="Unread"
                          className="h-2 w-2 shrink-0 rounded-full bg-primary"
                        />
                      ) : null}
                      <Badge variant={typeBadge.variant}>{typeBadge.label}</Badge>
                    </div>
                    <span className="text-[11px] text-muted-foreground">
                      {new Date(item.createdAt).toLocaleString("en-IN", {
                        day: "2-digit",
                        month: "short",
                        hour: "2-digit",
                        minute: "2-digit",
                      })}
                    </span>
                  </div>

                  <button
                    className={`mt-2 block w-full text-left ${
                      navigable ? "cursor-pointer hover:opacity-85" : "cursor-default"
                    }`}
                    type="button"
                    onClick={() => handleNotificationClick(item)}
                  >
                    <p className="text-sm font-semibold text-foreground">{item.title}</p>
                    <p className="mt-1 text-xs text-muted-foreground">{item.message}</p>
                  </button>

                  <div className="mt-3 flex items-center justify-between gap-2 border-t border-border/60 pt-2">
                    <div className="flex items-center gap-2">
                      {navigable ? (
                        <Button
                          size="sm"
                          type="button"
                          variant="outline"
                          onClick={() => handleNotificationClick(item)}
                        >
                          <ExternalLink className="mr-1 h-3 w-3" />
                          Open
                        </Button>
                      ) : null}
                      {!item.read ? (
                        <Button
                          disabled={markReadMutation.isPending}
                          size="sm"
                          type="button"
                          variant="outline"
                          onClick={() => handleMarkRead(item)}
                        >
                          <Check className="mr-1 h-3 w-3" />
                          Mark read
                        </Button>
                      ) : null}
                    </div>
                    <Button
                      aria-label={`Delete notification ${item.title}`}
                      disabled={deleteMutation.isPending}
                      size="sm"
                      type="button"
                      variant="ghost"
                      onClick={() => handleDelete(item)}
                    >
                      <Trash2 className="h-3.5 w-3.5 text-muted-foreground" />
                    </Button>
                  </div>
                </Card>
              );
            })
          )}
        </div>

        {pageData && pageData.totalPages > 1 ? (
          <div className="mt-4 flex items-center justify-between border-t border-border pt-3 text-xs text-muted-foreground">
            <span>
              Page {pageData.page + 1} of {pageData.totalPages}
            </span>
            <div className="flex gap-2">
              <Button
                disabled={pageData.first}
                size="sm"
                type="button"
                variant="outline"
                onClick={() => setPage((p) => Math.max(0, p - 1))}
              >
                Previous
              </Button>
              <Button
                disabled={pageData.last}
                size="sm"
                type="button"
                variant="outline"
                onClick={() => setPage((p) => p + 1)}
              >
                Next
              </Button>
            </div>
          </div>
        ) : null}
      </DrawerContent>
    </Drawer>
  );
}
