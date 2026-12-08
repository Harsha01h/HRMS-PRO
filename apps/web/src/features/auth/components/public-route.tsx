import { Navigate, Outlet } from "react-router-dom";
import { useAppSelector } from "@/app/hooks";
import {
  selectIsAuthenticated,
  selectIsHydrated,
} from "@/features/auth/selectors";
import { Loader } from "@/components/ui/loader";

export function PublicRoute() {
  const isHydrated = useAppSelector(selectIsHydrated);
  const isAuthenticated = useAppSelector(selectIsAuthenticated);

  if (!isHydrated) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <Loader className="h-8 w-8" />
      </div>
    );
  }

  if (isAuthenticated) {
    return <Navigate replace to="/dashboard" />;
  }

  return <Outlet />;
}

