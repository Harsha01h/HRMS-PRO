import { useQuery } from "@tanstack/react-query";
import type { EmploymentStatus } from "@/types/employee";
import { teamApi } from "../api/team-api";

export function useTeamSummaryQuery() {
  return useQuery({
    queryKey: ["my-team", "summary"],
    queryFn: () => teamApi.getSummary(),
  });
}

export function useTeamMembersQuery(params?: {
  search?: string;
  employmentStatus?: EmploymentStatus;
  departmentId?: string;
  directOnly?: boolean;
}) {
  return useQuery({
    queryKey: ["my-team", "members", params],
    queryFn: () => teamApi.listMembers(params),
  });
}

export function useTeamHierarchyQuery() {
  return useQuery({
    queryKey: ["my-team", "hierarchy"],
    queryFn: () => teamApi.getHierarchy(),
  });
}

export function useTeamAttendanceQuery(startDate?: string, endDate?: string) {
  return useQuery({
    queryKey: ["my-team", "attendance", startDate, endDate],
    queryFn: () => teamApi.getAttendance(startDate, endDate),
  });
}

export function useTeamLeavesQuery(startDate?: string, endDate?: string) {
  return useQuery({
    queryKey: ["my-team", "leaves", startDate, endDate],
    queryFn: () => teamApi.getLeaves(startDate, endDate),
  });
}
