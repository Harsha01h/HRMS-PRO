import type { RootState } from "@/app/store";

export const selectSession = (state: RootState) => state.auth.session;
export const selectCurrentUser = (state: RootState) => state.auth.session?.user ?? null;
export const selectIsAuthenticated = (state: RootState) => Boolean(state.auth.session);
export const selectIsHydrated = (state: RootState) => state.auth.hydrated;

