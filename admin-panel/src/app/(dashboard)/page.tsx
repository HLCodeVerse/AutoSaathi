"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import {
  Users,
  GraduationCap,
  School,
  IndianRupee,
  Clock,
  TrendingUp,
  RefreshCw,
  Check,
  X,
  ArrowUpRight,
  MessageSquare,
  Plus,
  CreditCard,
  Wallet,
  CalendarCheck,
  Sparkles,
} from "lucide-react";
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  BarChart,
  Bar,
  PieChart,
  Pie,
  Cell,
} from "recharts";
import { Badge } from "@/components/ui/Badge";
import { DashboardSkeleton, ActionOverlay, Spinner } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import {
  formatINR,
  formatRupeesCompact,
  formatRelative,
  initials,
  subscriptionState,
} from "@/lib/utils";

interface DashboardData {
  counts: {
    drivers: number;
    students: number;
    activeStudents: number;
    schools: number;
    guardians: number;
    pendingSubPayments: number;
    messagesSent: number;
  };
  revenue: {
    subRevenuePaise: number;
    feeCollectedPaise: number;
    feeInvoicedPaise: number;
    expensesPaise: number;
  };
  subBreakdown: { status: string; count: number }[];
  monthlyFinance: { month: string; fees: number; expenses: number }[];
  attendanceTrend: { date: string; present: number; absent: number; leave: number }[];
  pendingPayments: {
    id: string;
    driver_name: string;
    driver_phone: string;
    amount_paise: number;
    utr: string;
    plan_months: number;
    plan_code: string;
    submitted_at: string;
  }[];
  recentDrivers: {
    id: string;
    name: string;
    phone: string;
    vehicle_no: string;
    plan_code: string | null;
    is_blocked: boolean | null;
    paid_until: string | null;
    trial_ends_at: string | null;
    student_count: number;
    created_at: string;
  }[];
}

const PIE_COLORS: Record<string, string> = {
  active: "#16a34a",
  trial: "#facc15",
  expired: "#f97316",
  blocked: "#dc2626",
};

