import type { Role } from "./user";

export type Gender = "MALE" | "FEMALE" | "NON_BINARY" | "PREFER_NOT_TO_SAY";
export type EmploymentType = "FULL_TIME" | "PART_TIME" | "CONTRACT" | "INTERN";
export type EmploymentStatus = "ACTIVE" | "INACTIVE" | "ON_LEAVE" | "TERMINATED";
export type EmployeeSortField = "name" | "employeeCode" | "dateOfJoining" | "createdAt";
export type SortDirection = "asc" | "desc";

export interface EmployeeDepartmentSummary {
  id: string;
  departmentName: string;
  departmentCode: string;
}

export interface EmployeeManagerSummary {
  id: string;
  employeeCode: string;
  firstName: string;
  lastName: string;
  email: string;
  designation: string;
}

export interface Employee {
  id: string;
  userId: string;
  employeeCode: string;
  firstName: string;
  lastName: string;
  dateOfBirth: string | null;
  gender: Gender | null;
  email: string;
  phoneNumber: string;
  alternatePhoneNumber: string | null;
  address: string | null;
  profilePhotoUrl: string | null;
  department: EmployeeDepartmentSummary | null;
  designation: string;
  employmentType: EmploymentType;
  dateOfJoining: string;
  reportingManager: EmployeeManagerSummary | null;
  workLocation: string | null;
  employmentStatus: EmploymentStatus;
  emergencyContactName: string | null;
  emergencyContactPhone: string | null;
  skills: string[];
  role: Role;
  createdAt: string;
  updatedAt: string;
}

export interface EmployeeProfile extends Employee {
  canEditPersonalDetails: boolean;
}

export interface EmployeePageResponse {
  items: Employee[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface EmployeeListParams {
  search?: string;
  departmentId?: string | "ALL";
  designation?: string;
  employmentType?: EmploymentType | "ALL";
  employmentStatus?: EmploymentStatus | "ALL";
  joinedFrom?: string;
  joinedTo?: string;
  page: number;
  size: number;
  sortBy: EmployeeSortField;
  sortDir: SortDirection;
}

export interface EmployeePayload {
  employeeCode: string;
  firstName: string;
  lastName: string;
  dateOfBirth?: string | null;
  gender?: Gender | null;
  email: string;
  phoneNumber: string;
  alternatePhoneNumber?: string | null;
  address?: string | null;
  profilePhotoUrl?: string | null;
  departmentId?: string | null;
  designation: string;
  employmentType: EmploymentType;
  dateOfJoining: string;
  reportingManagerId?: string | null;
  workLocation?: string | null;
  employmentStatus: EmploymentStatus;
  emergencyContactName?: string | null;
  emergencyContactPhone?: string | null;
  skills?: string[];
}

export interface SelfProfilePayload {
  phoneNumber: string;
  alternatePhoneNumber?: string | null;
  address?: string | null;
  profilePhotoUrl?: string | null;
  emergencyContactName?: string | null;
  emergencyContactPhone?: string | null;
  skills?: string[];
}
