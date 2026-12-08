import { apiClient } from "@/lib/api-client";
import type { User } from "@/types/user";

export const usersApi = {
  async list() {
    const response = await apiClient.get<User[]>("/users");
    return response.data;
  },
};
