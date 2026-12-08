import type { Role } from "@/types/user";

export const allRoles: Role[] = [
  "SUPER_ADMIN",
  "HR_ADMIN",
  "SENIOR_MANAGER",
  "EMPLOYEE",
];

export const roleLabels: Record<Role, string> = {
  SUPER_ADMIN: "Super Admin",
  HR_ADMIN: "HR Admin",
  SENIOR_MANAGER: "Senior Manager",
  EMPLOYEE: "Employee",
};

