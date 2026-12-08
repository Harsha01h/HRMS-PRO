import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { MailCheck } from "lucide-react";
import { useForm } from "react-hook-form";
import { Link } from "react-router-dom";
import { toast } from "sonner";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import { authApi } from "@/features/auth/api/auth-api";

const schema = z.object({
  email: z.string().email("Enter a valid work email address."),
});

type FormValues = z.infer<typeof schema>;

export function ForgotPasswordForm() {
  const form = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      email: "",
    },
  });

  const mutation = useMutation({
    mutationFn: authApi.forgotPassword,
    onSuccess: () => {
      toast.success("If the account exists, a reset link has been issued.");
      form.reset();
    },
    onError: () => toast.error("Password reset could not be requested right now."),
  });

  return (
    <Card className="w-full max-w-lg">
      <CardHeader>
        <CardTitle>Reset your password</CardTitle>
        <CardDescription>
          We will issue a one-time reset token for your account so you can regain access securely.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form
          className="space-y-5"
          onSubmit={form.handleSubmit((values) => mutation.mutate(values))}
        >
          <div className="space-y-2">
            <Label htmlFor="email">Work email</Label>
            <Input id="email" placeholder="you@company.com" {...form.register("email")} />
            {form.formState.errors.email ? (
              <p className="text-sm text-danger">{form.formState.errors.email.message}</p>
            ) : null}
          </div>
          <Button className="w-full" size="lg" type="submit" disabled={mutation.isPending}>
            {mutation.isPending ? <Loader /> : <><MailCheck className="h-4 w-4" /> Send reset link</>}
          </Button>
          <p className="text-center text-sm text-muted-foreground">
            Remembered it?{" "}
            <Link className="font-medium text-primary hover:underline" to="/login">
              Return to sign in
            </Link>
          </p>
        </form>
      </CardContent>
    </Card>
  );
}

