import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useAppSelector } from "@/app/hooks";
import { env } from "@/config/env";
import { selectSession } from "@/features/auth/selectors";
import { notificationsApi } from "../api/notifications-api";

export const notificationsQueryKeys = {
  all: ["notifications"] as const,
  list: (unreadOnly: boolean, page: number, size: number) =>
    ["notifications", "list", unreadOnly, page, size] as const,
  unreadCount: ["notifications", "unread-count"] as const,
};

export function useUnreadNotificationsCountQuery() {
  const session = useAppSelector(selectSession);
  const isAuthenticated = Boolean(session?.accessToken);

  return useQuery({
    queryKey: notificationsQueryKeys.unreadCount,
    queryFn: () => notificationsApi.getUnreadCount(),
    enabled: isAuthenticated,
    refetchInterval: isAuthenticated ? env.notificationPollIntervalMs : false,
    refetchIntervalInBackground: false,
    refetchOnWindowFocus: true,
    staleTime: 10_000,
  });
}

export function useNotificationsQuery(
  unreadOnly: boolean,
  page: number,
  size: number,
  enabled: boolean,
) {
  const session = useAppSelector(selectSession);
  const isAuthenticated = Boolean(session?.accessToken);

  return useQuery({
    queryKey: notificationsQueryKeys.list(unreadOnly, page, size),
    queryFn: () => notificationsApi.list({ unreadOnly, page, size }),
    enabled: isAuthenticated && enabled,
    refetchOnWindowFocus: true,
    staleTime: 10_000,
  });
}

export function useMarkNotificationReadMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => notificationsApi.markAsRead(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useMarkAllNotificationsReadMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => notificationsApi.markAllAsRead(),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useDeleteNotificationMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => notificationsApi.deleteNotification(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}
