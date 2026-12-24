import { clsx, type ClassValue } from "clsx";
import { twMerge } from "tailwind-merge";

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatINR(paise: number | string | null | undefined): string {
  const value = Number(paise ?? 0) / 100;
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: value % 1 === 0 ? 0 : 2,
  }).format(value);
}

export function formatRupeesCompact(paise: number | string | null | undefined): string {
  const value = Number(paise ?? 0) / 100;
  if (value >= 100000) return `₹${(value / 100000).toFixed(1)}L`;
  if (value >= 1000) return `₹${(value / 1000).toFixed(1)}k`;
  return `₹${Math.round(value)}`;
}

export function formatDate(value: string | number | null | undefined): string {
  if (!value) return "—";
  const d =
    typeof value === "number" || /^\d{12,}$/.test(String(value))
      ? new Date(Number(value))
      : new Date(String(value));
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleDateString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
}

export function formatDateTime(value: string | number | null | undefined): string {
  if (!value) return "—";
  const d =
    typeof value === "number" || /^\d{12,}$/.test(String(value))
      ? new Date(Number(value))
      : new Date(String(value));
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

export function formatRelative(value: string | number | null | undefined): string {
  if (!value) return "—";
  const d =
    typeof value === "number" || /^\d{12,}$/.test(String(value))
      ? new Date(Number(value))
      : new Date(String(value));
  if (Number.isNaN(d.getTime())) return "—";
  const diff = Date.now() - d.getTime();
  const abs = Math.abs(diff);
  const mins = Math.floor(abs / 60000);
  const hrs = Math.floor(abs / 3600000);
  const days = Math.floor(abs / 86400000);
  if (mins < 1) return "just now";
  if (mins < 60) return diff >= 0 ? `${mins}m ago` : `in ${mins}m`;
  if (hrs < 24) return diff >= 0 ? `${hrs}h ago` : `in ${hrs}h`;
  return diff >= 0 ? `${days}d ago` : `in ${days}d`;
}

export function toInputDate(value: string | null | undefined): string {
  if (!value) return "";
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value).slice(0, 10);
  return d.toISOString().slice(0, 10);
}

export function currentMonth(): string {
  return new Date().toISOString().slice(0, 7);
}

export function todayISO(): string {
  return new Date().toISOString().slice(0, 10);
}

export function subscriptionState(sub: {
  is_blocked?: boolean | null;
  paid_until?: string | null;
  trial_ends_at?: string | null;
}): "blocked" | "active" | "trial" | "expired" | "none" {
  if (!sub.trial_ends_at && !sub.paid_until) return "none";
  if (sub.is_blocked) return "blocked";
  const now = Date.now();
  if (sub.paid_until && new Date(sub.paid_until).getTime() > now) {
    return "active";
  }
  if (sub.trial_ends_at && new Date(sub.trial_ends_at).getTime() > now) {
    return "trial";
  }
  return "expired";
}

export function languageLabel(code: string | null | undefined): string {
  switch (code) {
    case "or":
      return "Odia";
    case "hi":
      return "Hindi";
    case "en":
      return "English";
    default:
      return (code || "or").toUpperCase();
  }
}

export function initials(name: string | null | undefined): string {
  const parts = (name || "A").trim().split(/\s+/);
  if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
  return parts[0].slice(0, 2).toUpperCase();
}
