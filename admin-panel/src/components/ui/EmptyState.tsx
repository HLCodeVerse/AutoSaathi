import React from "react";
import { Inbox, Loader2 } from "lucide-react";

export function EmptyState({
  title,
  description,
  action,
  icon,
}: {
  title: string;
  description?: string;
  action?: React.ReactNode;
  icon?: React.ReactNode;
}) {
  return (
    <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-zinc-300 px-6 py-14 text-center dark:border-zinc-800">
      <div className="mb-3 rounded-2xl bg-zinc-100 p-3 text-zinc-400 dark:bg-zinc-800 dark:text-zinc-500">
        {icon ?? <Inbox className="h-6 w-6" />}
      </div>
      <h3 className="text-sm font-bold text-zinc-900 dark:text-zinc-100">
        {title}
      </h3>
      {description && (
        <p className="mt-1 max-w-sm text-xs text-zinc-500 dark:text-zinc-400">
          {description}
        </p>
      )}
      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}

export function Spinner({
  size = "sm",
  className = "",
}: {
  size?: "xs" | "sm" | "md" | "lg";
  className?: string;
}) {
  const sizes = {
    xs: "h-3 w-3",
    sm: "h-4 w-4",
    md: "h-5 w-5",
    lg: "h-7 w-7",
  };
  return <Loader2 className={`animate-spin ${sizes[size]} ${className}`} />;
}

export function ActionOverlay({
  show,
  label = "Processing...",
}: {
  show: boolean;
  label?: string;
}) {
  if (!show) return null;
  return (
    <div className="fixed inset-0 z-[90] flex items-center justify-center bg-zinc-950/35 backdrop-blur-[2px]">
      <div className="flex items-center gap-3 rounded-2xl border border-zinc-800 bg-obsidian-950 px-5 py-3.5 text-sm font-semibold text-white shadow-2xl">
        <Loader2 className="h-5 w-5 animate-spin text-yellow-400" />
        <span>{label}</span>
      </div>
    </div>
  );
}

export function TableSkeleton({ rows = 6 }: { rows?: number }) {
  return (
    <div className="divide-y divide-zinc-100 dark:divide-zinc-800">
      <div className="grid grid-cols-5 gap-4 bg-zinc-50 px-4 py-3 dark:bg-zinc-900">
        {Array.from({ length: 5 }).map((_, i) => (
          <div
            key={i}
            className="h-3 w-20 animate-pulse rounded-full bg-zinc-200 dark:bg-zinc-700"
          />
        ))}
      </div>
      {Array.from({ length: rows }).map((_, i) => (
        <div
          key={i}
          className="flex items-center justify-between gap-4 px-4 py-3.5"
        >
          <div className="flex items-center gap-3">
            <div className="h-9 w-9 shrink-0 animate-pulse rounded-xl bg-zinc-200 dark:bg-zinc-800" />
            <div className="space-y-1.5">
              <div className="h-3.5 w-36 animate-pulse rounded-full bg-zinc-200 dark:bg-zinc-800" />
              <div className="h-2.5 w-24 animate-pulse rounded-full bg-zinc-100 dark:bg-zinc-800/70" />
            </div>
          </div>
          <div className="hidden h-3.5 w-24 animate-pulse rounded-full bg-zinc-200 sm:block dark:bg-zinc-800" />
          <div className="hidden h-3.5 w-16 animate-pulse rounded-full bg-zinc-200 md:block dark:bg-zinc-800" />
          <div className="h-5 w-20 animate-pulse rounded-full bg-zinc-200 dark:bg-zinc-800" />
          <div className="h-8 w-16 animate-pulse rounded-xl bg-zinc-200 dark:bg-zinc-800" />
        </div>
      ))}
    </div>
  );
}

export function CardGridSkeleton({ count = 3 }: { count?: number }) {
  return (
    <div className="grid grid-cols-1 gap-5 md:grid-cols-2 xl:grid-cols-3">
      {Array.from({ length: count }).map((_, i) => (
        <div key={i} className="card space-y-4 p-6">
          <div className="flex items-start justify-between">
            <div className="space-y-2">
              <div className="h-4 w-32 animate-pulse rounded-full bg-zinc-200 dark:bg-zinc-800" />
              <div className="h-3 w-20 animate-pulse rounded-full bg-zinc-100 dark:bg-zinc-800/70" />
            </div>
            <div className="h-5 w-14 animate-pulse rounded-full bg-zinc-200 dark:bg-zinc-800" />
          </div>
          <div className="h-8 w-28 animate-pulse rounded-xl bg-zinc-200 dark:bg-zinc-800" />
          <div className="space-y-2">
            <div className="h-3 w-full animate-pulse rounded-full bg-zinc-100 dark:bg-zinc-800/70" />
            <div className="h-3 w-3/4 animate-pulse rounded-full bg-zinc-100 dark:bg-zinc-800/70" />
          </div>
          <div className="flex gap-2 border-t border-zinc-100 pt-4 dark:border-zinc-800">
            <div className="h-9 flex-1 animate-pulse rounded-xl bg-zinc-200 dark:bg-zinc-800" />
            <div className="h-9 w-9 animate-pulse rounded-xl bg-zinc-200 dark:bg-zinc-800" />
          </div>
        </div>
      ))}
    </div>
  );
}

export function DashboardSkeleton() {
  return (
    <div className="space-y-6">
      {/* Row 1: Dark hero + 2x2 KPIs */}
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-12">
        <div className="h-48 animate-pulse rounded-2xl bg-zinc-900 lg:col-span-5" />
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:col-span-7">
          {Array.from({ length: 4 }).map((_, i) => (
            <div key={i} className="card flex items-start justify-between p-5">
              <div className="space-y-2.5">
                <div className="h-3 w-24 animate-pulse rounded-full bg-zinc-200 dark:bg-zinc-800" />
                <div className="h-7 w-16 animate-pulse rounded-lg bg-zinc-200 dark:bg-zinc-800" />
                <div className="h-2.5 w-32 animate-pulse rounded-full bg-zinc-100 dark:bg-zinc-800/70" />
              </div>
              <div className="h-10 w-10 animate-pulse rounded-xl bg-zinc-200 dark:bg-zinc-800" />
            </div>
          ))}
        </div>
      </div>

      {/* Row 2: Charts */}
      <div className="grid grid-cols-1 gap-5 xl:grid-cols-12">
        <div className="card h-80 animate-pulse p-6 xl:col-span-8" />
        <div className="card h-80 animate-pulse p-6 xl:col-span-4" />
      </div>

      {/* Row 3: Table */}
      <div className="card overflow-hidden">
        <TableSkeleton rows={5} />
      </div>
    </div>
  );
}

export function DetailSkeleton() {
  return (
    <div className="space-y-6">
      <div className="h-36 animate-pulse rounded-2xl bg-zinc-900" />
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {Array.from({ length: 4 }).map((_, i) => (
          <div key={i} className="card space-y-2 p-4">
            <div className="h-3 w-16 animate-pulse rounded-full bg-zinc-200 dark:bg-zinc-800" />
            <div className="h-7 w-20 animate-pulse rounded-lg bg-zinc-200 dark:bg-zinc-800" />
          </div>
        ))}
      </div>
      <div className="card overflow-hidden">
        <TableSkeleton rows={4} />
      </div>
    </div>
  );
}
