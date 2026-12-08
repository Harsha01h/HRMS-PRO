import type { LucideIcon } from "lucide-react";
import { Activity, ArrowRight, Users } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { PageHeader } from "@/components/ui/page-header";

interface ModulePageProps {
  eyebrow: string;
  title: string;
  description: string;
  icon: LucideIcon;
}

export function ModulePage({
  eyebrow,
  title,
  description,
  icon,
}: ModulePageProps) {
  const Icon = icon;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow={eyebrow}
        title={title}
        description={description}
        actions={
          <Button type="button">
            Launch workflow
            <ArrowRight className="h-4 w-4" />
          </Button>
        }
      />
      <div className="grid gap-4 xl:grid-cols-3">
        <Card>
          <CardHeader>
            <CardDescription>Operational readiness</CardDescription>
            <CardTitle>Foundation is in place</CardTitle>
          </CardHeader>
          <CardContent className="text-sm text-muted-foreground">
            API boundaries, route guards, shared components, and role-aware navigation are ready for this module’s domain workflows.
          </CardContent>
        </Card>
        <Card>
          <CardHeader>
            <CardDescription>Suggested next step</CardDescription>
            <CardTitle>Connect domain services</CardTitle>
          </CardHeader>
          <CardContent className="text-sm text-muted-foreground">
            Add queries, mutations, and domain-specific tables here without changing the surrounding layout or security model.
          </CardContent>
        </Card>
        <Card>
          <CardHeader>
            <CardDescription>Readiness signal</CardDescription>
            <CardTitle>Extensible by design</CardTitle>
          </CardHeader>
          <CardContent className="flex items-center gap-2 text-sm text-muted-foreground">
            <Activity className="h-4 w-4 text-success" />
            Shared UX patterns and backend contracts support gradual expansion.
          </CardContent>
        </Card>
      </div>
      <EmptyState
        action={
          <Button type="button" variant="outline">
            Explore integration points
          </Button>
        }
        description="This module shell is production-ready at the architecture level and prepared for business workflows, approvals, and data integrations."
        icon={Icon}
        title={`${title} is ready for domain implementation`}
      />
      <Card>
        <CardHeader>
          <CardTitle>Recommended extension sequence</CardTitle>
          <CardDescription>Keep future work aligned with the modular monolith design.</CardDescription>
        </CardHeader>
        <CardContent className="grid gap-3 md:grid-cols-3">
          {[
            { title: "Policies", copy: "Introduce DTOs, queries, and validation rules for the domain." },
            { title: "Workflows", copy: "Add approvals, bulk actions, and notifications using shared primitives." },
            { title: "Analytics", copy: "Connect charts and KPI cards once metrics endpoints are available." },
          ].map((item) => (
            <div className="rounded-2xl border border-border/70 p-4" key={item.title}>
              <div className="mb-3 flex items-center gap-2">
                <Users className="h-4 w-4 text-primary" />
                <p className="font-semibold">{item.title}</p>
              </div>
              <p className="text-sm text-muted-foreground">{item.copy}</p>
            </div>
          ))}
        </CardContent>
      </Card>
    </div>
  );
}

