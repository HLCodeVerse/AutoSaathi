"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import {
  ArrowLeft,
  Phone,
  Car,
  ShieldBan,
  ShieldCheck,
  RefreshCw,
  School,
  GraduationCap,
  Wallet,
  CreditCard,
  MessageSquare,
} from "lucide-react";
import { Badge } from "@/components/ui/Badge";
import { EmptyState, DetailSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import {
  formatDate,
  formatDateTime,
  formatINR,
  initials,
  languageLabel,
  subscriptionState,
} from "@/lib/utils";

export default function DriverDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { toast } = useToast();
  const [data, setData] = useState<{
    driver: Record<string, any>;
    schools: any[];
    students: any[];
    subPayments: any[];
    invoices: any[];
    payments: any[];
    expenses: any[];
    messages: any[];
  } | null>(null);
  const [loading, setLoading] = useState(true);
  const [tab, setTab] = useState<"students" | "schools" | "finance" | "subs" | "messages">("students");

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await fetch(`/api/drivers/${id}`);
      if (!res.ok) throw new Error();
      setData(await res.json());
    } catch {
      toast("error", "Could not load driver profile");
    } finally {
      setLoading(false);
    }
  }, [id, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const toggleBlock = async () => {
    if (!data?.driver) return;
    const nextBlocked = !data.driver.is_blocked;
    const res = await fetch("/api/subscriptions", {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ driver_id: id, is_blocked: nextBlocked }),
    });
    if (res.ok) {
      toast("success", nextBlocked ? "Driver blocked" : "Driver unblocked");
      load();
    }
  };

  if (loading) {
    return <DetailSkeleton />;
  }

  if (!data?.driver) {
    return (
      <EmptyState
        title="Driver not found"
        action={<Link href="/drivers" className="btn-blue">Back to Drivers</Link>}
      />
    );
  }

  const d = data.driver;
  const sub = subscriptionState(d);
  const totalCollected = data.payments.reduce((s, p) => s + p.amount_paise, 0);
  const totalExpenses = data.expenses.reduce((s, e) => s + e.amount_paise, 0);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Link href="/drivers" className="btn-secondary text-xs">
          <ArrowLeft className="h-3.5 w-3.5" /> Back to Drivers
        </Link>
        <div className="flex gap-2">
          <button onClick={load} className="btn-cyan text-xs">
            <RefreshCw className="h-3.5 w-3.5" /> Refresh
          </button>
          <button
            onClick={toggleBlock}
            className={d.is_blocked ? "btn-green text-xs" : "btn-red text-xs"}
          >
            {d.is_blocked ? <ShieldCheck className="h-3.5 w-3.5" /> : <ShieldBan className="h-3.5 w-3.5" />}
            {d.is_blocked ? "Unblock Driver" : "Block Driver"}
          </button>
        </div>
      </div>

      {/* Obsidian Driver Hero */}
      <div className="card-dark relative overflow-hidden p-6">
        <div className="pointer-events-none absolute -right-12 -top-12 h-48 w-48 rounded-full bg-orange-500/25 blur-3xl" />
        <div className="relative z-10 flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4">
            <div className="flex h-16 w-16 shrink-0 items-center justify-center rounded-2xl bg-gradient-to-br from-yellow-400 to-orange-500 text-xl font-extrabold text-zinc-950 shadow-glow">
              {initials(d.name)}
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="text-2xl font-extrabold text-white">
                  {d.name || "Unnamed Driver"}
                </h1>
                <Badge variant={sub === "active" ? "success" : sub === "blocked" ? "danger" : "warning"}>
                  {sub} · {d.plan_code || "none"}
                </Badge>
              </div>
              <div className="mt-1.5 flex flex-wrap items-center gap-4 text-xs text-zinc-300">
                <span className="inline-flex items-center gap-1.5">
                  <Phone className="h-3.5 w-3.5 text-yellow-400" /> {d.phone || "—"}
                </span>
                <span className="inline-flex items-center gap-1.5 font-mono">
                  <Car className="h-3.5 w-3.5 text-orange-400" /> {d.vehicle_no || "No Vehicle"}
                </span>
                <span>UPI: {d.upi_id || "—"}</span>
                <span>Lang: {languageLabel(d.language)}</span>
              </div>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3 sm:text-right">
            <div>
              <p className="text-[10px] font-bold uppercase text-zinc-400">Paid Until</p>
              <p className="font-mono text-sm font-bold text-yellow-400">
                {d.paid_until ? formatDate(d.paid_until) : "—"}
              </p>
            </div>
            <div>
              <p className="text-[10px] font-bold uppercase text-zinc-400">Trial Ends</p>
              <p className="font-mono text-sm font-bold text-orange-400">
                {d.trial_ends_at ? formatDate(d.trial_ends_at) : "—"}
              </p>
            </div>
          </div>
        </div>
      </div>

      {/* KPI Row */}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <div className="card p-4">
          <p className="text-[11px] font-bold uppercase text-zinc-500">Schools</p>
          <p className="mt-1 font-mono text-2xl font-extrabold">{data.schools.length}</p>
        </div>
        <div className="card p-4">
          <p className="text-[11px] font-bold uppercase text-zinc-500">Students</p>
          <p className="mt-1 font-mono text-2xl font-extrabold">{data.students.length}</p>
        </div>
        <div className="card p-4">
          <p className="text-[11px] font-bold uppercase text-zinc-500">Fees Collected</p>
          <p className="mt-1 font-mono text-2xl font-extrabold text-emerald-600">{formatINR(totalCollected)}</p>
        </div>
        <div className="card p-4">
          <p className="text-[11px] font-bold uppercase text-zinc-500">Expenses</p>
          <p className="mt-1 font-mono text-2xl font-extrabold text-red-600">{formatINR(totalExpenses)}</p>
        </div>
      </div>

      {/* Tabs */}
      <div className="flex flex-wrap gap-2 border-b border-zinc-200 pb-3 dark:border-zinc-800">
        {[
          { key: "students", label: `Students (${data.students.length})`, icon: GraduationCap },
          { key: "schools", label: `Schools (${data.schools.length})`, icon: School },
          { key: "finance", label: `Invoices & Payments (${data.payments.length})`, icon: Wallet },
          { key: "subs", label: `Subscription History (${data.subPayments.length})`, icon: CreditCard },
          { key: "messages", label: `Messages (${data.messages.length})`, icon: MessageSquare },
        ].map((t) => {
          const Icon = t.icon;
          return (
            <button
              key={t.key}
              onClick={() => setTab(t.key as typeof tab)}
              className={`inline-flex items-center gap-2 rounded-xl px-3.5 py-2 text-xs font-bold transition ${
                tab === t.key
                  ? "bg-zinc-950 text-yellow-400 dark:bg-yellow-400 dark:text-zinc-950"
                  : "bg-white text-zinc-600 hover:bg-zinc-100 dark:bg-zinc-900 dark:text-zinc-400"
              }`}
            >
              <Icon className="h-3.5 w-3.5" /> {t.label}
            </button>
          );
        })}
      </div>

      <div className="card overflow-hidden">
        {tab === "students" && (
          data.students.length === 0 ? (
            <div className="p-6"><EmptyState title="No students assigned" /></div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-zinc-50 dark:bg-zinc-900">
                  <tr>
                    <th className="table-th">Student</th>
                    <th className="table-th">School</th>
                    <th className="table-th">Route</th>
                    <th className="table-th">Monthly Fee</th>
                    <th className="table-th text-right">Details</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-zinc-100 dark:divide-zinc-800">
                  {data.students.map((st) => (
                    <tr key={st.id}>
                      <td className="table-td font-bold">{st.name} <span className="text-xs font-normal text-zinc-500">({st.student_class || "—"})</span></td>
                      <td className="table-td text-xs">{st.school_name || "—"}</td>
                      <td className="table-td text-xs">{st.pickup_point || "—"} → {st.drop_point || "—"}</td>
                      <td className="table-td font-mono font-semibold">{formatINR(st.monthly_fee_paise)}</td>
                      <td className="table-td text-right">
                        <Link href={`/students/${st.id}`} className="btn-cyan px-3 py-1 text-xs">View</Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )
        )}

        {tab === "schools" && (
          data.schools.length === 0 ? (
            <div className="p-6"><EmptyState title="No schools assigned" /></div>
          ) : (
            <div className="grid grid-cols-1 gap-4 p-5 sm:grid-cols-2">
              {data.schools.map((sc) => (
                <Link key={sc.id} href={`/schools/${sc.id}`} className="card p-4 hover:border-orange-500">
                  <div className="flex items-center justify-between">
                    <p className="font-bold">{sc.name}</p>
                    <Badge variant="brand">{sc.student_count} students</Badge>
                  </div>
                  <p className="mt-1 text-xs text-zinc-500">{sc.address || "No address"}</p>
                </Link>
              ))}
            </div>
          )
        )}

        {tab === "finance" && (
          <div className="divide-y divide-zinc-100 dark:divide-zinc-800">
            <div className="p-4">
              <h3 className="mb-3 text-xs font-bold uppercase text-zinc-500">Payments ({data.payments.length})</h3>
              {data.payments.length === 0 ? (
                <p className="text-xs text-zinc-400">No payments yet.</p>
              ) : (
                <div className="space-y-2">
                  {data.payments.map((p) => (
                    <div key={p.id} className="flex items-center justify-between rounded-xl bg-zinc-50 px-3 py-2 text-xs dark:bg-zinc-900">
                      <span><strong>{p.student_name}</strong> · {p.receipt_no} · {p.paid_on}</span>
                      <span className="font-mono font-bold text-emerald-600">{formatINR(p.amount_paise)} ({p.mode})</span>
                    </div>
                  ))}
                </div>
              )}
            </div>
            <div className="p-4">
              <h3 className="mb-3 text-xs font-bold uppercase text-zinc-500">Expenses ({data.expenses.length})</h3>
              {data.expenses.length === 0 ? (
                <p className="text-xs text-zinc-400">No expenses logged.</p>
              ) : (
                <div className="space-y-2">
                  {data.expenses.map((e) => (
                    <div key={e.id} className="flex items-center justify-between rounded-xl bg-zinc-50 px-3 py-2 text-xs dark:bg-zinc-900">
                      <span className="capitalize"><strong>{e.category}</strong> · {e.date} {e.note ? `· ${e.note}` : ""}</span>
                      <span className="font-mono font-bold text-red-600">{formatINR(e.amount_paise)}</span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}

        {tab === "subs" && (
          data.subPayments.length === 0 ? (
            <div className="p-6"><EmptyState title="No subscription payments submitted" /></div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-zinc-50 dark:bg-zinc-900">
                  <tr>
                    <th className="table-th">UTR</th>
                    <th className="table-th">Plan</th>
                    <th className="table-th">Amount</th>
                    <th className="table-th">Status</th>
                    <th className="table-th">Submitted</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-zinc-100 dark:divide-zinc-800">
                  {data.subPayments.map((p) => (
                    <tr key={p.id}>
                      <td className="table-td font-mono text-xs">{p.utr}</td>
                      <td className="table-td">{p.plan_code} ({p.plan_months} mo)</td>
                      <td className="table-td font-mono font-bold">{formatINR(p.amount_paise)}</td>
                      <td className="table-td"><Badge variant={p.status === "approved" ? "success" : p.status === "rejected" ? "danger" : "warning"}>{p.status}</Badge></td>
                      <td className="table-td text-xs">{formatDateTime(p.submitted_at)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )
        )}

        {tab === "messages" && (
          data.messages.length === 0 ? (
            <div className="p-6"><EmptyState title="No messages logged" /></div>
          ) : (
            <div className="divide-y divide-zinc-100 p-4 dark:divide-zinc-800">
              {data.messages.map((m) => (
                <div key={m.id} className="py-3 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="font-bold">{m.student_name || "Student"} · {m.channel.toUpperCase()} · {m.type}</span>
                    <span className="text-zinc-400">{formatDateTime(m.opened_at)}</span>
                  </div>
                  <p className="mt-1 text-zinc-600 dark:text-zinc-300">{m.text}</p>
                </div>
              ))}
            </div>
          )
        )}
      </div>
    </div>
  );
}
