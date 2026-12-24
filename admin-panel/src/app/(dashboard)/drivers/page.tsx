"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import {
  Search,
  RefreshCw,
  Edit3,
  Eye,
  ShieldBan,
  ShieldCheck,
  Car,
  Phone,
  GraduationCap,
  School,
} from "lucide-react";
import { PageHeader } from "@/components/ui/PageHeader";
import { Badge } from "@/components/ui/Badge";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, TableSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import {
  formatDate,
  formatINR,
  initials,
  languageLabel,
  subscriptionState,
} from "@/lib/utils";

interface Driver {
  id: string;
  name: string;
  phone: string;
  vehicle_no: string;
  upi_id: string;
  language: string;
  created_at: string;
  plan_code: string | null;
  trial_ends_at: string | null;
  paid_until: string | null;
  is_blocked: boolean | null;
  student_count: number;
  school_count: number;
  collected_paise: number;
  expense_paise: number;
}

export default function DriversPage() {
  const { toast } = useToast();
  const [drivers, setDrivers] = useState<Driver[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("all");
  const [editing, setEditing] = useState<Driver | null>(null);
  const [viewing, setViewing] = useState<{
    driver: Driver;
    schools: { id: string; name: string; address: string }[];
    students: { id: string; name: string; student_class: string; monthly_fee_paise: number; active: boolean }[];
  } | null>(null);
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ search, status });
      const res = await fetch(`/api/drivers?${qs}`);
      const json = await res.json();
      setDrivers(json.drivers ?? []);
    } catch {
      toast("error", "Failed to load drivers");
    } finally {
      setLoading(false);
    }
  }, [search, status, toast]);

  useEffect(() => {
    const t = setTimeout(load, 200);
    return () => clearTimeout(t);
  }, [load]);

  const openDetails = async (d: Driver) => {
    try {
      const res = await fetch(`/api/drivers/${d.id}`);
      const json = await res.json();
      setViewing({
        driver: d,
        schools: json.schools ?? [],
        students: json.students ?? [],
      });
    } catch {
      toast("error", "Could not load driver details");
    }
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editing) return;
    setSaving(true);
    try {
      const res = await fetch(`/api/drivers/${editing.id}`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          name: editing.name,
          phone: editing.phone,
          vehicle_no: editing.vehicle_no,
          upi_id: editing.upi_id,
          language: editing.language,
        }),
      });
      if (!res.ok) throw new Error();
      toast("success", "Driver updated");
      setEditing(null);
      load();
    } catch {
      toast("error", "Failed to update driver");
    } finally {
      setSaving(false);
    }
  };

  const toggleBlock = async (d: Driver) => {
    try {
      const nextBlocked = !d.is_blocked;
      const res = await fetch("/api/subscriptions", {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          driver_id: d.id,
          is_blocked: nextBlocked,
        }),
      });
      if (!res.ok) throw new Error();
      toast(
        "success",
        nextBlocked ? "Driver blocked" : "Driver unblocked",
        `${d.name || "Driver"}'s subscription access has been updated.`
      );
      load();
    } catch {
      toast("error", "Failed to update block status");
    }
  };

  const tabs = [
    { key: "all", label: "All Drivers" },
    { key: "active", label: "Active Paid" },
    { key: "trial", label: "Trial" },
    { key: "expired", label: "Expired" },
    { key: "blocked", label: "Blocked" },
  ];

  return (
    <div className="space-y-5">
      <PageHeader
        title="Drivers"
        description="View, edit, monitor subscriptions, and manage access for all registered AutoSaathi drivers."
        actions={
          <button onClick={load} className="btn-secondary">
            <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} />
            Refresh
          </button>
        }
      />

      {/* Filters */}
      <div className="card flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex flex-wrap gap-1.5">
          {tabs.map((t) => (
            <button
              key={t.key}
              onClick={() => setStatus(t.key)}
              className={`rounded-xl px-3 py-1.5 text-xs font-semibold transition ${
                status === t.key
                  ? "bg-brand-600 text-white shadow-sm"
                  : "bg-slate-100 text-slate-600 hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-300 dark:hover:bg-slate-700"
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>
        <div className="relative w-full sm:w-72">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search name, phone, vehicle..."
            className="input pl-9"
          />
        </div>
      </div>

      {/* Table */}
      <div className="card overflow-hidden">
        {loading ? (
          <TableSkeleton rows={6} />
        ) : drivers.length === 0 ? (
          <div className="p-6">
            <EmptyState
              title="No drivers matched your filter"
              description="Try adjusting your search query or switching status tabs."
            />
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                <tr>
                  <th className="table-th">Driver</th>
                  <th className="table-th">Vehicle & UPI</th>
                  <th className="table-th">Students / Schools</th>
                  <th className="table-th">Fees Collected</th>
                  <th className="table-th">Subscription</th>
                  <th className="table-th text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {drivers.map((d) => {
                  const sub = subscriptionState(d);
                  const badgeVariant =
                    sub === "active"
                      ? "success"
                      : sub === "trial"
                        ? "brand"
                        : sub === "blocked"
                          ? "danger"
                          : "warning";

                  return (
                    <tr
                      key={d.id}
                      className="transition hover:bg-slate-50/80 dark:hover:bg-slate-800/30"
                    >
                      <td className="table-td">
                        <div className="flex items-center gap-3">
                          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-brand-100 text-xs font-bold text-brand-700 dark:bg-brand-950 dark:text-brand-300">
                            {initials(d.name)}
                          </div>
                          <div>
                            <Link
                              href={`/drivers/${d.id}`}
                              className="font-semibold text-slate-900 hover:text-orange-600 hover:underline dark:text-white dark:hover:text-yellow-400"
                            >
                              {d.name || "Unnamed Driver"}
                            </Link>
                            <div className="flex items-center gap-2 text-xs text-slate-500">
                              <span className="inline-flex items-center gap-1">
                                <Phone className="h-3 w-3" />
                                {d.phone || "—"}
                              </span>
                              <span>· {languageLabel(d.language)}</span>
                            </div>
                          </div>
                        </div>
                      </td>
                      <td className="table-td">
                        <p className="inline-flex items-center gap-1.5 font-mono text-xs font-semibold text-slate-800 dark:text-slate-200">
                          <Car className="h-3.5 w-3.5 text-slate-400" />
                          {d.vehicle_no || "—"}
                        </p>
                        <p className="mt-0.5 text-xs text-slate-500">
                          {d.upi_id || "No UPI"}
                        </p>
                      </td>
                      <td className="table-td">
                        <div className="flex items-center gap-3 text-xs">
                          <span className="inline-flex items-center gap-1 font-semibold text-slate-900 dark:text-white">
                            <GraduationCap className="h-3.5 w-3.5 text-emerald-500" />
                            {d.student_count}
                          </span>
                          <span className="inline-flex items-center gap-1 text-slate-500">
                            <School className="h-3.5 w-3.5 text-brand-500" />
                            {d.school_count}
                          </span>
                        </div>
                      </td>
                      <td className="table-td font-semibold text-slate-900 dark:text-white">
                        {formatINR(d.collected_paise)}
                        <p className="text-[11px] font-normal text-slate-500">
                          Exp: {formatINR(d.expense_paise)}
                        </p>
                      </td>
                      <td className="table-td">
                        <Badge variant={badgeVariant}>
                          {sub} {d.plan_code ? `· ${d.plan_code}` : ""}
                        </Badge>
                        <p className="mt-1 text-[11px] text-slate-500">
                          {d.paid_until
                            ? `Paid till ${formatDate(d.paid_until)}`
                            : d.trial_ends_at
                              ? `Trial till ${formatDate(d.trial_ends_at)}`
                              : "No sub row"}
                        </p>
                      </td>
                      <td className="table-td">
                        <div className="flex items-center justify-end gap-1.5">
                          <button
                            onClick={() => openDetails(d)}
                            className="btn-ghost p-2"
                            title="View Details"
                          >
                            <Eye className="h-4 w-4" />
                          </button>
                          <button
                            onClick={() => setEditing({ ...d })}
                            className="btn-ghost p-2"
                            title="Edit Driver"
                          >
                            <Edit3 className="h-4 w-4" />
                          </button>
                          <button
                            onClick={() => toggleBlock(d)}
                            className={`btn-ghost p-2 ${
                              d.is_blocked
                                ? "text-emerald-600 hover:bg-emerald-50 dark:text-emerald-400"
                                : "text-rose-600 hover:bg-rose-50 dark:text-rose-400"
                            }`}
                            title={d.is_blocked ? "Unblock Driver" : "Block Driver"}
                          >
                            {d.is_blocked ? (
                              <ShieldCheck className="h-4 w-4" />
                            ) : (
                              <ShieldBan className="h-4 w-4" />
                            )}
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Edit Modal */}
      <Modal
        open={Boolean(editing)}
        onClose={() => setEditing(null)}
        title="Edit Driver Profile"
        subtitle={editing?.id}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setEditing(null)}>
              Cancel
            </button>
            <button
              className="btn-primary"
              onClick={handleSave}
              disabled={saving}
            >
              {saving ? "Saving..." : "Save Changes"}
            </button>
          </>
        }
      >
        {editing && (
          <form onSubmit={handleSave} className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="label">Full Name</label>
              <input
                className="input"
                value={editing.name}
                onChange={(e) => setEditing({ ...editing, name: e.target.value })}
              />
            </div>
            <div>
              <label className="label">Phone</label>
              <input
                className="input"
                value={editing.phone}
                onChange={(e) => setEditing({ ...editing, phone: e.target.value })}
              />
            </div>
            <div>
              <label className="label">Vehicle Number</label>
              <input
                className="input font-mono uppercase"
                value={editing.vehicle_no}
                onChange={(e) =>
                  setEditing({ ...editing, vehicle_no: e.target.value })
                }
              />
            </div>
            <div>
              <label className="label">UPI ID</label>
              <input
                className="input"
                value={editing.upi_id}
                onChange={(e) => setEditing({ ...editing, upi_id: e.target.value })}
              />
            </div>
            <div className="sm:col-span-2">
              <label className="label">App Language</label>
              <select
                className="input"
                value={editing.language}
                onChange={(e) =>
                  setEditing({ ...editing, language: e.target.value })
                }
              >
                <option value="or">Odia (or)</option>
                <option value="hi">Hindi (hi)</option>
                <option value="en">English (en)</option>
              </select>
            </div>
          </form>
        )}
      </Modal>

      {/* Details Modal */}
      <Modal
        open={Boolean(viewing)}
        onClose={() => setViewing(null)}
        title={viewing?.driver.name || "Driver Details"}
        subtitle={`${viewing?.driver.phone || ""} · ${viewing?.driver.vehicle_no || "No vehicle"}`}
        size="lg"
      >
        {viewing && (
          <div className="space-y-5">
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              <div className="rounded-xl bg-slate-50 p-3 dark:bg-slate-800/60">
                <p className="text-[11px] font-semibold uppercase text-slate-400">
                  Schools
                </p>
                <p className="mt-1 text-lg font-bold">{viewing.schools.length}</p>
              </div>
              <div className="rounded-xl bg-slate-50 p-3 dark:bg-slate-800/60">
                <p className="text-[11px] font-semibold uppercase text-slate-400">
                  Students
                </p>
                <p className="mt-1 text-lg font-bold">{viewing.students.length}</p>
              </div>
              <div className="rounded-xl bg-slate-50 p-3 dark:bg-slate-800/60">
                <p className="text-[11px] font-semibold uppercase text-slate-400">
                  Collected
                </p>
                <p className="mt-1 text-lg font-bold text-emerald-600">
                  {formatINR(viewing.driver.collected_paise)}
                </p>
              </div>
              <div className="rounded-xl bg-slate-50 p-3 dark:bg-slate-800/60">
                <p className="text-[11px] font-semibold uppercase text-slate-400">
                  Expenses
                </p>
                <p className="mt-1 text-lg font-bold text-rose-600">
                  {formatINR(viewing.driver.expense_paise)}
                </p>
              </div>
            </div>

            <div>
              <h3 className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">
                Assigned Schools ({viewing.schools.length})
              </h3>
              {viewing.schools.length === 0 ? (
                <p className="text-sm text-slate-400">No schools added yet.</p>
              ) : (
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  {viewing.schools.map((s) => (
                    <div
                      key={s.id}
                      className="rounded-xl border border-slate-200 p-3 dark:border-slate-700"
                    >
                      <p className="text-sm font-semibold">{s.name}</p>
                      <p className="text-xs text-slate-500">{s.address || "—"}</p>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div>
              <h3 className="mb-2 text-xs font-semibold uppercase tracking-wide text-slate-500">
                Students ({viewing.students.length})
              </h3>
              {viewing.students.length === 0 ? (
                <p className="text-sm text-slate-400">No students added yet.</p>
              ) : (
                <div className="max-h-60 divide-y divide-slate-100 overflow-y-auto rounded-xl border border-slate-200 dark:divide-slate-800 dark:border-slate-700">
                  {viewing.students.map((st) => (
                    <div
                      key={st.id}
                      className="flex items-center justify-between px-3 py-2 text-sm"
                    >
                      <div>
                        <p className="font-medium">{st.name}</p>
                        <p className="text-xs text-slate-500">
                          Class: {st.student_class || "—"}
                        </p>
                      </div>
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-semibold">
                          {formatINR(st.monthly_fee_paise)}/mo
                        </span>
                        <Badge variant={st.active ? "success" : "neutral"}>
                          {st.active ? "Active" : "Inactive"}
                        </Badge>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
