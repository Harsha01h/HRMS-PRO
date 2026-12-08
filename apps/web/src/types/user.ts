export type Role =
  | "SUPER_ADMIN"
  | "HR_ADMIN"
  | "SENIOR_MANAGER"
  | "EMPLOYEE";

export type UserStatus = "ACTIVE" | "INVITED" | "SUSPENDED";

export interface User {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  role: Role;
  department: string;
  designation: string;
  employeeId: string;
  status: UserStatus;
  profilePicture?: string | null;
  createdDate: string;
  updatedDate: string;
}

