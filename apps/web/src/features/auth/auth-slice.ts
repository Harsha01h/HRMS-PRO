import { createSlice, type PayloadAction } from "@reduxjs/toolkit";
import type { AuthSession } from "@/types/auth";
import type { User } from "@/types/user";

interface AuthState {
  session: AuthSession | null;
  hydrated: boolean;
}

const initialState: AuthState = {
  session: null,
  hydrated: false,
};

const authSlice = createSlice({
  name: "auth",
  initialState,
  reducers: {
    hydrateSession(state, action: PayloadAction<AuthSession | null>) {
      state.session = action.payload;
      state.hydrated = true;
    },
    setSession(state, action: PayloadAction<AuthSession>) {
      state.session = action.payload;
      state.hydrated = true;
    },
    updateUser(state, action: PayloadAction<User>) {
      if (state.session) {
        state.session = {
          ...state.session,
          user: action.payload,
        };
      }
    },
    clearSession(state) {
      state.session = null;
      state.hydrated = true;
    },
  },
});

export const { hydrateSession, setSession, updateUser, clearSession } = authSlice.actions;
export default authSlice.reducer;

