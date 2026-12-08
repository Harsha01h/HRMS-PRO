import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type {
  RelatedEntityType,
  SlaPolicyPayload,
  SupportGroupPayload,
  TicketCategoryPayload,
  TicketPriority,
  TicketStatus,
} from "@/types/helpdesk";
import { helpdeskApi } from "../api/helpdesk-api";

export function useHelpdeskSupportAccessQuery() {
  return useQuery({
    queryKey: ["helpdesk", "support-access"],
    queryFn: () => helpdeskApi.getSupportAccess(),
  });
}

export function useHelpdeskSummaryQuery() {
  return useQuery({
    queryKey: ["helpdesk", "summary"],
    queryFn: () => helpdeskApi.getSummary(),
  });
}

export function useTicketCategoriesQuery(activeOnly = false) {
  return useQuery({
    queryKey: ["helpdesk", "categories", activeOnly],
    queryFn: () => helpdeskApi.listCategories(activeOnly),
  });
}

export function useSupportGroupsQuery(enabled = true) {
  return useQuery({
    queryKey: ["helpdesk", "groups"],
    queryFn: () => helpdeskApi.listGroups(),
    enabled,
  });
}

export function useSlaPoliciesQuery(enabled = true) {
  return useQuery({
    queryKey: ["helpdesk", "sla-policies"],
    queryFn: () => helpdeskApi.listSlaPolicies(),
    enabled,
  });
}

export function useMyTicketsQuery(params: {
  status?: TicketStatus;
  priority?: TicketPriority;
  categoryId?: string;
  search?: string;
  page: number;
  size: number;
}) {
  return useQuery({
    queryKey: ["helpdesk", "my-tickets", params],
    queryFn: () => helpdeskApi.listMyTickets(params),
  });
}

export function useSupportQueueQuery(
  params: {
    queue?: string;
    status?: TicketStatus;
    priority?: TicketPriority;
    categoryId?: string;
    groupId?: string;
    overdueOnly?: boolean;
    search?: string;
    page: number;
    size: number;
  },
  enabled = true,
) {
  return useQuery({
    queryKey: ["helpdesk", "support-queue", params],
    queryFn: () => helpdeskApi.listSupportTickets(params),
    enabled,
  });
}

export function useTicketDetailQuery(ticketId: string | null) {
  return useQuery({
    queryKey: ["helpdesk", "detail", ticketId],
    queryFn: () => helpdeskApi.getTicketDetail(ticketId!),
    enabled: Boolean(ticketId),
  });
}

export function useTicketMessagesQuery(ticketId: string | null, page = 0) {
  return useQuery({
    queryKey: ["helpdesk", "messages", ticketId, page],
    queryFn: () => helpdeskApi.getMessages(ticketId!, page, 50),
    enabled: Boolean(ticketId),
  });
}

export function useHelpdeskReportsQueries(startDate?: string, endDate?: string, enabled = true) {
  const statusQuery = useQuery({
    queryKey: ["helpdesk", "reports", "status", startDate, endDate],
    queryFn: () => helpdeskApi.getStatusReport(startDate, endDate),
    enabled,
  });
  const categoryQuery = useQuery({
    queryKey: ["helpdesk", "reports", "category", startDate, endDate],
    queryFn: () => helpdeskApi.getCategoryReport(startDate, endDate),
    enabled,
  });
  const slaQuery = useQuery({
    queryKey: ["helpdesk", "reports", "sla", startDate, endDate],
    queryFn: () => helpdeskApi.getSlaReport(startDate, endDate),
    enabled,
  });
  const agentQuery = useQuery({
    queryKey: ["helpdesk", "reports", "agent", startDate, endDate],
    queryFn: () => helpdeskApi.getAgentPerformance(startDate, endDate),
    enabled,
  });
  const satisfactionQuery = useQuery({
    queryKey: ["helpdesk", "reports", "satisfaction", startDate, endDate],
    queryFn: () => helpdeskApi.getSatisfactionReport(startDate, endDate),
    enabled,
  });
  return { statusQuery, categoryQuery, slaQuery, agentQuery, satisfactionQuery };
}

