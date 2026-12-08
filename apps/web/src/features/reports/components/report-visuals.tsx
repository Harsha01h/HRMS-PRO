import { ArrowUpRight, TrendingDown, TrendingUp } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import type { LabelCountItem, MoneyDelta, PeriodDelta } from "@/types/reports";

export function formatCurrency(value: number | null | undefined, currencyCode = "INR") {
  if (value === null || value === undefined) return "—";
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: currencyCode || "INR",
    maximumFractionDigits: 2,
  }).format(value);
}

export function DeltaBadge({
  delta,
  suffix = "",
}: {
  delta: PeriodDelta | null | undefined;
  suffix?: string;
}) {
  if (!delta) return null;
  const up = delta.absoluteDelta > 0;
  const flat = delta.absoluteDelta === 0;
  return (
    <span title={`Previous period (${delta.previousStartDate} to ${delta.previousEndDate}): ${delta.previousValue}${suffix}`}>
      <Badge variant={flat ? "outline" : up ? "success" : "warning"} className="gap-1 text-[10px]">
        {!flat && (up ? <TrendingUp className="h-2.5 w-2.5" /> : <TrendingDown className="h-2.5 w-2.5" />)}
        {up ? "+" : ""}
        {delta.absoluteDelta}
        {suffix} vs prev
      </Badge>
    </span>
  );
}

export function MoneyDeltaBadge({
  delta,
  currencyCode,
}: {
  delta: MoneyDelta | null | undefined;
  currencyCode?: string | null;
}) {
  if (!delta) return null;
  const up = delta.absoluteDelta > 0;
  const flat = delta.absoluteDelta === 0;
  return (
    <span title={`Previous period (${delta.previousStartDate} to ${delta.previousEndDate}): ${formatCurrency(delta.previousValue, currencyCode ?? "INR")}`}>
      <Badge variant={flat ? "outline" : up ? "success" : "warning"} className="gap-1 text-[10px]">
        {delta.percentageChange !== null
          ? `${delta.percentageChange > 0 ? "+" : ""}${delta.percentageChange}% vs prev`
          : `${up ? "+" : ""}${formatCurrency(delta.absoluteDelta, currencyCode ?? "INR")} vs prev`}
      </Badge>
    </span>
  );
}

export function ReportMetricCard({
  label,
  value,
  subtext,
  delta,
  deltaSuffix,
  moneyDelta,
  currencyCode,
  onDrillDown,
  drillDownLabel = "Open module",
}: {
  label: string;
  value: string;
  subtext?: string;
  delta?: PeriodDelta | null;
  deltaSuffix?: string;
  moneyDelta?: MoneyDelta | null;
  currencyCode?: string | null;
  onDrillDown?: () => void;
  drillDownLabel?: string;
}) {
  return (
    <Card className="flex flex-col justify-between">
      <CardHeader className="pb-1">
        <CardDescription className="text-xs font-medium">{label}</CardDescription>
        <CardTitle className="text-2xl font-bold tracking-tight">{value}</CardTitle>
      </CardHeader>
      <CardContent className="space-y-2 pt-0">
        {subtext && <p className="text-xs text-muted-foreground">{subtext}</p>}
        <div className="flex flex-wrap items-center justify-between gap-2">
          <DeltaBadge delta={delta} suffix={deltaSuffix} />
          <MoneyDeltaBadge delta={moneyDelta} currencyCode={currencyCode} />
          {onDrillDown && (
            <button
              type="button"
              onClick={onDrillDown}
              className="inline-flex items-center gap-0.5 text-xs font-semibold text-primary hover:underline"
            >
              {drillDownLabel} <ArrowUpRight className="h-3 w-3" />
            </button>
          )}
        </div>
      </CardContent>
    </Card>
  );
}

