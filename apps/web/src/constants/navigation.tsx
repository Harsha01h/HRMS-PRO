import type { LucideIcon } from "lucide-react";
import {
  BadgeCheck,
  BellDot,
  BriefcaseBusiness,
  CalendarDays,
  ClipboardCheck,
  FileStack,
  FolderKanban,
  LayoutDashboard,
  Settings,
  ShieldCheck,
  Users,
  WalletCards,
} from "lucide-react";
import type { Role } from "@/types/user";

export interface NavigationItem {
  label: string;
  to: string;
  icon: LucideIcon;
  roles: Role[];
}

export const navigationItems: NavigationItem[] = [
  {
    label: "Dashboard",
    to: "/dashboard",
    icon: LayoutDashboard,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"],
  },
  {
    label: "Employees",
    to: "/employees",
    icon: Users,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER"],
  },
  {
    label: "Departments",
    to: "/departments",
    icon: BriefcaseBusiness,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"],
  },
  {
    label: "Recruitment",
    to: "/recruitment",
    icon: FolderKanban,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"],
  },
  {
    label: "Attendance",
    to: "/attendance",
    icon: ClipboardCheck,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"],
  },
  {
    label: "Leave",
    to: "/leave",
    icon: CalendarDays,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "EMPLOYEE"],
  },
  {
    label: "Leave Approval",
    to: "/leave-approval",
    icon: BadgeCheck,
    roles: ["SENIOR_MANAGER"],
  },
  {
    label: "Payroll",
    to: "/payroll",
    icon: WalletCards,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "EMPLOYEE"],
  },
  {
    label: "Documents",
    to: "/documents",
    icon: FileStack,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"],
  },
  {
    label: "Helpdesk",
    to: "/helpdesk",
    icon: BellDot,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"],
  },
  {
    label: "Reports",
    to: "/reports",
    icon: ShieldCheck,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"],
  },
  {
    label: "My Team",
    to: "/my-team",
    icon: Users,
    roles: ["SENIOR_MANAGER", "HR_ADMIN", "SUPER_ADMIN"],
  },
  {
    label: "My Profile",
    to: "/my-profile",
    icon: Users,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"],
  },
  {
    label: "Settings",
    to: "/settings",
    icon: Settings,
    roles: ["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"],
  },
];

