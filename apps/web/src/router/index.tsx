import { Navigate, createBrowserRouter } from "react-router-dom";
import { AppShell } from "@/features/layout/app-shell";
import { PublicRoute } from "@/features/auth/components/public-route";
import { RouteGuard } from "@/features/auth/components/route-guard";
import { DashboardPage } from "@/pages/app/dashboard-page";
import { EmployeesPage } from "@/pages/app/employees-page";
import { DepartmentsPage } from "@/pages/app/departments-page";
import { AttendancePage } from "@/pages/app/attendance-page";
import { LeavePage } from "@/pages/app/leave-page";
import { PayrollPage } from "@/pages/app/payroll-page";
import { DocumentsPage } from "@/pages/app/documents-page";
import { RecruitmentPage } from "@/pages/app/recruitment-page";
import { HelpdeskPage } from "@/pages/app/helpdesk-page";
import { SettingsPage } from "@/pages/app/settings-page";
import { ReportsPage } from "@/pages/app/reports-page";
import { MyTeamPage } from "@/pages/app/my-team-page";
import { LeaveApprovalPage } from "@/pages/app/leave-approval-page";
import { MyProfilePage } from "@/pages/app/my-profile-page";
import { LoginPage } from "@/pages/public/login-page";
import { ForgotPasswordPage } from "@/pages/public/forgot-password-page";
import { ResetPasswordPage } from "@/pages/public/reset-password-page";
import { NotFoundPage } from "@/pages/shared/not-found-page";
import { UnauthorizedPage } from "@/pages/shared/unauthorized-page";

export const router = createBrowserRouter([
  {
    path: "/",
    element: <Navigate replace to="/dashboard" />,
  },
  {
    element: <PublicRoute />,
    children: [
      {
        path: "/login",
        element: <LoginPage />,
      },
      {
        path: "/forgot-password",
        element: <ForgotPasswordPage />,
      },
      {
        path: "/reset-password",
        element: <ResetPasswordPage />,
      },
    ],
  },
  {
    element: <RouteGuard />,
    children: [
      {
        element: <AppShell />,
        children: [
          {
            path: "/dashboard",
            element: <DashboardPage />,
          },
          {
            path: "/employees",
            element: <RouteGuard allowedRoles={["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER"]} />,
            children: [
              {
                index: true,
                element: <EmployeesPage />,
              },
            ],
          },
          {
            path: "/departments",
            element: <RouteGuard allowedRoles={["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"]} />,
            children: [
              {
                index: true,
                element: <DepartmentsPage />,
              },
            ],
          },
          {
            path: "/attendance",
            element: <RouteGuard allowedRoles={["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"]} />,
            children: [
              {
                index: true,
                element: <AttendancePage />,
              },
            ],
          },
          {
            path: "/leave",
            element: <RouteGuard allowedRoles={["SUPER_ADMIN", "HR_ADMIN", "EMPLOYEE"]} />,
            children: [
              {
                index: true,
                element: <LeavePage />,
              },
            ],
          },
          {
            path: "/payroll",
            element: <RouteGuard allowedRoles={["SUPER_ADMIN", "HR_ADMIN", "EMPLOYEE"]} />,
            children: [
              {
                index: true,
                element: <PayrollPage />,
              },
            ],
          },
          {
            path: "/documents",
            element: <RouteGuard allowedRoles={["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"]} />,
            children: [
              {
                index: true,
                element: <DocumentsPage />,
              },
            ],
          },
          {
            path: "/recruitment",
            element: <RouteGuard allowedRoles={["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"]} />,
            children: [
              {
                index: true,
                element: <RecruitmentPage />,
              },
            ],
          },
          {
            path: "/helpdesk",
            element: <RouteGuard allowedRoles={["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"]} />,
            children: [
              {
                index: true,
                element: <HelpdeskPage />,
              },
            ],
          },
          {
            path: "/reports",
            element: <RouteGuard allowedRoles={["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"]} />,
            children: [
              {
                index: true,
                element: <ReportsPage />,
              },
            ],
          },
          {
            path: "/settings",
            element: <RouteGuard allowedRoles={["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"]} />,
            children: [
              {
                index: true,
                element: <SettingsPage />,
              },
            ],
          },
          {
            path: "/my-team",
            element: <RouteGuard allowedRoles={["SENIOR_MANAGER", "HR_ADMIN", "SUPER_ADMIN"]} />,
            children: [
              {
                index: true,
                element: <MyTeamPage />,
              },
            ],
          },
          {
            path: "/leave-approval",
            element: <RouteGuard allowedRoles={["SENIOR_MANAGER"]} />,
            children: [
              {
                index: true,
                element: <LeaveApprovalPage />,
              },
            ],
          },
          {
            path: "/my-profile",
            element: <RouteGuard allowedRoles={["SUPER_ADMIN", "HR_ADMIN", "SENIOR_MANAGER", "EMPLOYEE"]} />,
            children: [
              {
                index: true,
                element: <MyProfilePage />,
              },
            ],
          },
          {
            path: "/unauthorized",
            element: <UnauthorizedPage />,
          },
          {
            path: "*",
            element: <NotFoundPage />,
          },
        ],
      },
    ],
  },
]);