function useInvalidateHelpdesk() {
  const qc = useQueryClient();
  return () => {
    qc.invalidateQueries({ queryKey: ["helpdesk"] });
    qc.invalidateQueries({ queryKey: ["dashboard"] });
  };
}

export function useCreateTicketMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: (payload: {
      categoryId: string;
      subject: string;
      description: string;
      priority?: TicketPriority;
      onBehalfOfEmployeeId?: string;
      behalfReason?: string;
      relatedEntityType?: RelatedEntityType;
      relatedEntityId?: string;
    }) => helpdeskApi.createTicket(payload),
    onSuccess: invalidate,
  });
}

export function useAssignTicketMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: string;
      payload: { assigneeEmployeeId?: string; supportGroupId?: string; reason?: string };
    }) => helpdeskApi.assignTicket(id, payload),
    onSuccess: invalidate,
  });
}

export function useChangeTicketPriorityMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({ id, priority, reason }: { id: string; priority: TicketPriority; reason?: string }) =>
      helpdeskApi.changePriority(id, priority, reason),
    onSuccess: invalidate,
  });
}

export function useChangeTicketStatusMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({ id, status, reason }: { id: string; status: TicketStatus; reason?: string }) =>
      helpdeskApi.changeStatus(id, status, reason),
    onSuccess: invalidate,
  });
}

export function useResolveTicketMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({ id, summary }: { id: string; summary: string }) =>
      helpdeskApi.resolveTicket(id, summary),
    onSuccess: invalidate,
  });
}

export function useCloseTicketMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason?: string }) =>
      helpdeskApi.closeTicket(id, reason),
    onSuccess: invalidate,
  });
}

export function useReopenTicketMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) =>
      helpdeskApi.reopenTicket(id, reason),
    onSuccess: invalidate,
  });
}

export function useCancelTicketMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) =>
      helpdeskApi.cancelTicket(id, reason),
    onSuccess: invalidate,
  });
}

export function usePostTicketReplyMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({
      ticketId,
      message,
      requestAdditionalInfo,
    }: {
      ticketId: string;
      message: string;
      requestAdditionalInfo?: boolean;
    }) => helpdeskApi.postReply(ticketId, message, requestAdditionalInfo),
    onSuccess: invalidate,
  });
}

export function usePostInternalNoteMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({ ticketId, message }: { ticketId: string; message: string }) =>
      helpdeskApi.postInternalNote(ticketId, message),
    onSuccess: invalidate,
  });
}

export function useUploadTicketAttachmentMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({
      ticketId,
      file,
      onProgress,
    }: {
      ticketId: string;
      file: File;
      onProgress?: (pct: number) => void;
    }) => helpdeskApi.uploadAttachment(ticketId, file, onProgress),
    onSuccess: invalidate,
  });
}

export function useSubmitTicketFeedbackMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({ ticketId, rating, comments }: { ticketId: string; rating: number; comments?: string }) =>
      helpdeskApi.submitFeedback(ticketId, rating, comments),
    onSuccess: invalidate,
  });
}

export function useCreateTicketCategoryMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: (payload: TicketCategoryPayload) => helpdeskApi.createCategory(payload),
    onSuccess: invalidate,
  });
}

export function useCreateSupportGroupMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: (payload: SupportGroupPayload) => helpdeskApi.createGroup(payload),
    onSuccess: invalidate,
  });
}

export function useUpdateSupportGroupMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: SupportGroupPayload }) =>
      helpdeskApi.updateGroup(id, payload),
    onSuccess: invalidate,
  });
}

export function useCreateSlaPolicyMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: (payload: SlaPolicyPayload) => helpdeskApi.createSlaPolicy(payload),
    onSuccess: invalidate,
  });
}

export function useRunEscalationsMutation() {
  const invalidate = useInvalidateHelpdesk();
  return useMutation({
    mutationFn: () => helpdeskApi.runEscalationsNow(),
    onSuccess: invalidate,
  });
}
