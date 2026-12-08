const fallbackApiUrl = "http://localhost:8080/api/v1";
const rawPollMs = Number(import.meta.env.VITE_NOTIFICATION_POLL_INTERVAL_MS ?? 20000);
const rawDashboardPollMs = Number(import.meta.env.VITE_DASHBOARD_POLL_INTERVAL_MS ?? 60000);

export const env = {
  apiUrl: import.meta.env.VITE_API_URL ?? fallbackApiUrl,
  appName: import.meta.env.VITE_APP_NAME ?? "HRMS Pro",
  notificationPollIntervalMs:
    Number.isFinite(rawPollMs) && rawPollMs >= 5000 ? rawPollMs : 20000,
  dashboardPollIntervalMs:
    Number.isFinite(rawDashboardPollMs) && rawDashboardPollMs >= 10000 ? rawDashboardPollMs : 60000,
};

