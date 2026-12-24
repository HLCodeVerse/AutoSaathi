"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import {
  ArrowLeft,
  Phone,
  MapPin,
  School,
  Bus,
  RefreshCw,
} from "lucide-react";
import { Badge } from "@/components/ui/Badge";
import { EmptyState, DetailSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import { formatDateTime, formatINR, initials } from "@/lib/utils";

export default function StudentDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { toast } = useToast();
  const [data, setData] = useState<{
    student: Record<string, any>;
    guardians: any[];
    attendance: any[];
    invoices: any[];
    payments: any[];
    messages: any[];
  } | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await fetch(`/api/students/${id}`);
      if (!res.ok) throw new Error();
      setData(await res.json());
    } catch {
      toast("error", "Could not load student details");
    } finally {
      setLoading(false);
    }
  }, [id, toast]);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) {
    return <DetailSkeleton />;
  }

  if (!data?.student) {
    return (
      <EmptyState
        title="Student not found"
        action={<Link href="/students" className="btn-blue">Back to Students</Link>}
      />
    );
  }

  const st = data.student;
  const totalPaid = data.payments.reduce((s, p) => s + p.amount_paise, 0);

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between gap-2">
        <Link href="/students" className="btn-secondary text-xs">
          <ArrowLeft className="h-3.5 w-3.5" /> Back to Students
        </Link>
        <button onClick={load} className="btn-cyan text-xs">
          <RefreshCw className="h-3.5 w-3.5" /> Refresh
        </button>
      </div>

      {/* Hero */}
      <div className="card-dark relative overflow-hidden p-6">
        <div className="pointer-events-none absolute -right-10 -top-10 h-44 w-44 rounded-full bg-yellow-400/20 blur-3xl" />
        <div className="relative z-10 flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4">
            <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-gradient-to-br from-yellow-400 to-orange-500 text-xl font-extrabold text-zinc-950">
              {initials(st.name)}
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="text-2xl font-extrabold text-white">{st.name}</h1>
                <Badge variant={st.active ? "success" : "neutral"}>
                  {st.active ? "Active" : "Inactive"}
                </Badge>
              </div>
              <p className="mt-1 text-xs text-zinc-300">
                Class: {st.student_class || "—"} · Stop #{st.route_order} · Joined {st.join_date}
              </p>
              <p className="mt-1 inline-flex items-center gap-1.5 text-xs text-yellow-400">
                <MapPin className="h-3.5 w-3.5" /> {st.pickup_point || "—"} → {st.drop_point || "—"}
              </p>
            </div>
          </div>
          <div className="sm:text-right">
            <p className="text-[10px] font-bold uppercase text-zinc-400">Monthly Fee</p>
            <p className="font-mono text-3xl font-extrabold text-yellow-400">
              {formatINR(st.monthly_fee_paise)}
            </p>
            <p className="text-xs text-zinc-400">Due day {st.due_day} · Paid {formatINR(totalPaid)}</p>
          </div>
        </div>
      </div>

      {/* Linked Driver & School */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
        <Link href={`/drivers/${st.driver_id}`} className="card flex items-center gap-4 p-5 hover:border-orange-500">
          <div className="rounded-xl bg-zinc-950 p-3 text-yellow-400">
            <Bus className="h-5 w-5" />
          </div>
          <div>
            <p className="text-[10px] font-bold uppercase text-zinc-400">Assigned Driver</p>
            <p className="font-bold">{st.driver_name || "Unknown"}</p>
            <p className="text-xs text-zinc-500">{st.driver_phone || "—"} · {st.driver_vehicle || "No vehicle"}</p>
          </div>
        </Link>
        {st.school_id ? (
          <Link href={`/schools/${st.school_id}`} className="card flex items-center gap-4 p-5 hover:border-orange-500">
            <div className="rounded-xl bg-orange-500 p-3 text-white">
              <School className="h-5 w-5" />
            </div>
            <div>
              <p className="text-[10px] font-bold uppercase text-zinc-400">School</p>
              <p className="font-bold">{st.school_name || "—"}</p>
              <p className="text-xs text-zinc-500">{st.school_address || "—"}</p>
            </div>
          </Link>
        ) : (
          <div className="card flex items-center gap-4 p-5 text-xs text-zinc-400">
            No school assigned yet
          </div>
        )}
      </div>

      {/* Guardians + Invoices */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">
        <div className="card p-5">
          <h2 className="mb-3 text-base font-bold">Guardians ({data.guardians.length})</h2>
          {data.guardians.length === 0 ? (
            <p className="text-xs text-zinc-400">No guardians recorded.</p>
          ) : (
            <div className="space-y-2">
              {data.guardians.map((g) => (
                <div key={g.id} className="flex items-center justify-between rounded-xl border border-zinc-200 p-3 dark:border-zinc-800">
                  <div>
                    <p className="text-sm font-bold">{g.name} <span className="text-xs font-normal text-zinc-500">({g.relation})</span></p>
                    <p className="mt-0.5 inline-flex items-center gap-1.5 text-xs text-zinc-500">
                      <Phone className="h-3 w-3" /> {g.phone}
                    </p>
                  </div>
                  {g.is_primary && <Badge variant="success">Primary</Badge>}
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="card p-5">
          <h2 className="mb-3 text-base font-bold">Fee Invoices ({data.invoices.length})</h2>
          {data.invoices.length === 0 ? (
            <p className="text-xs text-zinc-400">No invoices generated.</p>
          ) : (
            <div className="space-y-2">
              {data.invoices.map((inv) => {
                const net = Math.max(0, inv.amount_paise - inv.discount_paise);
                return (
                  <div key={inv.id} className="flex items-center justify-between rounded-xl bg-zinc-50 px-3 py-2.5 text-xs dark:bg-zinc-900">
                    <span className="font-mono font-bold">{inv.month}</span>
                    <span>Paid {formatINR(inv.paid_paise)} / {formatINR(net)}</span>
                    <Badge variant={inv.paid_paise >= net ? "success" : "warning"}>
                      {inv.paid_paise >= net ? "Paid" : "Due"}
                    </Badge>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* Attendance History */}
      <div className="card p-5">
        <h2 className="mb-3 text-base font-bold">Recent Attendance ({data.attendance.length})</h2>
        {data.attendance.length === 0 ? (
          <p className="text-xs text-zinc-400">No attendance logged yet.</p>
        ) : (
          <div className="flex flex-wrap gap-2">
            {data.attendance.map((a) => (
              <div key={a.id} className="rounded-xl border border-zinc-200 px-3 py-2 text-xs dark:border-zinc-800">
                <span className="font-mono font-semibold">{a.date}</span> · {a.trip} ·{" "}
                <Badge variant={a.status === "present" ? "success" : a.status === "absent" ? "danger" : "warning"}>
                  {a.status}
                </Badge>
              </div>
            ))}
          </div>
        )}
      </div>

      {data.messages.length > 0 && (
        <div className="card p-5">
          <h2 className="mb-3 text-base font-bold">Message Log ({data.messages.length})</h2>
          <div className="divide-y divide-zinc-100 dark:divide-zinc-800">
            {data.messages.map((m) => (
              <div key={m.id} className="py-2 text-xs">
                <span className="font-bold">{m.channel.toUpperCase()}</span> · {m.type} · <span className="text-zinc-400">{formatDateTime(m.opened_at)}</span>
                <p className="mt-1 text-zinc-600 dark:text-zinc-300">{m.text}</p>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
