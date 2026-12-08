import type { PropsWithChildren } from "react";
import { Building2, ShieldCheck } from "lucide-react";
import { ThemeToggle } from "@/components/ui/theme-toggle";
import { env } from "@/config/env";

export function AuthShell({ children }: PropsWithChildren) {
  return (
    <div className="min-h-screen bg-background text-foreground">
      <div className="absolute inset-0 bg-grid-fade bg-grid opacity-40" />
      <div className="absolute inset-x-0 top-0 h-[420px] bg-[radial-gradient(circle_at_top_left,_rgba(37,99,235,0.18),_transparent_35%),radial-gradient(circle_at_top_right,_rgba(15,23,42,0.10),_transparent_40%)]" />
      <div className="relative mx-auto flex min-h-screen max-w-7xl flex-col px-6 py-6 lg:flex-row lg:items-center lg:gap-12">
        <div className="flex items-center justify-between lg:hidden">
          <div className="flex items-center gap-3">
            <div className="rounded-2xl bg-primary p-3 text-primary-foreground shadow-glow">
              <Building2 className="h-5 w-5" />
            </div>
            <div>
              <p className="text-lg font-semibold">{env.appName}</p>
              <p className="text-sm text-muted-foreground">Enterprise people operations</p>
            </div>
          </div>
          <ThemeToggle />
        </div>
        <div className="hidden flex-1 lg:block">
          <div className="max-w-xl space-y-8">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <div className="rounded-2xl bg-primary p-3 text-primary-foreground shadow-glow">
                  <Building2 className="h-5 w-5" />
                </div>
                <div>
                  <p className="text-lg font-semibold">{env.appName}</p>
                  <p className="text-sm text-muted-foreground">
                    A secure HR operating system for modern teams
                  </p>
                </div>
              </div>
              <ThemeToggle />
            </div>
            <div className="space-y-6">
              <div className="inline-flex items-center gap-2 rounded-full border border-border/70 bg-background/70 px-4 py-2 text-sm text-muted-foreground backdrop-blur-sm">
                <ShieldCheck className="h-4 w-4 text-primary" />
                Production-grade access control and dashboard operations
              </div>
              <div className="space-y-4">
                <h1 className="text-5xl font-semibold leading-tight tracking-tight">
                  Secure workforce operations with a calm, premium control center.
                </h1>
                <p className="max-w-xl text-lg text-muted-foreground">
                  HRMS Pro centralizes access, people data, approvals, payroll visibility, and operational context in a single enterprise-ready workspace.
                </p>
              </div>
              <div className="grid gap-4 md:grid-cols-2">
                {[
                  "Role-aware navigation for every persona",
                  "JWT sessions with refresh token lifecycle",
                  "Fast keyboard-first workflows and accessible focus states",
                  "Extensible modular monolith architecture",
                ].map((item) => (
                  <div
                    className="rounded-2xl border border-border/70 bg-background/80 p-4 text-sm text-muted-foreground shadow-soft"
                    key={item}
                  >
                    {item}
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
        <div className="flex flex-1 items-center justify-center py-10 lg:py-0">{children}</div>
      </div>
    </div>
  );
}

