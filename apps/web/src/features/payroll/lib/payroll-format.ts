import type { PayrollRecordStatus, PayrollRunStatus, PayslipStatus } from "@/types/payroll";

const MONTHS = [
  "January",
  "February",
  "March",
  "April",
  "May",
  "June",
  "July",
  "August",
  "September",
  "October",
  "November",
  "December",
];

export function formatCurrency(amount: number | null | undefined, currencyCode = "INR") {
  const num = typeof amount === "number" ? amount : 0;
  try {
    return new Intl.NumberFormat("en-IN", {
      style: "currency",
      currency: currencyCode || "INR",
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    }).format(num);
  } catch {
    return `${currencyCode} ${num.toFixed(2)}`;
  }
}

export function formatPayrollPeriod(month: number, year: number) {
  const name = MONTHS[month - 1] ?? `Month ${month}`;
  return `${name} ${year}`;
}

export function getRunStatusVariant(status: PayrollRunStatus) {
  switch (status) {
    case "FINALIZED":
      return "success";
    case "APPROVED":
    case "CALCULATED":
      return "warning";
    case "FAILED":
    case "CANCELLED":
      return "danger";
    default:
      return "default";
  }
}

export function getRecordStatusVariant(status: PayrollRecordStatus) {
  switch (status) {
    case "LOCKED":
      return "success";
    case "FLAGGED":
      return "danger";
    default:
      return "default";
  }
}

export function getPayslipStatusVariant(status: PayslipStatus) {
  return status === "PUBLISHED" ? "success" : "warning";
}

export function triggerBlobDownload(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}
