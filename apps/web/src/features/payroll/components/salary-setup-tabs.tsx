import { useState } from "react";
import { Calculator, Layers, Pencil, Plus } from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { DataGrid, type DataGridColumn } from "@/components/ui/data-grid";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { EmptyState } from "@/components/ui/empty-state";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { extractApiError } from "@/features/departments/lib/api-error";
import {
  usePreviewStructureMutation,
  useSalaryComponentsQuery,
  useSalaryStructuresQuery,
  useSaveSalaryComponentMutation,
  useSaveSalaryStructureMutation,
} from "@/features/payroll/hooks/use-payroll";
import { formatCurrency } from "@/features/payroll/lib/payroll-format";
import type {
  CalculationBase,
  CalculationType,
  ComponentType,
  SalaryComponentItem,
  SalaryStructureItem,
  StructurePreview,
} from "@/types/payroll";

export function SalaryComponentsTab() {
  const { data: components = [], isLoading } = useSalaryComponentsQuery(true);
  const saveMutation = useSaveSalaryComponentMutation();

  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<SalaryComponentItem | null>(null);
  const [code, setCode] = useState("");
  const [name, setName] = useState("");
  const [componentType, setComponentType] = useState<ComponentType>("EARNING");
  const [calculationType, setCalculationType] = useState<CalculationType>("FIXED");
  const [calculationBase, setCalculationBase] = useState<CalculationBase>("NONE");
  const [defaultValue, setDefaultValue] = useState("0");
  const [proratable, setProratable] = useState(true);
  const [taxable, setTaxable] = useState(true);
  const [statutory, setStatutory] = useState(false);
  const [active, setActive] = useState(true);
  const [displayOrder, setDisplayOrder] = useState("10");
  const [description, setDescription] = useState("");

  function openCreate() {
    setEditing(null);
    setCode("");
    setName("");
    setComponentType("EARNING");
    setCalculationType("FIXED");
    setCalculationBase("NONE");
    setDefaultValue("0");
    setProratable(true);
    setTaxable(true);
    setStatutory(false);
    setActive(true);
    setDisplayOrder(String((components.length + 1) * 10));
    setDescription("");
    setOpen(true);
  }

  function openEdit(item: SalaryComponentItem) {
    setEditing(item);
    setCode(item.code);
    setName(item.name);
    setComponentType(item.componentType);
    setCalculationType(item.calculationType);
    setCalculationBase(item.calculationBase);
    setDefaultValue(String(item.defaultValue));
    setProratable(item.proratable);
    setTaxable(item.taxable);
    setStatutory(item.statutory);
    setActive(item.active);
    setDisplayOrder(String(item.displayOrder));
    setDescription(item.description ?? "");
    setOpen(true);
  }

  async function handleSave(e: React.FormEvent) {
    e.preventDefault();
    try {
      await saveMutation.mutateAsync({
        id: editing?.id,
        payload: {
          code,
          name,
          componentType,
          calculationType,
          calculationBase: calculationType === "FIXED" ? "NONE" : calculationBase,
          defaultValue: Number(defaultValue),
          proratable,
          taxable,
          statutory,
          active,
          displayOrder: Number(displayOrder) || 1,
          description: description || undefined,
        },
      });
      toast.success(editing ? "Salary component updated." : "Salary component created.");
      setOpen(false);
    } catch (err) {
      toast.error(extractApiError(err, "Unable to save salary component.").message);
    }
  }

  const columns: DataGridColumn<SalaryComponentItem>[] = [
    {
      key: "name",
      header: "Component",
      render: (r) => (
        <div>
          <div className="font-semibold text-foreground">{r.name}</div>
          <div className="text-xs text-muted-foreground">{r.code}</div>
        </div>
      ),
    },
    {
      key: "type",
      header: "Type",
      render: (r) => (
        <Badge
          variant={
            r.componentType === "EARNING"
              ? "success"
              : r.componentType === "DEDUCTION"
                ? "warning"
                : "outline"
          }
        >
          {r.componentType}
        </Badge>
      ),
    },
    {
      key: "formula",
      header: "Rule",
      render: (r) => (
        <span className="text-sm text-foreground">
          {r.calculationType === "FIXED"
            ? `Fixed (${r.defaultValue})`
            : `${r.defaultValue}% of ${r.calculationBase}`}
        </span>
      ),
    },
    {
      key: "flags",
      header: "Behavior",
      render: (r) => (
        <div className="flex flex-wrap gap-1.5 text-xs text-muted-foreground">
          {r.proratable ? <Badge variant="outline">Proratable</Badge> : null}
          {r.statutory ? <Badge variant="outline">Statutory Template</Badge> : null}
          {!r.active ? <Badge variant="danger">Inactive</Badge> : null}
        </div>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (r) => (
        <Button size="sm" variant="outline" onClick={() => openEdit(r)}>
          <Pencil className="mr-1 h-3.5 w-3.5" />
          Edit
        </Button>
      ),
    },
  ];

  return (
    <Card>
      <CardHeader>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <CardTitle>Salary Components</CardTitle>
            <CardDescription>
              Configure reusable earnings, deductions, and employer contribution templates.
            </CardDescription>
          </div>
          <Button onClick={openCreate}>
            <Plus className="mr-1.5 h-4 w-4" />
            New Component
          </Button>
        </div>
      </CardHeader>
      <CardContent>
        <DataGrid
          columns={columns}
          emptyState={
            <EmptyState
              description={isLoading ? "Loading components..." : "Create earnings or deduction rules."}
              icon={Layers}
              title="No salary components"
            />
          }
          getRowKey={(r) => r.id}
          rows={components}
        />
      </CardContent>

      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent className="max-w-lg">
          <DialogHeader>
            <DialogTitle>{editing ? "Edit Salary Component" : "Create Salary Component"}</DialogTitle>
            <DialogDescription>
              Configure fixed amounts or percentage formulas tied to Basic or Monthly Gross.
            </DialogDescription>
          </DialogHeader>
          <form className="space-y-4" onSubmit={handleSave}>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label htmlFor="comp-code">Code</Label>
                <Input
                  id="comp-code"
                  required
                  value={code}
                  onChange={(e) => setCode(e.target.value.toUpperCase())}
                />
              </div>
              <div>
                <Label htmlFor="comp-name">Name</Label>
                <Input id="comp-name" required value={name} onChange={(e) => setName(e.target.value)} />
              </div>
            </div>
            <div className="grid grid-cols-3 gap-3">
              <div>
                <Label htmlFor="comp-type">Category</Label>
                <select
                  id="comp-type"
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                  value={componentType}
                  onChange={(e) => setComponentType(e.target.value as ComponentType)}
                >
                  <option value="EARNING">Earning</option>
                  <option value="DEDUCTION">Deduction</option>
                  <option value="EMPLOYER_CONTRIBUTION">Employer Contrib</option>
                </select>
              </div>
              <div>
                <Label htmlFor="calc-type">Calculation</Label>
                <select
                  id="calc-type"
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                  value={calculationType}
                  onChange={(e) => {
                    const next = e.target.value as CalculationType;
                    setCalculationType(next);
                    setCalculationBase(next === "FIXED" ? "NONE" : "MONTHLY_GROSS");
                  }}
                >
                  <option value="FIXED">Fixed</option>
                  <option value="PERCENTAGE">Percentage</option>
                </select>
              </div>
              <div>
                <Label htmlFor="calc-base">Base</Label>
                <select
                  id="calc-base"
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                  disabled={calculationType === "FIXED"}
                  value={calculationType === "FIXED" ? "NONE" : calculationBase}
                  onChange={(e) => setCalculationBase(e.target.value as CalculationBase)}
                >
                  {calculationType === "FIXED" ? (
                    <option value="NONE">None</option>
                  ) : (
                    <>
                      <option value="MONTHLY_GROSS">Monthly Gross</option>
                      <option value="BASIC">Basic Salary</option>
                    </>
                  )}
                </select>
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label htmlFor="comp-val">Default Value / %</Label>
                <Input
                  id="comp-val"
                  min="0"
                  required
                  step="0.01"
                  type="number"
                  value={defaultValue}
                  onChange={(e) => setDefaultValue(e.target.value)}
                />
              </div>
              <div>
                <Label htmlFor="comp-order">Display Order</Label>
                <Input
                  id="comp-order"
                  min="0"
                  type="number"
                  value={displayOrder}
                  onChange={(e) => setDisplayOrder(e.target.value)}
                />
              </div>
            </div>
            <div>
              <Label htmlFor="comp-desc">Description</Label>
              <Input
                id="comp-desc"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
              />
            </div>
            <div className="flex flex-wrap gap-4 text-sm">
              <label className="flex items-center gap-2">
                <input
                  checked={proratable}
                  type="checkbox"
                  onChange={(e) => setProratable(e.target.checked)}
                />
                Proratable
              </label>
              <label className="flex items-center gap-2">
                <input
                  checked={taxable}
                  type="checkbox"
                  onChange={(e) => setTaxable(e.target.checked)}
                />
                Taxable
              </label>
              <label className="flex items-center gap-2">
                <input
                  checked={statutory}
                  type="checkbox"
                  onChange={(e) => setStatutory(e.target.checked)}
                />
                Statutory Template
              </label>
              <label className="flex items-center gap-2">
                <input
                  checked={active}
                  type="checkbox"
                  onChange={(e) => setActive(e.target.checked)}
                />
                Active
              </label>
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setOpen(false)}>
                Cancel
              </Button>
              <Button disabled={saveMutation.isPending} type="submit">
                {saveMutation.isPending ? "Saving..." : "Save Component"}
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>
    </Card>
  );
}

