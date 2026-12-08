import type { Role, UserStatus } from "./user";

export type DepartmentStatus = "ACTIVE" | "INACTIVE";

export type DepartmentSortField = "departmentName" | "createdAt";
export type SortDirection = "asc" | "desc";

export interface DepartmentHeadSummary {
  id: string;
  employeeId: string;
  firstName: string;
  lastName: string;
  email: string;
  designation: string;
}

export interface Department {
  id: string;
  departmentName: string;
  departmentCode: string;
  description: string | null;
  departmentHead: DepartmentHeadSummary | null;
  employeeCount: number;
  status: DepartmentStatus;
  createdAt: string;
  updatedAt: string;
}

export interface DepartmentEmployee {
  id: string;
  employeeId: string;
  firstName: string;
  lastName: string;
  email: string;
  designation: string;
  role: Role;
  status: UserStatus;
}

export interface DepartmentPageResponse {
  items: Department[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface DepartmentListParams {
  search?: string;
  status?: DepartmentStatus | "ALL";
  page: number;
  size: number;
  sortBy: DepartmentSortField;
  sortDir: SortDirection;
}

export interface DepartmentPayload {
  departmentName: string;
  departmentCode: string;
  description?: string | null;
  departmentHeadId?: string | null;
  status: DepartmentStatus;
}

export interface ApiErrorPayload {
  status?: number;
  message?: string;
  fieldErrors?: Record<string, string>;
}
