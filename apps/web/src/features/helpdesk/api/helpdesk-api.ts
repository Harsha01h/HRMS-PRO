import { apiClient } from "@/lib/api-client";
import type {
  HelpdeskAgentPerformanceItem,
  HelpdeskCategoryReportItem,
  HelpdeskSatisfactionReport,
  HelpdeskSlaReport,
  HelpdeskStatusReport,
  HelpdeskSummary,
  RelatedEntityType,
  SlaPolicyItem,
  SlaPolicyPayload,
  SupportGroupItem,
  SupportGroupPayload,
  TicketAttachmentItem,
  TicketCategoryItem,
  TicketCategoryPayload,
  TicketDetail,
  TicketFeedbackItem,
  TicketItem,
  TicketMessageItem,
  TicketPriority,
  TicketStatus,
} from "@/types/helpdesk";
import type { PageResult } from "@/types/payroll";

export const helpdeskApi = {
  async getSupportAccess() {
    const res = await apiClient.get<{ supportAgent: boolean; admin: boolean; activeGroupCount: number }>(
      "/helpdesk/my/support-access",
    );
    return res.data;
  },

  async getSummary() {
    const res = await apiClient.get<HelpdeskSummary>("/helpdesk/summary");
    return res.data;
  },

  async listCategories(activeOnly = false) {
    const res = await apiClient.get<TicketCategoryItem[]>("/helpdesk/categories", {
      params: { activeOnly },
    });
    return res.data;
  },

  async createCategory(payload: TicketCategoryPayload) {
    const res = await apiClient.post<TicketCategoryItem>("/helpdesk/categories", payload);
    return res.data;
  },

  async updateCategory(id: string, payload: TicketCategoryPayload) {
    const res = await apiClient.put<TicketCategoryItem>(`/helpdesk/categories/${id}`, payload);
    return res.data;
  },

  async listGroups() {
    const res = await apiClient.get<SupportGroupItem[]>("/helpdesk/groups");
    return res.data;
  },

  async createGroup(payload: SupportGroupPayload) {
    const res = await apiClient.post<SupportGroupItem>("/helpdesk/groups", payload);
    return res.data;
  },

  async updateGroup(id: string, payload: SupportGroupPayload) {
    const res = await apiClient.put<SupportGroupItem>(`/helpdesk/groups/${id}`, payload);
    return res.data;
  },

  async listSlaPolicies() {
    const res = await apiClient.get<SlaPolicyItem[]>("/helpdesk/sla-policies");
    return res.data;
  },

  async createSlaPolicy(payload: SlaPolicyPayload) {
    const res = await apiClient.post<SlaPolicyItem>("/helpdesk/sla-policies", payload);
    return res.data;
  },

  async updateSlaPolicy(id: string, payload: SlaPolicyPayload) {
    const res = await apiClient.put<SlaPolicyItem>(`/helpdesk/sla-policies/${id}`, payload);
    return res.data;
  },

  async createTicket(payload: {
    categoryId: string;
    subject: string;
    description: string;
    priority?: TicketPriority;
    onBehalfOfEmployeeId?: string;
    behalfReason?: string;
    relatedEntityType?: RelatedEntityType;
    relatedEntityId?: string;
  }) {
    const res = await apiClient.post<TicketItem>("/helpdesk/tickets", payload);
    return res.data;
  },

  async listSupportTickets(params: {
    queue?: string;
    status?: TicketStatus;
    priority?: TicketPriority;
    categoryId?: string;
    groupId?: string;
    overdueOnly?: boolean;
    search?: string;
    page: number;
    size: number;
  }) {
    const res = await apiClient.get<PageResult<TicketItem>>("/helpdesk/tickets", {
      params: {
        queue: params.queue || undefined,
        status: params.status || undefined,
        priority: params.priority || undefined,
        categoryId: params.categoryId || undefined,
        groupId: params.groupId || undefined,
        overdueOnly: params.overdueOnly || undefined,
        search: params.search?.trim() || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return res.data;
  },

  async listMyTickets(params: {
    status?: TicketStatus;
    priority?: TicketPriority;
    categoryId?: string;
    search?: string;
    page: number;
    size: number;
  }) {
    const res = await apiClient.get<PageResult<TicketItem>>("/helpdesk/tickets/my", {
      params: {
        status: params.status || undefined,
        priority: params.priority || undefined,
        categoryId: params.categoryId || undefined,
        search: params.search?.trim() || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return res.data;
  },

  async getTicketDetail(id: string) {
    const res = await apiClient.get<TicketDetail>(`/helpdesk/tickets/${id}`);
    return res.data;
  },

  async assignTicket(
    id: string,
    payload: { assigneeEmployeeId?: string; supportGroupId?: string; reason?: string },
  ) {
    const res = await apiClient.post<TicketItem>(`/helpdesk/tickets/${id}/assign`, payload);
    return res.data;
  },

  async changePriority(id: string, priority: TicketPriority, reason?: string) {
    const res = await apiClient.patch<TicketItem>(`/helpdesk/tickets/${id}/priority`, {
      priority,
      reason,
    });
    return res.data;
  },

  async changeStatus(id: string, status: TicketStatus, reason?: string) {
    const res = await apiClient.patch<TicketItem>(`/helpdesk/tickets/${id}/status`, {
      status,
      reason,
    });
    return res.data;
  },

  async resolveTicket(id: string, resolutionSummary: string) {
    const res = await apiClient.post<TicketItem>(`/helpdesk/tickets/${id}/resolve`, {
      resolutionSummary,
    });
    return res.data;
  },

  async closeTicket(id: string, reason?: string) {
    const res = await apiClient.post<TicketItem>(`/helpdesk/tickets/${id}/close`, { reason });
    return res.data;
  },

  async reopenTicket(id: string, reason: string) {
    const res = await apiClient.post<TicketItem>(`/helpdesk/tickets/${id}/reopen`, { reason });
    return res.data;
  },

  async cancelTicket(id: string, reason: string) {
    const res = await apiClient.post<TicketItem>(`/helpdesk/tickets/${id}/cancel`, { reason });
    return res.data;
  },

  async getMessages(ticketId: string, page = 0, size = 50) {
    const res = await apiClient.get<PageResult<TicketMessageItem>>(
      `/helpdesk/tickets/${ticketId}/messages`,
      { params: { page, size } },
    );
    return res.data;
  },

  async postReply(ticketId: string, message: string, requestAdditionalInfo = false) {
    const res = await apiClient.post<TicketMessageItem>(`/helpdesk/tickets/${ticketId}/messages`, {
      message,
      requestAdditionalInfo,
    });
    return res.data;
  },

  async postInternalNote(ticketId: string, message: string) {
    const res = await apiClient.post<TicketMessageItem>(
      `/helpdesk/tickets/${ticketId}/internal-notes`,
      { message, requestAdditionalInfo: false },
    );
    return res.data;
  },

  async uploadAttachment(ticketId: string, file: File, onProgress?: (pct: number) => void) {
    const form = new FormData();
    form.append("file", file);
    const res = await apiClient.post<TicketAttachmentItem>(
      `/helpdesk/tickets/${ticketId}/attachments`,
      form,
      {
        headers: { "Content-Type": "multipart/form-data" },
        onUploadProgress: (e) => {
          if (onProgress && e.total) {
            onProgress(Math.round((e.loaded * 100) / e.total));
          }
        },
      },
    );
    return res.data;
  },

  async downloadAttachment(ticketId: string, attachmentId: string) {
    const res = await apiClient.get<Blob>(
      `/helpdesk/tickets/${ticketId}/attachments/${attachmentId}/download`,
      { responseType: "blob" },
    );
    return res.data;
  },

  async submitFeedback(ticketId: string, rating: number, comments?: string) {
    const res = await apiClient.post<TicketFeedbackItem>(
      `/helpdesk/tickets/${ticketId}/feedback`,
      { rating, comments },
    );
    return res.data;
  },

  async getStatusReport(startDate?: string, endDate?: string) {
    const res = await apiClient.get<HelpdeskStatusReport>("/helpdesk/reports/status", {
      params: { startDate: startDate || undefined, endDate: endDate || undefined },
    });
    return res.data;
  },

  async getCategoryReport(startDate?: string, endDate?: string) {
    const res = await apiClient.get<HelpdeskCategoryReportItem[]>("/helpdesk/reports/category", {
      params: { startDate: startDate || undefined, endDate: endDate || undefined },
    });
    return res.data;
  },

  async getSlaReport(startDate?: string, endDate?: string) {
    const res = await apiClient.get<HelpdeskSlaReport>("/helpdesk/reports/sla", {
      params: { startDate: startDate || undefined, endDate: endDate || undefined },
    });
    return res.data;
  },

  async getAgentPerformance(startDate?: string, endDate?: string) {
    const res = await apiClient.get<HelpdeskAgentPerformanceItem[]>(
      "/helpdesk/reports/agent-performance",
      { params: { startDate: startDate || undefined, endDate: endDate || undefined } },
    );
    return res.data;
  },

  async getSatisfactionReport(startDate?: string, endDate?: string) {
    const res = await apiClient.get<HelpdeskSatisfactionReport>("/helpdesk/reports/satisfaction", {
      params: { startDate: startDate || undefined, endDate: endDate || undefined },
    });
    return res.data;
  },

  async exportCsv(startDate?: string, endDate?: string) {
    const res = await apiClient.get<Blob>("/helpdesk/reports/export-csv", {
      params: { startDate: startDate || undefined, endDate: endDate || undefined },
      responseType: "blob",
    });
    return res.data;
  },

  async runEscalationsNow() {
    const res = await apiClient.post<{
      slaBreachesDetected: number;
      escalationsTriggered: number;
      approachingAlerts: number;
      autoClosedCount: number;
    }>("/helpdesk/escalations/run");
    return res.data;
  },
};
