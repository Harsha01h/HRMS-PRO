import { useState } from "react";
import { useAppSelector } from "@/app/hooks";
import { Card, CardContent } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { selectCurrentUser } from "@/features/auth/selectors";
import {
  HelpdeskAnalyticsTab,
  HelpdeskConfigTab,
} from "@/features/helpdesk/components/admin-and-analytics-tabs";
import { TicketDetailDrawer } from "@/features/helpdesk/components/ticket-detail-drawer";
import { MyTicketsTab, SupportQueueTab } from "@/features/helpdesk/components/tickets-tabs";
import {
  useHelpdeskSummaryQuery,
  useHelpdeskSupportAccessQuery,
} from "@/features/helpdesk/hooks/use-helpdesk";

type HelpdeskTab = "my" | "queue" | "analytics" | "config";

export function HelpdeskPage() {
  const user = useAppSelector(selectCurrentUser);
  const role = user?.role;
  const isAdmin = role === "SUPER_ADMIN" || role === "HR_ADMIN";

  const accessQuery = useHelpdeskSupportAccessQuery();
  const isSupportAgent = Boolean(accessQuery.data?.supportAgent) || isAdmin;

  const [tab, setTab] = useState<HelpdeskTab>(isAdmin ? "queue" : "my");
  const [selectedTicketId, setSelectedTicketId] = useState<string | null>(null);

  const summaryQuery = useHelpdeskSummaryQuery();
  const sum = summaryQuery.data;

  const tabs: Array<{ key: HelpdeskTab; label: string }> = [
    ...(isSupportAgent ? [{ key: "queue" as const, label: "Support Queue" }] : []),
    { key: "my" as const, label: "My Tickets" },
    ...(isSupportAgent ? [{ key: "analytics" as const, label: "Analytics & SLA Reports" }] : []),
    ...(isAdmin ? [{ key: "config" as const, label: "Categories, Groups & SLAs" }] : []),
  ];

  const effectiveTab = tabs.some((t) => t.key === tab) ? tab : "my";

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Internal Support"
        title="Helpdesk Management"
        description="Raise support requests, collaborate securely with assigned HR/IT teams, track SLA deadlines, and review support metrics."
      />

      {sum && (
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-8">
          <Card>
            <CardContent className="pt-4">
              <p className="text-[11px] font-medium text-muted-foreground">Authorized Tickets</p>
              <p className="text-xl font-bold">{sum.totalAuthorizedTickets}</p>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="pt-4">
              <p className="text-[11px] font-medium text-muted-foreground">Open / Assigned</p>
              <p className="text-xl font-bold">
                {sum.openTickets + sum.assignedTickets}
              </p>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="pt-4">
              <p className="text-[11px] font-medium text-muted-foreground">In Progress</p>
              <p className="text-xl font-bold">{sum.inProgressTickets}</p>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="pt-4">
              <p className="text-[11px] font-medium text-muted-foreground">Waiting Employee</p>
              <p className="text-xl font-bold text-amber-600">
                {sum.waitingForEmployeeTickets}
              </p>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="pt-4">
              <p className="text-[11px] font-medium text-muted-foreground">Resolved / Closed</p>
              <p className="text-xl font-bold text-emerald-600">
                {sum.resolvedTickets + sum.closedTickets}
              </p>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="pt-4">
              <p className="text-[11px] font-medium text-muted-foreground">Overdue Active</p>
              <p className="text-xl font-bold text-rose-600">{sum.overdueTickets}</p>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="pt-4">
              <p className="text-[11px] font-medium text-muted-foreground">SLA Compliance</p>
              <p className="text-xl font-bold">{sum.slaCompliancePercentage}%</p>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="pt-4">
              <p className="text-[11px] font-medium text-muted-foreground">CSAT Rating</p>
              <p className="text-xl font-bold">
                {sum.averageSatisfactionRating !== null
                  ? `${sum.averageSatisfactionRating}★`
                  : "—"}
              </p>
            </CardContent>
          </Card>
        </div>
      )}

      <div className="flex flex-wrap gap-2 border-b pb-3">
        {tabs.map((item) => (
          <button
            key={item.key}
            type="button"
            onClick={() => setTab(item.key)}
            className={`rounded-md px-3 py-1.5 text-sm font-medium transition-colors ${
              effectiveTab === item.key
                ? "bg-primary text-primary-foreground"
                : "text-muted-foreground hover:bg-accent hover:text-foreground"
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      {effectiveTab === "queue" && isSupportAgent && (
        <SupportQueueTab isAdmin={isAdmin} onSelectTicket={setSelectedTicketId} />
      )}

      {effectiveTab === "my" && (
        <MyTicketsTab allowOnBehalf={isAdmin} onSelectTicket={setSelectedTicketId} />
      )}

      {effectiveTab === "analytics" && isSupportAgent && (
        <HelpdeskAnalyticsTab isAdmin={isAdmin} />
      )}

      {effectiveTab === "config" && isAdmin && <HelpdeskConfigTab />}

      <TicketDetailDrawer
        ticketId={selectedTicketId}
        onClose={() => setSelectedTicketId(null)}
      />
    </div>
  );
}
