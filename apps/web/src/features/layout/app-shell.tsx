import { useState } from "react";
import { Outlet, useNavigate } from "react-router-dom";
import { toast } from "sonner";
import { useAppDispatch, useAppSelector } from "@/app/hooks";
import { queryClient } from "@/app/query-client";
import { clearSession } from "@/features/auth/auth-slice";
import { authApi } from "@/features/auth/api/auth-api";
import { selectCurrentUser, selectSession } from "@/features/auth/selectors";
import { clearStoredSession } from "@/features/auth/storage";
import { NotificationDrawer } from "@/features/notifications/components/notification-drawer";
import { Sidebar } from "./sidebar";
import { Header } from "./header";
import { PageTransition } from "./page-transition";

export function AppShell() {
  const navigate = useNavigate();
  const dispatch = useAppDispatch();
  const session = useAppSelector(selectSession);
  const user = useAppSelector(selectCurrentUser);
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [notificationsOpen, setNotificationsOpen] = useState(false);

  if (!session || !user) {
    return null;
  }

  const refreshToken = session.refreshToken;

  async function handleLogout() {
    try {
      await authApi.logout(refreshToken);
    } catch {
      toast.error("The server logout request failed, but your local session was cleared.");
    } finally {
      clearStoredSession();
      dispatch(clearSession());
      queryClient.clear();
      navigate("/login", { replace: true });
    }
  }

  return (
    <div className="min-h-screen bg-background text-foreground">
      <div className="absolute inset-0 bg-grid-fade bg-grid opacity-40" />
      <div className="absolute inset-x-0 top-0 h-[360px] bg-[radial-gradient(circle_at_top_left,_rgba(37,99,235,0.15),_transparent_35%),radial-gradient(circle_at_top_right,_rgba(15,23,42,0.09),_transparent_40%)]" />
      <div className="relative flex min-h-screen gap-4 p-4">
        <Sidebar
          collapsed={collapsed}
          onCloseMobile={() => setMobileOpen(false)}
          onToggleCollapse={() => setCollapsed((value) => !value)}
          open={mobileOpen}
          role={user.role}
        />
        <div className="flex min-w-0 flex-1 flex-col gap-4 lg:pl-0">
          <Header
            onLogout={handleLogout}
            onMenuClick={() => setMobileOpen(true)}
            onNotificationsClick={() => setNotificationsOpen(true)}
            user={user}
          />
          <main className="flex-1">
            <PageTransition>
              <div className="rounded-[28px] border border-border/70 bg-card/60 p-4 shadow-soft backdrop-blur-sm md:p-6">
                <Outlet />
              </div>
            </PageTransition>
          </main>
        </div>
        <NotificationDrawer open={notificationsOpen} onOpenChange={setNotificationsOpen} />
      </div>
    </div>
  );
}

