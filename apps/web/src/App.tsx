import { RouterProvider } from "react-router-dom";
import { router } from "@/router";
import { useAuthBootstrap } from "@/features/auth/use-auth-bootstrap";

export default function App() {
  useAuthBootstrap();

  return <RouterProvider router={router} />;
}