export function HorizontalBarBreakdownCard({
  title,
  description,
  items,
  barClassName = "bg-primary",
}: {
  title: string;
  description?: string;
  items: LabelCountItem[];
  barClassName?: string;
}) {
  return (
    <Card>
      <CardHeader className="pb-2">
        <CardTitle className="text-sm">{title}</CardTitle>
        {description && <CardDescription className="text-xs">{description}</CardDescription>}
      </CardHeader>
      <CardContent className="space-y-2.5 text-xs">
        {items.length === 0 ? (
          <p className="py-6 text-center text-muted-foreground">No data available for selected filters.</p>
        ) : (
          items.map((item) => (
            <div key={item.label} className="space-y-1">
              <div className="flex items-center justify-between">
                <span className="font-medium">{item.label}</span>
                <span className="text-muted-foreground">
                  {item.count} ({item.percentage}%)
                </span>
              </div>
              <div className="h-2 w-full overflow-hidden rounded-full bg-secondary">
                <div
                  className={`h-full rounded-full transition-all ${barClassName}`}
                  style={{ width: `${Math.max(item.count > 0 ? 3 : 0, Math.min(100, item.percentage))}%` }}
                />
              </div>
            </div>
          ))
        )}
      </CardContent>
    </Card>
  );
}

export interface ChartSeriesPoint {
  label: string;
  primary: number;
  secondary?: number;
  tooltip: string;
}

export function VerticalTrendChartCard({
  title,
  description,
  primaryLabel,
  secondaryLabel,
  points,
}: {
  title: string;
  description?: string;
  primaryLabel: string;
  secondaryLabel?: string;
  points: ChartSeriesPoint[];
}) {
  const maxVal = Math.max(
    1,
    ...points.map((p) => Math.max(p.primary, p.secondary ?? 0)),
  );

  return (
    <Card>
      <CardHeader className="pb-2">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <CardTitle className="text-sm">{title}</CardTitle>
            {description && <CardDescription className="text-xs">{description}</CardDescription>}
          </div>
          <div className="flex items-center gap-3 text-[11px] text-muted-foreground">
            <span className="inline-flex items-center gap-1">
              <span className="h-2.5 w-2.5 rounded-sm bg-primary" /> {primaryLabel}
            </span>
            {secondaryLabel && (
              <span className="inline-flex items-center gap-1">
                <span className="h-2.5 w-2.5 rounded-sm bg-emerald-500" /> {secondaryLabel}
              </span>
            )}
          </div>
        </div>
      </CardHeader>
      <CardContent>
        {points.length === 0 ? (
          <div className="flex h-44 items-center justify-center rounded-xl border border-dashed text-xs text-muted-foreground">
            No time-series data found in the selected period.
          </div>
        ) : (
          <div className="overflow-x-auto pb-1">
            <div className="flex h-44 min-w-[380px] items-end gap-2 rounded-xl border bg-secondary/20 px-3 pb-2 pt-5">
              {points.map((pt) => {
                const h1 = pt.primary > 0 ? Math.max(6, Math.round((pt.primary / maxVal) * 100)) : 2;
                const h2 =
                  pt.secondary !== undefined && pt.secondary > 0
                    ? Math.max(6, Math.round((pt.secondary / maxVal) * 100))
                    : pt.secondary !== undefined
                      ? 2
                      : null;
                return (
                  <div
                    key={pt.label}
                    title={pt.tooltip}
                    className="flex h-full flex-1 flex-col items-center justify-end gap-1"
                  >
                    <div className="flex h-full w-full items-end justify-center gap-1">
                      <div
                        className="w-3 rounded-t bg-primary transition-all"
                        style={{ height: `${h1}%` }}
                      />
                      {h2 !== null && (
                        <div
                          className="w-3 rounded-t bg-emerald-500 transition-all"
                          style={{ height: `${h2}%` }}
                        />
                      )}
                    </div>
                    <span className="truncate text-[10px] text-muted-foreground">{pt.label}</span>
                  </div>
                );
              })}
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  );
}
