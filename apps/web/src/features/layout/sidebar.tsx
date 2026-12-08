import { AnimatePresence, motion } from "framer-motion";
import { Building2, ChevronLeft, ChevronRight } from "lucide-react";
import { NavLink } from "react-router-dom";
import { navigationItems } from "@/constants/navigation";
import { env } from "@/config/env";
import { cn } from "@/lib/utils";
import type { Role } from "@/types/user";
import { Button } from "@/components/ui/button";

interface SidebarProps {
  role: Role;
  collapsed: boolean;
  open: boolean;
  onToggleCollapse: () => void;
  onCloseMobile: () => void;
}

export function Sidebar({
  role,
  collapsed,
  open,
  onToggleCollapse,
  onCloseMobile,
}: SidebarProps) {
  const items = navigationItems.filter((item) => item.roles.includes(role));

  return (
    <>
      <AnimatePresence>
        {open ? (
          <motion.button
            aria-label="Close sidebar overlay"
            className="fixed inset-0 z-30 bg-slate-950/40 lg:hidden"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={onCloseMobile}
            type="button"
          />
        ) : null}
      </AnimatePresence>
      <motion.aside
        animate={{
          width: collapsed ? 96 : 280,
        }}
        className={cn(
          "fixed inset-y-4 left-4 z-40 flex w-[280px] flex-col rounded-[28px] border border-border/70 bg-card/95 shadow-soft backdrop-blur-xl lg:relative lg:inset-y-0 lg:left-0 lg:translate-x-0",
          open ? "translate-x-0" : "-translate-x-[120%] lg:translate-x-0",
        )}
        transition={{ type: "spring", stiffness: 220, damping: 24 }}
      >
        <div className="flex items-center justify-between border-b border-border/70 px-4 py-4">
          <div className="flex items-center gap-3 overflow-hidden">
            <div className="rounded-2xl bg-primary p-3 text-primary-foreground shadow-glow">
              <Building2 className="h-5 w-5" />
            </div>
            {!collapsed ? (
              <div className="min-w-0">
                <p className="truncate font-semibold">{env.appName}</p>
                <p className="truncate text-xs text-muted-foreground">Enterprise HR operations</p>
              </div>
            ) : null}
          </div>
          <Button
            aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
            className="hidden lg:inline-flex"
            onClick={onToggleCollapse}
            size="icon"
            type="button"
            variant="ghost"
          >
            {collapsed ? <ChevronRight className="h-4 w-4" /> : <ChevronLeft className="h-4 w-4" />}
          </Button>
        </div>
        <div className="flex-1 overflow-y-auto px-3 py-4">
          <nav aria-label="Primary navigation" className="space-y-1">
            {items.map((item) => (
              <NavLink
                className={({ isActive }) =>
                  cn(
                    "group flex items-center gap-3 rounded-2xl px-3 py-3 text-sm font-medium text-muted-foreground transition hover:bg-accent hover:text-accent-foreground",
                    isActive && "bg-primary text-primary-foreground shadow-glow",
                    collapsed && "justify-center",
                  )
                }
                key={item.to}
                onClick={onCloseMobile}
                to={item.to}
              >
                <item.icon className="h-5 w-5 shrink-0" />
                {!collapsed ? <span>{item.label}</span> : null}
              </NavLink>
            ))}
          </nav>
        </div>
        <div className="border-t border-border/70 px-4 py-4">
          <div className="rounded-2xl bg-secondary/70 p-4">
            {!collapsed ? (
              <>
                <p className="text-sm font-semibold">Security posture</p>
                <p className="mt-1 text-xs text-muted-foreground">
                  JWT session management and role-aware access are active.
                </p>
              </>
            ) : (
              <div className="mx-auto h-2 w-2 rounded-full bg-success" />
            )}
          </div>
        </div>
      </motion.aside>
    </>
  );
}
