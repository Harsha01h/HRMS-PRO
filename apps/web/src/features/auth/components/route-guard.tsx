import { Navigate, Outlet, useLocation } from "react-router-dom";
import { Loader } from "@/components/ui/loader";
import { useAppSelector } from "@/app/hooks";
import {
  selectCurrentUser,
  selectIsAuthenticated,
  selectIsHydrated,
} from "@/features/auth/selectors";
import type { Role } from "@/types/user";

interface RouteGuardProps {
  allowedRoles?: Role[];
}

export function RouteGuard({ allowedRoles }: RouteGuardProps) {
  const location = useLocation();
  const isHydrated = useAppSelector(selectIsHydrated);
  const isAuthenticated = useAppSelector(selectIsAuthenticated);
  const user = useAppSelector(selectCurrentUser);

  if (!isHydrated) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <Loader className="h-8 w-8" />
      </div>
    );
  }

  if (!isAuthenticated || !user) {
    return <Navigate replace to="/login" state={{ from: location.pathname }} />;
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate replace to="/unauthorized" />;
  }

  return <Outlet />;
}

