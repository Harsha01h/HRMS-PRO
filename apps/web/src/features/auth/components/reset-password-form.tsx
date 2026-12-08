import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { ShieldCheck } from "lucide-react";
import { useForm } from "react-hook-form";
import { Link, useSearchParams } from "react-router-dom";
import { toast } from "sonner";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import { authApi } from "@/features/auth/api/auth-api";

const schema = z
  .object({
    token: z.string().min(10, "A valid reset token is required."),
    password: z.string().min(8, "Password must contain at least 8 characters."),
    confirmPassword: z.string().min(8, "Please confirm your new password."),
  })
  .refine((value) => value.password === value.confirmPassword, {
    path: ["confirmPassword"],
    message: "Passwords do not match.",
  });

type FormValues = z.infer<typeof schema>;

export function ResetPasswordForm() {
  const [params] = useSearchParams();
  const form = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      token: params.get("token") ?? "",
      password: "",
      confirmPassword: "",
    },
  });

  const mutation = useMutation({
    mutationFn: authApi.resetPassword,
    onSuccess: () => {
      toast.success("Your password has been updated. Please sign in.");
      form.reset({
        token: "",
        password: "",
        confirmPassword: "",
      });
    },
    onError: () => toast.error("Reset token is invalid or has expired."),
  });

  return (
    <Card className="w-full max-w-lg">
      <CardHeader>
        <CardTitle>Create a new password</CardTitle>
        <CardDescription>
          Complete the reset with your one-time token and a strong new password.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form
          className="space-y-5"
          onSubmit={form.handleSubmit((values) => mutation.mutate(values))}
        >
          <div className="space-y-2">
            <Label htmlFor="token">Reset token</Label>
            <Input id="token" placeholder="Paste your one-time token" {...form.register("token")} />
            {form.formState.errors.token ? (
              <p className="text-sm text-danger">{form.formState.errors.token.message}</p>
            ) : null}
          </div>
          <div className="space-y-2">
            <Label htmlFor="password">New password</Label>
            <Input id="password" type="password" {...form.register("password")} />
            {form.formState.errors.password ? (
              <p className="text-sm text-danger">{form.formState.errors.password.message}</p>
            ) : null}
          </div>
          <div className="space-y-2">
            <Label htmlFor="confirmPassword">Confirm password</Label>
            <Input id="confirmPassword" type="password" {...form.register("confirmPassword")} />
            {form.formState.errors.confirmPassword ? (
              <p className="text-sm text-danger">
                {form.formState.errors.confirmPassword.message}
              </p>
            ) : null}
          </div>
          <Button className="w-full" size="lg" type="submit" disabled={mutation.isPending}>
            {mutation.isPending ? <Loader /> : <><ShieldCheck className="h-4 w-4" /> Update password</>}
          </Button>
          <p className="text-center text-sm text-muted-foreground">
            Ready to continue?{" "}
            <Link className="font-medium text-primary hover:underline" to="/login">
              Sign in
            </Link>
          </p>
        </form>
      </CardContent>
    </Card>
  );
}