export function SalaryStructuresTab() {
  const { data: structures = [] } = useSalaryStructuresQuery(true);
  const { data: components = [] } = useSalaryComponentsQuery(true);
  const saveMutation = useSaveSalaryStructureMutation();
  const previewMutation = usePreviewStructureMutation();

  const [previewGross, setPreviewGross] = useState("65000");
  const [previewResult, setPreviewResult] = useState<StructurePreview | null>(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<SalaryStructureItem | null>(null);
  const [code, setCode] = useState("");
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [selectedLines, setSelectedLines] = useState<
    Array<{ componentId: string; amountOrPercentage: number; proratable: boolean; displayOrder: number }>
  >([]);

  function openNewStructure() {
    setEditing(null);
    setCode("");
    setName("");
    setDescription("");
    setSelectedLines(
      components
        .filter((c) => c.active)
        .map((c, idx) => ({
          componentId: c.id,
          amountOrPercentage: c.defaultValue,
          proratable: c.proratable,
          displayOrder: idx + 1,
        })),
    );
    setModalOpen(true);
  }

  function openEditStructure(s: SalaryStructureItem) {
    setEditing(s);
    setCode(s.code);
    setName(s.name);
    setDescription(s.description ?? "");
    setSelectedLines(
      s.components.map((c) => ({
        componentId: c.componentId,
        amountOrPercentage: c.amountOrPercentage,
        proratable: c.proratable,
        displayOrder: c.displayOrder,
      })),
    );
    setModalOpen(true);
  }

  async function handleSaveStructure(e: React.FormEvent) {
    e.preventDefault();
    if (selectedLines.length === 0) {
      toast.error("Select at least one salary component.");
      return;
    }
    try {
      await saveMutation.mutateAsync({
        id: editing?.id,
        payload: {
          code,
          name,
          description: description || undefined,
          active: true,
          components: selectedLines,
        },
      });
      toast.success(editing ? "Salary structure updated." : "Salary structure created.");
      setModalOpen(false);
    } catch (err) {
      toast.error(extractApiError(err, "Unable to save salary structure.").message);
    }
  }

  async function handlePreview(structureId: string) {
    try {
      const res = await previewMutation.mutateAsync({
        id: structureId,
        monthlyGross: Number(previewGross) || 50000,
      });
      setPreviewResult(res);
    } catch (err) {
      toast.error(extractApiError(err, "Failed to preview calculation.").message);
    }
  }

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <CardTitle>Salary Structures & Preview Calculator</CardTitle>
              <CardDescription>
                Combine components into reusable compensation templates and test monthly net pay calculation.
              </CardDescription>
            </div>
            <div className="flex flex-wrap items-center gap-2">
              <div className="flex items-center gap-2">
                <Label className="text-xs text-muted-foreground" htmlFor="preview-gross">
                  Test Gross
                </Label>
                <Input
                  id="preview-gross"
                  className="h-9 w-32"
                  min="1"
                  type="number"
                  value={previewGross}
                  onChange={(e) => setPreviewGross(e.target.value)}
                />
              </div>
              <Button onClick={openNewStructure}>
                <Plus className="mr-1.5 h-4 w-4" />
                New Structure
              </Button>
            </div>
          </div>
        </CardHeader>
        <CardContent>
          {structures.length === 0 ? (
            <EmptyState
              description="Create a salary structure combining Basic, allowances, and deductions."
              icon={Layers}
              title="No salary structures configured"
            />
          ) : (
            <div className="grid gap-4 lg:grid-cols-2">
              {structures.map((s) => (
                <div key={s.id} className="rounded-xl border border-border p-4">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <div className="font-semibold text-foreground">{s.name}</div>
                      <div className="text-xs text-muted-foreground">
                        {s.code} • {s.components.length} component(s)
                      </div>
                      {s.description ? (
                        <p className="mt-1 text-xs text-muted-foreground">{s.description}</p>
                      ) : null}
                    </div>
                    <Badge variant={s.active ? "success" : "danger"}>
                      {s.active ? "ACTIVE" : "INACTIVE"}
                    </Badge>
                  </div>
                  <div className="mt-3 space-y-1 text-xs">
                    {s.components.map((c) => (
                      <div key={c.id} className="flex justify-between text-muted-foreground">
                        <span>
                          {c.componentName} ({c.componentType})
                        </span>
                        <span className="font-medium text-foreground">
                          {c.effectiveCalculationType === "FIXED"
                            ? formatCurrency(c.amountOrPercentage)
                            : `${c.amountOrPercentage}% of ${c.effectiveCalculationBase}`}
                        </span>
                      </div>
                    ))}
                  </div>
                  <div className="mt-4 flex flex-wrap gap-2">
                    <Button size="sm" variant="outline" onClick={() => openEditStructure(s)}>
                      <Pencil className="mr-1.5 h-3.5 w-3.5" />
                      Edit
                    </Button>
                    <Button
                      size="sm"
                      variant="secondary"
                      onClick={() => handlePreview(s.id)}
                    >
                      <Calculator className="mr-1.5 h-3.5 w-3.5" />
                      Preview Breakdown
                    </Button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      {previewResult ? (
        <Card>
          <CardHeader>
            <CardTitle>
              Preview: {previewResult.structureName} at {formatCurrency(previewResult.monthlyGross)}
            </CardTitle>
            <CardDescription>
              Gross Earnings {formatCurrency(previewResult.totalEarnings)} • Deductions{" "}
              {formatCurrency(previewResult.totalDeductions)} • Estimated Net{" "}
              {formatCurrency(previewResult.estimatedNetPay)} • Employer Contribs{" "}
              {formatCurrency(previewResult.totalEmployerContributions)}
            </CardDescription>
          </CardHeader>
          <CardContent>
            <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
              {previewResult.lines.map((line) => (
                <div key={line.componentCode} className="rounded-lg border border-border p-3 text-sm">
                  <div className="flex items-center justify-between">
                    <span className="font-medium">{line.componentName}</span>
                    <Badge variant="outline">{line.componentType}</Badge>
                  </div>
                  <div className="mt-1 text-lg font-semibold text-foreground">
                    {formatCurrency(line.monthlyAmount)}
                  </div>
                </div>
              ))}
            </div>
          </CardContent>
        </Card>
      ) : null}

      <Dialog open={modalOpen} onOpenChange={setModalOpen}>
        <DialogContent className="max-h-[90vh] max-w-2xl overflow-y-auto">
          <DialogHeader>
            <DialogTitle>{editing ? "Edit Salary Structure" : "Create Salary Structure"}</DialogTitle>
            <DialogDescription>
              Adjust included components and default percentages or fixed values.
            </DialogDescription>
          </DialogHeader>
          <form className="space-y-4" onSubmit={handleSaveStructure}>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label htmlFor="struct-code">Code</Label>
                <Input
                  id="struct-code"
                  required
                  value={code}
                  onChange={(e) => setCode(e.target.value.toUpperCase())}
                />
              </div>
              <div>
                <Label htmlFor="struct-name">Name</Label>
                <Input
                  id="struct-name"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                />
              </div>
            </div>
            <div>
              <Label htmlFor="struct-desc">Description</Label>
              <Input
                id="struct-desc"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
              />
            </div>

            <div className="space-y-2">
              <div className="text-xs font-semibold uppercase text-muted-foreground">
                Included Components
              </div>
              {components.map((comp) => {
                const idx = selectedLines.findIndex((l) => l.componentId === comp.id);
                const included = idx >= 0;
                const line = included ? selectedLines[idx] : null;
                return (
                  <div
                    key={comp.id}
                    className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-border p-2.5 text-sm"
                  >
                    <label className="flex items-center gap-2 font-medium">
                      <input
                        checked={included}
                        type="checkbox"
                        onChange={(e) => {
                          if (e.target.checked) {
                            setSelectedLines((prev) => [
                              ...prev,
                              {
                                componentId: comp.id,
                                amountOrPercentage: comp.defaultValue,
                                proratable: comp.proratable,
                                displayOrder: comp.displayOrder,
                              },
                            ]);
                          } else {
                            setSelectedLines((prev) =>
                              prev.filter((item) => item.componentId !== comp.id),
                            );
                          }
                        }}
                      />
                      <span>
                        {comp.name} ({comp.code})
                      </span>
                    </label>
                    {included && line ? (
                      <div className="flex items-center gap-2">
                        <Input
                          className="h-8 w-28"
                          min="0"
                          step="0.01"
                          type="number"
                          value={line.amountOrPercentage}
                          onChange={(e) => {
                            const val = Number(e.target.value) || 0;
                            setSelectedLines((prev) =>
                              prev.map((item) =>
                                item.componentId === comp.id
                                  ? { ...item, amountOrPercentage: val }
                                  : item,
                              ),
                            );
                          }}
                        />
                        <label className="flex items-center gap-1 text-xs">
                          <input
                            checked={line.proratable}
                            type="checkbox"
                            onChange={(e) => {
                              const checked = e.target.checked;
                              setSelectedLines((prev) =>
                                prev.map((item) =>
                                  item.componentId === comp.id
                                    ? { ...item, proratable: checked }
                                    : item,
                                ),
                              );
                            }}
                          />
                          Prorate
                        </label>
                      </div>
                    ) : null}
                  </div>
                );
              })}
            </div>

            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>
                Cancel
              </Button>
              <Button disabled={saveMutation.isPending} type="submit">
                {saveMutation.isPending ? "Saving..." : "Save Structure"}
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
