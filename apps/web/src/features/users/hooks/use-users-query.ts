import { useQuery } from "@tanstack/react-query";
import { usersApi } from "../api/users-api";

export const usersQueryKey = ["users"] as const;

interface UseUsersQueryOptions {
  enabled?: boolean;
}

export function useUsersQuery({ enabled = true }: UseUsersQueryOptions = {}) {
  return useQuery({
    queryKey: usersQueryKey,
    queryFn: () => usersApi.list(),
    enabled,
  });
}
