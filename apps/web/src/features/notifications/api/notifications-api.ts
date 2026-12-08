import { apiClient } from "@/lib/api-client";
import type {
  NotificationItem,
  NotificationPageResponse,
  UnreadCountResponse,
} from "@/types/notification";

export const notificationsApi = {
  async list(params: { unreadOnly?: boolean; page: number; size: number }) {
    const response = await apiClient.get<NotificationPageResponse>("/notifications", {
      params: {
        unreadOnly: params.unreadOnly ? true : undefined,
        page: params.page,
        size: params.size,
      },
    });
    return response.data;
  },

  async getUnreadCount() {
    const response = await apiClient.get<UnreadCountResponse>("/notifications/unread-count");
    return response.data;
  },

  async markAsRead(id: string) {
    const response = await apiClient.patch<NotificationItem>(`/notifications/${id}/read`);
    return response.data;
  },

  async markAllAsRead() {
    const response = await apiClient.patch<UnreadCountResponse>("/notifications/read-all");
    return response.data;
  },

  async deleteNotification(id: string) {
    await apiClient.delete(`/notifications/${id}`);
  },
};
