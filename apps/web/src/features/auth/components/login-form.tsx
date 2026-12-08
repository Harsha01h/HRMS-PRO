import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { Eye, EyeOff } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { toast } from "sonner";
import { z } from "zod";
import { useAppDispatch } from "@/app/hooks";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import { setSession } from "@/features/auth/auth-slice";
import { authApi } from "@/features/auth/api/auth-api";
import { storeSession } from "@/features/auth/storage";

const schema = z.object({
  email: z.string().email("Enter a valid work email address."),
  password: z.string().min(8, "Password must contain at least 8 characters."),
});

type FormValues = z.infer<typeof schema>;

export function LoginForm() {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const [showPassword, setShowPassword] = useState(false);
  const form = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      email: "",
      password: "",
    },
  });

  const loginMutation = useMutation({
    mutationFn: authApi.login,
    onSuccess: (session) => {
      storeSession(session);
      dispatch(setSession(session));
      toast.success("Welcome back to HRMS Pro.");
      navigate(location.state?.from ?? "/dashboard", { replace: true });
    },
    onError: () => {
      toast.error("We could not sign you in. Please verify your credentials.");
    },
  });

  return (
    <Card className="w-full max-w-xl border-border/70 bg-card/90 backdrop-blur-xl">
      <CardHeader>
        <CardTitle>Sign in to your workspace</CardTitle>
        <CardDescription>
          Use your company credentials to access approvals, people operations, and workforce insights.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form
          className="space-y-5"
          onSubmit={form.handleSubmit((values) => loginMutation.mutate(values))}
        >
          <div className="space-y-2">
            <Label htmlFor="email">Work email</Label>
            <Input id="email" placeholder="you@company.com" {...form.register("email")} />
            {form.formState.errors.email ? (
              <p className="text-sm text-danger">{form.formState.errors.email.message}</p>
            ) : null}
          </div>
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <Label htmlFor="password">Password</Label>
              <Link className="text-sm font-medium text-primary hover:underline" to="/forgot-password">
                Forgot password?
              </Link>
            </div>
            <div className="relative">
              <Input
                id="password"
                type={showPassword ? "text" : "password"}
                placeholder="Enter your password"
                {...form.register("password")}
              />
              <button
                aria-label={showPassword ? "Hide password" : "Show password"}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-muted-foreground"
                onClick={() => setShowPassword((value) => !value)}
                type="button"
              >
                {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            </div>
            {form.formState.errors.password ? (
              <p className="text-sm text-danger">{form.formState.errors.password.message}</p>
            ) : null}
          </div>
          <Button className="w-full" size="lg" type="submit" disabled={loginMutation.isPending}>
            {loginMutation.isPending ? <Loader /> : "Sign in"}
          </Button>
          <div className="rounded-2xl border border-border/70 bg-secondary/40 p-4 text-sm text-muted-foreground">
            Use your assigned company credentials to sign in. Local development role accounts are managed through the backend seed configuration.
          </div>
        </form>
      </CardContent>
    </Card>
  );
}

