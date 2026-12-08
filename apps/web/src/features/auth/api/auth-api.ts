import { apiClient } from "@/lib/api-client";
import type {
  AuthSession,
  ForgotPasswordPayload,
  LoginPayload,
  ResetPasswordPayload,
} from "@/types/auth";
import type { User } from "@/types/user";

export const authApi = {
  async login(payload: LoginPayload) {
    const response = await apiClient.post<AuthSession>("/auth/login", payload);
    return response.data;
  },
  async refresh(refreshToken: string) {
    const response = await apiClient.post<AuthSession>("/auth/refresh", { refreshToken });
    return response.data;
  },
  async forgotPassword(payload: ForgotPasswordPayload) {
    await apiClient.post("/auth/forgot-password", payload);
  },
  async resetPassword(payload: ResetPasswordPayload) {
    await apiClient.post("/auth/reset-password", {
      token: payload.token,
      password: payload.password,
    });
  },
  async logout(refreshToken: string) {
    await apiClient.post("/auth/logout", { refreshToken });
  },
  async me() {
    const response = await apiClient.get<User>("/auth/me");
    return response.data;
  },
};