export default function DashboardPage() {
  const { toast } = useToast();
  const [data, setData] = useState<DashboardData | null>(null);
  const [loading, setLoading] = useState(true);
  const [actingId, setActingId] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await fetch("/api/dashboard");
      if (!res.ok) throw new Error("Failed to load dashboard");
      const json = await res.json();
      setData(json);
    } catch {
      toast("error", "Could not load dashboard metrics");
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    load();
  }, [load]);

  const handleReview = async (id: string, action: "approve" | "reject") => {
    setActingId(id);
    try {
      const res = await fetch(`/api/subscription-payments/${id}`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ action }),
      });
      if (!res.ok) throw new Error();
      toast(
        "success",
        action === "approve" ? "Payment approved" : "Payment rejected",
        action === "approve"
          ? "Driver subscription has been extended."
          : "Payment request marked as rejected."
      );
      load();
    } catch {
      toast("error", "Failed to review payment");
    } finally {
      setActingId(null);
    }
  };

  const pieData = (data?.subBreakdown ?? []).filter((x) => x.count > 0);
  const netProfitPaise =
    (data?.revenue.feeCollectedPaise ?? 0) - (data?.revenue.expensesPaise ?? 0);

  return (
    <div className="space-y-6">
      {/* Modern Header Banner */}
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <div className="mb-1.5 inline-flex items-center gap-1.5 rounded-full bg-yellow-400 px-3 py-0.5 text-[11px] font-bold uppercase tracking-wider text-zinc-950">
            <Sparkles className="h-3 w-3" /> Live Control Center
          </div>
          <h1 className="text-3xl font-extrabold tracking-tight text-zinc-950 dark:text-white">
            Dashboard <span className="text-orange-500">Overview</span>
          </h1>
          <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">
            Real-time metrics across drivers, students, attendance, fees & subscriptions.
          </p>
        </div>

        {/* Color-coded Action Buttons (Blue, Green, Cyan, Orange) */}
        <div className="flex flex-wrap items-center gap-2">
          <button
            onClick={load}
            disabled={loading}
            className="btn-cyan text-xs"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`} />
            Sync Data
          </button>
          <Link href="/students" className="btn-green text-xs">
            <Plus className="h-3.5 w-3.5" />
            Add Student
          </Link>
          <Link href="/subscriptions" className="btn-blue text-xs">
            <CreditCard className="h-3.5 w-3.5" />
            Manage Plans
          </Link>
          <Link href="/finance" className="btn-orange text-xs">
            <Wallet className="h-3.5 w-3.5" />
            Finance Ledger
          </Link>
        </div>
      </div>

      {/* BENTO GRID ROW 1: Dark Hero Revenue Card + KPI Micro Cards */}
      {loading && !data ? (
        <DashboardSkeleton />
      ) : (
      <>
      <ActionOverlay show={Boolean(actingId)} label="Updating payment..." />
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-12">
        {/* Dark Obsidian Hero Card (Span 5) */}
        <div className="card-dark relative overflow-hidden p-6 lg:col-span-5">
          <div className="pointer-events-none absolute -right-12 -top-12 h-44 w-44 rounded-full bg-orange-500/25 blur-3xl" />
          <div className="pointer-events-none absolute -bottom-10 -left-10 h-36 w-36 rounded-full bg-yellow-400/20 blur-3xl" />
          <div className="relative z-10 flex h-full flex-col justify-between gap-6">
            <div className="flex items-start justify-between">
              <div>
                <p className="text-[11px] font-bold uppercase tracking-widest text-yellow-400">
                  Subscription Revenue
                </p>
                <p className="mt-2 font-mono text-4xl font-extrabold tracking-tight text-white">
                  {data ? formatINR(data.revenue.subRevenuePaise) : "—"}
                </p>
                <p className="mt-1.5 text-xs text-zinc-400">
                  Total approved platform payments
                </p>
              </div>
              <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-gradient-to-br from-yellow-400 to-orange-500 text-zinc-950 shadow-glow">
                <IndianRupee className="h-6 w-6" />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3 border-t border-zinc-800 pt-4">
              <div>
                <p className="text-[10px] font-bold uppercase tracking-wider text-zinc-400">
                  Fees Collected
                </p>
                <p className="mt-0.5 font-mono text-lg font-bold text-yellow-400">
                  {data ? formatRupeesCompact(data.revenue.feeCollectedPaise) : "—"}
                </p>
              </div>
              <div>
                <p className="text-[10px] font-bold uppercase tracking-wider text-zinc-400">
                  Net Balance
                </p>
                <p className="mt-0.5 font-mono text-lg font-bold text-orange-400">
                  {data ? formatRupeesCompact(netProfitPaise) : "—"}
                </p>
              </div>
            </div>
          </div>
        </div>

        {/* 2x2 Bento Stat Grid (Span 7) */}
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:col-span-7">
          {[
            {
              label: "Total Drivers",
              value: data ? data.counts.drivers.toLocaleString("en-IN") : "—",
              sub: `${data?.counts.schools ?? 0} schools registered`,
              icon: Users,
              accent: "bg-zinc-950 text-yellow-400 dark:bg-yellow-400 dark:text-zinc-950",
              href: "/drivers",
            },
            {
              label: "Active Students",
              value: data ? data.counts.activeStudents.toLocaleString("en-IN") : "—",
              sub: `${data?.counts.students ?? 0} total · ${data?.counts.guardians ?? 0} guardians`,
              icon: GraduationCap,
              accent: "bg-orange-500 text-white",
              href: "/students",
            },
            {
              label: "Pending Approvals",
              value: data ? data.counts.pendingSubPayments.toString() : "—",
              sub: "UTR proofs awaiting review",
              icon: Clock,
              accent: "bg-yellow-400 text-zinc-950",
              href: "/subscriptions",
            },
            {
              label: "Messages Logged",
              value: data ? data.counts.messagesSent.toLocaleString("en-IN") : "—",
              sub: "WhatsApp & SMS reminders",
              icon: MessageSquare,
              accent: "bg-cyan-600 text-white",
              href: "/messages",
            },
          ].map((kpi) => {
            const Icon = kpi.icon;
            return (
              <Link
                key={kpi.label}
                href={kpi.href}
                className="card group flex items-start justify-between p-5 hover:-translate-y-0.5 hover:border-orange-400 hover:shadow-md dark:hover:border-yellow-400"
              >
                <div>
                  <p className="text-[11px] font-bold uppercase tracking-wider text-zinc-500 dark:text-zinc-400">
                    {kpi.label}
                  </p>
                  <p className="mt-2 font-mono text-3xl font-extrabold tracking-tight text-zinc-950 dark:text-white">
                    {kpi.value}
                  </p>
                  <p className="mt-1 text-xs text-zinc-500 dark:text-zinc-400">
                    {kpi.sub}
                  </p>
                </div>
                <div className="flex flex-col items-end gap-2">
                  <div className={`rounded-xl p-2.5 ${kpi.accent}`}>
                    <Icon className="h-5 w-5" />
                  </div>
                  <ArrowUpRight className="h-4 w-4 text-zinc-300 transition group-hover:text-orange-500" />
                </div>
              </Link>
            );
          })}
        </div>
      </div>

      {/* BENTO GRID ROW 2: Charts */}
      <div className="grid grid-cols-1 gap-5 xl:grid-cols-12">
        {/* Fees vs Expenses Area Chart (Span 8) */}
        <div className="card p-6 xl:col-span-8">
          <div className="mb-5 flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="flex items-center gap-2 text-base font-bold text-zinc-950 dark:text-white">
                <TrendingUp className="h-4 w-4 text-orange-500" />
                Fee Collections vs Expenses
              </h2>
              <p className="text-xs text-zinc-500 dark:text-zinc-400">
                6-month financial pulse across all AutoSaathi drivers (INR)
              </p>
            </div>
            <div className="flex items-center gap-4 text-xs font-semibold">
              <span className="flex items-center gap-1.5 text-zinc-700 dark:text-zinc-300">
                <span className="h-2.5 w-2.5 rounded-full bg-orange-500" />
                Fees Collected
              </span>
              <span className="flex items-center gap-1.5 text-zinc-700 dark:text-zinc-300">
                <span className="h-2.5 w-2.5 rounded-full bg-zinc-900 dark:bg-yellow-400" />
                Expenses
              </span>
            </div>
          </div>
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={data?.monthlyFinance ?? []}>
                <defs>
                  <linearGradient id="feesOrangeGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#f97316" stopOpacity={0.38} />
                    <stop offset="95%" stopColor="#f97316" stopOpacity={0} />
                  </linearGradient>
                  <linearGradient id="expBlackGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#09090b" stopOpacity={0.2} />
                    <stop offset="95%" stopColor="#09090b" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#a1a1aa" strokeOpacity={0.2} />
                <XAxis dataKey="month" tick={{ fontSize: 12, fill: "#71717a" }} axisLine={false} tickLine={false} />
                <YAxis tick={{ fontSize: 12, fill: "#71717a" }} axisLine={false} tickLine={false} />
                <Tooltip
                  contentStyle={{
                    borderRadius: "12px",
                    border: "1px solid #facc15",
                    backgroundColor: "#09090b",
                    color: "#fafafa",
                    fontSize: "12px",
                  }}
                />
                <Area
                  type="monotone"
                  dataKey="fees"
                  name="Fees (₹)"
                  stroke="#f97316"
                  strokeWidth={2.5}
                  fill="url(#feesOrangeGrad)"
                />
                <Area
                  type="monotone"
                  dataKey="expenses"
                  name="Expenses (₹)"
                  stroke="#18181b"
                  strokeWidth={2}
                  fill="url(#expBlackGrad)"
                />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Subscription Donut (Span 4) */}
        <div className="card p-6 xl:col-span-4">
          <div className="mb-4">
            <h2 className="text-base font-bold text-zinc-950 dark:text-white">
              Subscription Health
            </h2>
            <p className="text-xs text-zinc-500 dark:text-zinc-400">
              Active vs trial vs expired drivers
            </p>
          </div>
          {pieData.length === 0 ? (
            <div className="flex h-52 items-center justify-center text-xs text-zinc-400">
              No subscription records yet
            </div>
          ) : (
            <>
              <div className="h-48 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={pieData}
                      dataKey="count"
                      nameKey="status"
                      innerRadius={54}
                      outerRadius={80}
                      paddingAngle={4}
                    >
                      {pieData.map((entry) => (
                        <Cell
                          key={entry.status}
                          fill={PIE_COLORS[entry.status] || "#71717a"}
                        />
                      ))}
                    </Pie>
                    <Tooltip
                      contentStyle={{
                        borderRadius: "10px",
                        border: "1px solid #facc15",
                        backgroundColor: "#09090b",
                        color: "#fff",
                        fontSize: "12px",
                      }}
                    />
                  </PieChart>
                </ResponsiveContainer>
              </div>
              <div className="mt-2 grid grid-cols-2 gap-2">
                {pieData.map((item) => (
                  <div
                    key={item.status}
                    className="flex items-center justify-between rounded-xl border border-zinc-200 bg-zinc-50 px-3 py-2 text-xs dark:border-zinc-800 dark:bg-zinc-900"
                  >
                    <span className="flex items-center gap-2 font-medium capitalize text-zinc-700 dark:text-zinc-300">
                      <span
                        className="h-2.5 w-2.5 rounded-full"
                        style={{ backgroundColor: PIE_COLORS[item.status] || "#71717a" }}
                      />
                      {item.status}
                    </span>
                    <span className="font-mono font-bold text-zinc-950 dark:text-white">
                      {item.count}
                    </span>
                  </div>
                ))}
              </div>
            </>
          )}
        </div>
      </div>

      {/* BENTO GRID ROW 3: UTR Approvals + Attendance */}
      <div className="grid grid-cols-1 gap-5 xl:grid-cols-2">
        <div className="card overflow-hidden">
          <div className="flex items-center justify-between border-b border-zinc-200 px-5 py-4 dark:border-zinc-800">
            <div>
              <h2 className="text-base font-bold text-zinc-950 dark:text-white">
                Pending UTR Approvals
              </h2>
              <p className="text-xs text-zinc-500">
                Approve in Green · Reject in Red
              </p>
            </div>
            <Link href="/subscriptions" className="btn-cyan px-3 py-1.5 text-xs">
              View All
            </Link>
          </div>
          <div className="divide-y divide-zinc-100 dark:divide-zinc-800">
            {(data?.pendingPayments ?? []).length === 0 ? (
              <div className="px-5 py-10 text-center text-sm text-zinc-500">
                All caught up — no pending subscription payments.
              </div>
            ) : (
              data!.pendingPayments.map((p) => (
                <div
                  key={p.id}
                  className="flex flex-col gap-3 px-5 py-3.5 sm:flex-row sm:items-center sm:justify-between"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <p className="truncate text-sm font-bold text-zinc-950 dark:text-white">
                        {p.driver_name}
                      </p>
                      <Badge variant="warning">{p.plan_code}</Badge>
                      <Badge variant="neutral">{p.plan_months} mo</Badge>
                    </div>
                    <p className="mt-0.5 text-xs text-zinc-500">
                      UTR: <span className="font-mono">{p.utr}</span> ·{" "}
                      <span className="font-bold text-zinc-900 dark:text-white">
                        {formatINR(p.amount_paise)}
                      </span>{" "}
                      · {formatRelative(p.submitted_at)}
                    </p>
                  </div>
                  <div className="flex shrink-0 items-center gap-2">
                    <button
                      onClick={() => handleReview(p.id, "approve")}
                      disabled={actingId === p.id}
                      className="btn-green px-3 py-1.5 text-xs"
                    >
                      {actingId === p.id ? <Spinner size="xs" /> : <Check className="h-3.5 w-3.5" />} Approve
                    </button>
                    <button
                      onClick={() => handleReview(p.id, "reject")}
                      disabled={actingId === p.id}
                      className="btn-red px-2.5 py-1.5 text-xs"
                    >
                      {actingId === p.id ? <Spinner size="xs" /> : <X className="h-3.5 w-3.5" />}
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>

        <div className="card p-6">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h2 className="flex items-center gap-2 text-base font-bold text-zinc-950 dark:text-white">
                <CalendarCheck className="h-4 w-4 text-orange-500" />
                Recent Attendance Trend
              </h2>
              <p className="text-xs text-zinc-500">Last 7 recorded days</p>
            </div>
            <Link href="/attendance" className="btn-blue px-3 py-1.5 text-xs">
              Open Logs
            </Link>
          </div>
          {(data?.attendanceTrend ?? []).length === 0 ? (
            <div className="flex h-56 items-center justify-center text-xs text-zinc-400">
              No attendance records logged yet
            </div>
          ) : (
            <div className="h-56 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data?.attendanceTrend ?? []}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#a1a1aa" strokeOpacity={0.2} />
                  <XAxis dataKey="date" tick={{ fontSize: 11, fill: "#71717a" }} axisLine={false} tickLine={false} />
                  <YAxis tick={{ fontSize: 11, fill: "#71717a" }} axisLine={false} tickLine={false} />
                  <Tooltip
                    contentStyle={{
                      borderRadius: "10px",
                      border: "1px solid #facc15",
                      backgroundColor: "#09090b",
                      color: "#fff",
                      fontSize: "12px",
                    }}
                  />
                  <Bar dataKey="present" name="Present" fill="#16a34a" radius={[6, 6, 0, 0]} />
                  <Bar dataKey="absent" name="Absent" fill="#dc2626" radius={[6, 6, 0, 0]} />
                  <Bar dataKey="leave" name="Leave" fill="#facc15" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
      </div>

      {/* Recent Drivers Table */}
      <div className="card overflow-hidden">
        <div className="flex items-center justify-between border-b border-zinc-200 px-5 py-4 dark:border-zinc-800">
          <div>
            <h2 className="text-base font-bold text-zinc-950 dark:text-white">
              Recent Drivers
            </h2>
            <p className="text-xs text-zinc-500">Latest onboarded drivers</p>
          </div>
          <Link href="/drivers" className="btn-blue px-3 py-1.5 text-xs">
            View Directory
          </Link>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-zinc-50 dark:bg-zinc-900">
              <tr>
                <th className="table-th">Driver</th>
                <th className="table-th">Vehicle</th>
                <th className="table-th">Students</th>
                <th className="table-th">Subscription</th>
                <th className="table-th">Joined</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zinc-100 dark:divide-zinc-800">
              {(data?.recentDrivers ?? []).length === 0 ? (
                <tr>
                  <td colSpan={5} className="py-10 text-center text-sm text-zinc-400">
                    No drivers found in database.
                  </td>
                </tr>
              ) : (
                data!.recentDrivers.map((d) => {
                  const state = subscriptionState(d);
                  const variant =
                    state === "active"
                      ? "success"
                      : state === "trial"
                        ? "warning"
                        : state === "blocked"
                          ? "danger"
                          : "neutral";
                  return (
                    <tr
                      key={d.id}
                      className="transition hover:bg-orange-50/50 dark:hover:bg-zinc-900/60"
                    >
                      <td className="table-td">
                        <div className="flex items-center gap-3">
                          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-zinc-950 text-xs font-extrabold text-yellow-400">
                            {initials(d.name)}
                          </div>
                          <div>
                            <p className="font-bold text-zinc-950 dark:text-white">
                              {d.name || "Unnamed Driver"}
                            </p>
                            <p className="text-xs text-zinc-500">{d.phone || "—"}</p>
                          </div>
                        </div>
                      </td>
                      <td className="table-td font-mono text-xs font-semibold">
                        {d.vehicle_no || "—"}
                      </td>
                      <td className="table-td font-mono font-bold text-zinc-950 dark:text-white">
                        {d.student_count}
                      </td>
                      <td className="table-td">
                        <Badge variant={variant}>
                          {state} {d.plan_code ? `· ${d.plan_code}` : ""}
                        </Badge>
                      </td>
                      <td className="table-td text-xs text-zinc-500">
                        {formatRelative(d.created_at)}
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>
      </>
      )}
    </div>
  );
}
