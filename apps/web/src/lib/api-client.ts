import axios, { type InternalAxiosRequestConfig } from "axios";
import { queryClient } from "@/app/query-client";
import { store } from "@/app/store";
import { env } from "@/config/env";
import { clearSession, setSession } from "@/features/auth/auth-slice";
import { clearStoredSession, loadStoredSession, storeSession } from "@/features/auth/storage";
import type { AuthSession } from "@/types/auth";

interface RetryableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean;
}

const authEndpointsExcludedFromRefresh = ["/auth/login", "/auth/refresh", "/auth/logout"];

let refreshRequest: Promise<AuthSession> | null = null;

function isExcludedAuthEndpoint(url?: string) {
  if (!url) {
    return false;
  }
  return authEndpointsExcludedFromRefresh.some((path) => url.includes(path));
}

function resetAuthState() {
  clearStoredSession();
  store.dispatch(clearSession());
  queryClient.clear();
}

export const apiClient = axios.create({
  baseURL: env.apiUrl,
  headers: {
    "Content-Type": "application/json",
  },
});

apiClient.interceptors.request.use((config) => {
  const session = store.getState().auth.session ?? loadStoredSession();
  if (session?.accessToken) {
    config.headers.Authorization = `Bearer ${session.accessToken}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config as RetryableRequestConfig | undefined;
    if (
      error.response?.status !== 401 ||
      !originalRequest ||
      originalRequest._retry ||
      isExcludedAuthEndpoint(originalRequest.url)
    ) {
      return Promise.reject(error);
    }

    const session = store.getState().auth.session ?? loadStoredSession();
    if (!session?.refreshToken) {
      resetAuthState();
      return Promise.reject(error);
    }

    originalRequest._retry = true;

    if (!refreshRequest) {
      refreshRequest = axios
        .post<AuthSession>(
          `${env.apiUrl}/auth/refresh`,
          { refreshToken: session.refreshToken },
          { headers: { "Content-Type": "application/json" } },
        )
        .then((response) => {
          storeSession(response.data);
          store.dispatch(setSession(response.data));
          return response.data;
        })
        .catch((refreshError) => {
          resetAuthState();
          throw refreshError;
        })
        .finally(() => {
          refreshRequest = null;
        });
    }

    try {
      const refreshedSession = await refreshRequest;
      originalRequest.headers.Authorization = `Bearer ${refreshedSession.accessToken}`;
      return apiClient(originalRequest);
    } catch (refreshError) {
      return Promise.reject(refreshError);
    }
  },
);

