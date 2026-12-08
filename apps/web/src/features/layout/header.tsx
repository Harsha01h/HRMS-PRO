import { Menu, Search } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { ProfileMenu } from "@/components/ui/profile-menu";
import { ThemeToggle } from "@/components/ui/theme-toggle";
import { NotificationBell } from "@/features/notifications/components/notification-bell";
import type { User } from "@/types/user";

interface HeaderProps {
  user: User;
  onMenuClick: () => void;
  onNotificationsClick: () => void;
  onLogout: () => void;
}

export function Header({
  user,
  onMenuClick,
  onNotificationsClick,
  onLogout,
}: HeaderProps) {
  return (
    <header className="sticky top-4 z-20 rounded-[28px] border border-border/70 bg-card/90 px-4 py-3 shadow-soft backdrop-blur-xl">
      <div className="flex items-center gap-3">
        <Button className="lg:hidden" onClick={onMenuClick} size="icon" type="button" variant="outline">
          <Menu className="h-4 w-4" />
        </Button>
        <div className="relative hidden max-w-md flex-1 md:block">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            aria-label="Search workspace"
            className="border-none bg-secondary/70 pl-9 shadow-none"
            placeholder="Search people, approvals, or documents"
          />
        </div>
        <div className="ml-auto flex items-center gap-2">
          <ThemeToggle />
          <NotificationBell onClick={onNotificationsClick} />
          <ProfileMenu user={user} onLogout={onLogout} />
        </div>
      </div>
    </header>
  );
}

