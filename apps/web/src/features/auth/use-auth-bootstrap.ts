import { useEffect } from "react";
import { useAppDispatch } from "@/app/hooks";
import { authApi } from "./api/auth-api";
import { hydrateSession, updateUser } from "./auth-slice";
import { loadStoredSession, storeSession } from "./storage";

export function useAuthBootstrap() {
  const dispatch = useAppDispatch();

  useEffect(() => {
    let active = true;
    const stored = loadStoredSession();
    dispatch(hydrateSession(stored));

    if (!stored) {
      return;
    }

    authApi
      .me()
      .then((user) => {
        if (!active) {
          return;
        }
        const latestSession = loadStoredSession();
        if (latestSession) {
          storeSession({ ...latestSession, user });
        }
        dispatch(updateUser(user));
      })
      .catch(() => {
        // 401 + refresh failures are handled by apiClient interceptor
      });

    return () => {
      active = false;
    };
  }, [dispatch]);
}

