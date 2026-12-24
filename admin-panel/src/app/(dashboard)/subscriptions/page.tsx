"use client";

import React, { useCallback, useEffect, useState } from "react";
import {
  Check,
  X,
  Plus,
  Edit3,
  Trash2,
  RefreshCw,
  CreditCard,
  ShieldBan,
  ShieldCheck,
  Sparkles,
  FileImage,
  CalendarPlus,
} from "lucide-react";
import { PageHeader } from "@/components/ui/PageHeader";
import { Badge } from "@/components/ui/Badge";
import { Modal } from "@/components/ui/Modal";
import { ConfirmDialog } from "@/components/ui/ConfirmDialog";
import { EmptyState, TableSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import {
  formatDate,
  formatDateTime,
  formatINR,
  subscriptionState,
  toInputDate,
} from "@/lib/utils";

interface SubPayment {
  id: string;
  driver_id: string;
  driver_name: string;
  driver_phone: string;
  vehicle_no: string;
  amount_paise: number;
  utr: string;
  status: "pending" | "approved" | "rejected";
  submitted_at: string;
  reviewed_at: string | null;
  plan_months: number;
  plan_code: string;
  plan_name: string | null;
  receipt_url: string | null;
}

interface Subscription {
  driver_id: string;
  driver_name: string;
  driver_phone: string;
  vehicle_no: string;
  trial_ends_at: string;
  paid_until: string | null;
  is_blocked: boolean;
  plan_code: string;
  plan_name: string | null;
  updated_at: string;
}

interface Plan {
  code: string;
  name: string;
  description: string;
  price_paise: number;
  duration_days: number;
  badge: string;
  max_students: number;
  allow_ai: boolean;
  allow_route_map: boolean;
  allow_reports: boolean;
  allow_qr_share: boolean;
  allow_cloud_sync: boolean;
  allow_backup: boolean;
  features: string[];
  is_active: boolean;
  sort_order: number;
}

const emptyPlan: Plan = {
  code: "",
  name: "",
  description: "",
  price_paise: 9900,
  duration_days: 30,
  badge: "",
  max_students: 0,
  allow_ai: true,
  allow_route_map: true,
  allow_reports: true,
  allow_qr_share: true,
  allow_cloud_sync: true,
  allow_backup: true,
  features: [],
  is_active: true,
  sort_order: 10,
};

export default function SubscriptionsPage() {
  const { toast } = useToast();
  const [tab, setTab] = useState<"payments" | "subscriptions" | "plans">("payments");
  const [payFilter, setPayFilter] = useState("all");
  const [payments, setPayments] = useState<SubPayment[]>([]);
  const [subs, setSubs] = useState<Subscription[]>([]);
  const [plans, setPlans] = useState<Plan[]>([]);
  const [loading, setLoading] = useState(true);
  const [actingId, setActingId] = useState<string | null>(null);

  const [editSub, setEditSub] = useState<Subscription | null>(null);
  const [editPlan, setEditPlan] = useState<Plan | null>(null);
  const [featuresText, setFeaturesText] = useState("");
  const [deletePlanCode, setDeletePlanCode] = useState<string | null>(null);
  const [receiptPreview, setReceiptPreview] = useState<SubPayment | null>(null);

  const extendTrial = async (driverId: string, days = 3) => {
    try {
      const res = await fetch("/api/subscriptions", {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ driver_id: driverId, extend_trial_days: days }),
      });
      if (!res.ok) throw new Error();
      toast("success", `Trial extended by +${days} days`);
      loadAll();
    } catch {
      toast("error", "Failed to extend trial");
    }
  };

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const [pRes, sRes, plRes] = await Promise.all([
        fetch(`/api/subscription-payments?status=${payFilter}`),
        fetch("/api/subscriptions"),
        fetch("/api/plans"),
      ]);
      const [pJson, sJson, plJson] = await Promise.all([
        pRes.json(),
        sRes.json(),
        plRes.json(),
      ]);
      setPayments(pJson.payments ?? []);
      setSubs(sJson.subscriptions ?? []);
      setPlans(plJson.plans ?? []);
    } catch {
      toast("error", "Failed to load subscription data");
    } finally {
      setLoading(false);
    }
  }, [payFilter, toast]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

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
        action === "approve" ? "Payment approved & subscription extended" : "Payment rejected"
      );
      loadAll();
    } catch {
      toast("error", "Action failed");
    } finally {
      setActingId(null);
    }
  };

  const handleSaveSub = async () => {
    if (!editSub) return;
    try {
      const res = await fetch("/api/subscriptions", {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          driver_id: editSub.driver_id,
          plan_code: editSub.plan_code,
          trial_ends_at: editSub.trial_ends_at
            ? new Date(editSub.trial_ends_at).toISOString()
            : null,
          paid_until: editSub.paid_until
            ? new Date(editSub.paid_until).toISOString()
            : null,
          is_blocked: editSub.is_blocked,
        }),
      });
      if (!res.ok) throw new Error();
      toast("success", "Subscription updated");
      setEditSub(null);
      loadAll();
    } catch {
      toast("error", "Failed to update subscription");
    }
  };

  const openPlanEditor = (plan: Plan) => {
    setEditPlan({ ...plan });
    setFeaturesText(Array.isArray(plan.features) ? plan.features.join("\n") : "");
  };

  const handleSavePlan = async () => {
    if (!editPlan) return;
    try {
      const res = await fetch("/api/plans", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          ...editPlan,
          features: featuresText
            .split("\n")
            .map((s) => s.trim())
            .filter(Boolean),
        }),
      });
      const json = await res.json();
      if (!res.ok) throw new Error(json.error || "Failed");
      toast("success", "Plan saved");
      setEditPlan(null);
      loadAll();
    } catch (e) {
      toast("error", (e as Error).message || "Failed to save plan");
    }
  };

  const handleDeletePlan = async () => {
    if (!deletePlanCode) return;
    try {
      const res = await fetch(`/api/plans?code=${encodeURIComponent(deletePlanCode)}`, {
        method: "DELETE",
      });
      if (!res.ok) throw new Error();
      toast("success", "Plan deleted");
      setDeletePlanCode(null);
      loadAll();
    } catch {
      toast("error", "Failed to delete plan");
    }
  };

  const pendingCount = payments.filter((p) => p.status === "pending").length;

  return (
    <div className="space-y-5">
      <PageHeader
        title="Subscriptions & Plans"
        description="Approve UTR payments, extend driver subscriptions, and configure pricing plans."
        actions={
          <>
            <button onClick={loadAll} className="btn-cyan">
              <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} />
              Refresh
            </button>
            <button
              onClick={() => openPlanEditor(emptyPlan)}
              className="btn-green"
            >
              <Plus className="h-4 w-4" />
              New Plan
            </button>
          </>
        }
      />

      {/* Tabs */}
      <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-3 dark:border-slate-800">
        {[
          { key: "payments", label: `UTR Payments${pendingCount > 0 ? ` (${pendingCount})` : ""}` },
          { key: "subscriptions", label: `Driver Subscriptions (${subs.length})` },
          { key: "plans", label: `Pricing Plans (${plans.length})` },
        ].map((t) => (
          <button
            key={t.key}
            onClick={() => setTab(t.key as typeof tab)}
            className={`rounded-xl px-4 py-2 text-sm font-medium transition ${
              tab === t.key
                ? "bg-brand-600 text-white shadow-sm"
                : "text-slate-600 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800"
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* TAB 1: Payments */}
      {tab === "payments" && (
        <div className="space-y-4">
          <div className="flex flex-wrap gap-1.5">
            {["all", "pending", "approved", "rejected"].map((s) => (
              <button
                key={s}
                onClick={() => setPayFilter(s)}
                className={`rounded-lg px-3 py-1.5 text-xs font-semibold capitalize transition ${
                  payFilter === s
                    ? "bg-slate-900 text-white dark:bg-white dark:text-slate-900"
                    : "bg-slate-100 text-slate-600 hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-300"
                }`}
              >
                {s}
              </button>
            ))}
          </div>

          <div className="card overflow-hidden">
            {loading ? (
              <TableSkeleton />
            ) : payments.length === 0 ? (
              <div className="p-6">
                <EmptyState
                  icon={<CreditCard className="h-6 w-6" />}
                  title="No subscription payments found"
                  description="Submitted UTR payment proofs from drivers will appear here."
                />
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full">
                  <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                    <tr>
                      <th className="table-th">Driver</th>
                      <th className="table-th">Plan & Duration</th>
                      <th className="table-th">Amount</th>
                      <th className="table-th">UTR Reference</th>
                      <th className="table-th">Status</th>
                      <th className="table-th">Submitted</th>
                      <th className="table-th text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                    {payments.map((p) => (
                      <tr key={p.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/30">
                        <td className="table-td">
                          <p className="font-semibold text-slate-900 dark:text-white">
                            {p.driver_name}
                          </p>
                          <p className="text-xs text-slate-500">{p.driver_phone || p.vehicle_no || "—"}</p>
                        </td>
                        <td className="table-td">
                          <Badge variant="brand">{p.plan_name || p.plan_code}</Badge>
                          <span className="ml-2 text-xs text-slate-500">
                            {p.plan_months} month{p.plan_months > 1 ? "s" : ""}
                          </span>
                        </td>
                        <td className="table-td font-bold text-slate-900 dark:text-white">
                          {formatINR(p.amount_paise)}
                        </td>
                        <td className="table-td font-mono text-xs">
                          <div>{p.utr}</div>
                          {p.receipt_url && (
                            <button
                              onClick={() => setReceiptPreview(p)}
                              className="mt-1 inline-flex items-center gap-1 rounded-md bg-cyan-50 px-2 py-0.5 text-[10px] font-bold text-cyan-700 hover:bg-cyan-100 dark:bg-cyan-950/60 dark:text-cyan-300"
                            >
                              <FileImage className="h-3 w-3" /> Receipt
                            </button>
                          )}
                        </td>
                        <td className="table-td">
                          <Badge
                            variant={
                              p.status === "approved"
                                ? "success"
                                : p.status === "rejected"
                                  ? "danger"
                                  : "warning"
                            }
                          >
                            {p.status}
                          </Badge>
                        </td>
                        <td className="table-td text-xs text-slate-500">
                          {formatDateTime(p.submitted_at)}
                        </td>
                        <td className="table-td">
                          <div className="flex justify-end gap-1.5">
                            {p.status !== "approved" && (
                              <button
                                onClick={() => handleReview(p.id, "approve")}
                                disabled={actingId === p.id}
                                className="btn-success px-3 py-1.5 text-xs"
                              >
                                <Check className="h-3.5 w-3.5" />
                                Approve
                              </button>
                            )}
                            {p.status === "pending" && (
                              <button
                                onClick={() => handleReview(p.id, "reject")}
                                disabled={actingId === p.id}
                                className="btn-secondary px-2.5 py-1.5 text-xs text-rose-600"
                              >
                                <X className="h-3.5 w-3.5" />
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}

      {/* TAB 2: Subscriptions */}
      {tab === "subscriptions" && (
        <div className="card overflow-hidden">
          {loading ? (
            <TableSkeleton />
          ) : subs.length === 0 ? (
            <div className="p-6">
              <EmptyState title="No subscription records found" />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                  <tr>
                    <th className="table-th">Driver</th>
                    <th className="table-th">Plan</th>
                    <th className="table-th">State</th>
                    <th className="table-th">Trial Ends</th>
                    <th className="table-th">Paid Until</th>
                    <th className="table-th text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {subs.map((s) => {
                    const state = subscriptionState(s);
                    return (
                      <tr key={s.driver_id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/30">
                        <td className="table-td">
                          <p className="font-semibold text-slate-900 dark:text-white">
                            {s.driver_name}
                          </p>
                          <p className="text-xs text-slate-500">{s.driver_phone || s.vehicle_no || "—"}</p>
                        </td>
                        <td className="table-td">
                          <Badge variant="brand">{s.plan_name || s.plan_code}</Badge>
                        </td>
                        <td className="table-td">
                          <Badge
                            variant={
                              state === "active"
                                ? "success"
                                : state === "trial"
                                  ? "info"
                                  : state === "blocked"
                                    ? "danger"
                                    : "warning"
                            }
                          >
                            {state}
                          </Badge>
                        </td>
                        <td className="table-td text-xs">{formatDate(s.trial_ends_at)}</td>
                        <td className="table-td text-xs font-medium">
                          {s.paid_until ? formatDate(s.paid_until) : "—"}
                        </td>
                        <td className="table-td text-right">
                          <div className="flex justify-end gap-1.5">
                            <button
                              onClick={() => extendTrial(s.driver_id, 3)}
                              className="btn-cyan px-2.5 py-1.5 text-xs"
                              title="Extend trial by 3 days"
                            >
                              <CalendarPlus className="h-3.5 w-3.5" />
                              +3d
                            </button>
                            <button
                              onClick={() => setEditSub({ ...s })}
                              className="btn-blue px-3 py-1.5 text-xs"
                            >
                              <Edit3 className="h-3.5 w-3.5" />
                              Manage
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
      )}

      {/* TAB 3: Plans */}
      {tab === "plans" && (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 xl:grid-cols-3">
          {plans.map((plan) => (
            <div
              key={plan.code}
              className="card flex flex-col justify-between p-6 transition hover:border-brand-300 dark:hover:border-brand-700"
            >
              <div>
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <div className="flex items-center gap-2">
                      <h3 className="text-lg font-bold text-slate-900 dark:text-white">
                        {plan.name}
                      </h3>
                      {plan.badge && (
                        <Badge variant="brand">
                          <Sparkles className="h-3 w-3" />
                          {plan.badge}
                        </Badge>
                      )}
                    </div>
                    <p className="mt-0.5 font-mono text-xs text-slate-400">
                      {plan.code}
                    </p>
                  </div>
                  <Badge variant={plan.is_active ? "success" : "neutral"}>
                    {plan.is_active ? "Active" : "Hidden"}
                  </Badge>
                </div>

                <div className="mt-4 flex items-baseline gap-1">
                  <span className="text-3xl font-extrabold text-slate-900 dark:text-white">
                    {formatINR(plan.price_paise)}
                  </span>
                  <span className="text-xs text-slate-500">
                    / {plan.duration_days} days
                  </span>
                </div>

                <p className="mt-2 text-xs text-slate-500 dark:text-slate-400">
                  {plan.description || "No description provided."}
                </p>

                <div className="mt-4 flex flex-wrap gap-1.5">
                  {plan.max_students > 0 ? (
                    <Badge variant="warning">Max {plan.max_students} students</Badge>
                  ) : (
                    <Badge variant="info">Unlimited students</Badge>
                  )}
                  {plan.allow_ai && <Badge variant="neutral">AI</Badge>}
                  {plan.allow_route_map && <Badge variant="neutral">Route Map</Badge>}
                  {plan.allow_reports && <Badge variant="neutral">Reports</Badge>}
                  {plan.allow_qr_share && <Badge variant="neutral">QR Share</Badge>}
                  {plan.allow_cloud_sync && <Badge variant="neutral">Cloud Sync</Badge>}
                  {plan.allow_backup && <Badge variant="neutral">Backup</Badge>}
                </div>
              </div>

              <div className="mt-6 flex items-center gap-2 border-t border-zinc-100 pt-4 dark:border-zinc-800">
                <button
                  onClick={() => openPlanEditor(plan)}
                  className="btn-blue flex-1 py-1.5 text-xs"
                >
                  <Edit3 className="h-3.5 w-3.5" />
                  Edit Plan
                </button>
                <button
                  onClick={() => setDeletePlanCode(plan.code)}
                  className="btn-red p-2"
                  title="Delete plan"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Edit Subscription Modal */}
      <Modal
        open={Boolean(editSub)}
        onClose={() => setEditSub(null)}
        title="Manage Driver Subscription"
        subtitle={editSub?.driver_name}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setEditSub(null)}>
              Cancel
            </button>
            <button className="btn-primary" onClick={handleSaveSub}>
              Save Subscription
            </button>
          </>
        }
      >
        {editSub && (
          <div className="space-y-4">
            <div>
              <label className="label">Plan Code</label>
              <select
                className="input"
                value={editSub.plan_code}
                onChange={(e) =>
                  setEditSub({ ...editSub, plan_code: e.target.value })
                }
              >
                {plans.length === 0 && <option value="premium">premium</option>}
                {plans.map((p) => (
                  <option key={p.code} value={p.code}>
                    {p.name} ({p.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className="label">Trial Ends At</label>
                <input
                  type="date"
                  className="input"
                  value={toInputDate(editSub.trial_ends_at)}
                  onChange={(e) =>
                    setEditSub({ ...editSub, trial_ends_at: e.target.value })
                  }
                />
              </div>
              <div>
                <label className="label">Paid Until</label>
                <input
                  type="date"
                  className="input"
                  value={toInputDate(editSub.paid_until)}
                  onChange={(e) =>
                    setEditSub({ ...editSub, paid_until: e.target.value })
                  }
                />
              </div>
            </div>
            <label className="flex cursor-pointer items-center justify-between rounded-xl border border-slate-200 p-3.5 dark:border-slate-700">
              <div className="flex items-center gap-2.5">
                {editSub.is_blocked ? (
                  <ShieldBan className="h-5 w-5 text-rose-500" />
                ) : (
                  <ShieldCheck className="h-5 w-5 text-emerald-500" />
                )}
                <div>
                  <p className="text-sm font-semibold">Block Driver Access</p>
                  <p className="text-xs text-slate-500">
                    Temporarily suspend app access for this driver
                  </p>
                </div>
              </div>
              <input
                type="checkbox"
                className="h-4 w-4 rounded accent-rose-600"
                checked={editSub.is_blocked}
                onChange={(e) =>
                  setEditSub({ ...editSub, is_blocked: e.target.checked })
                }
              />
            </label>
          </div>
        )}
      </Modal>

      {/* Edit / Create Plan Modal */}
      <Modal
        open={Boolean(editPlan)}
        onClose={() => setEditPlan(null)}
        title={editPlan?.code ? `Edit Plan: ${editPlan.code}` : "Create Subscription Plan"}
        size="lg"
        footer={
          <>
            <button className="btn-secondary" onClick={() => setEditPlan(null)}>
              Cancel
            </button>
            <button className="btn-primary" onClick={handleSavePlan}>
              Save Plan
            </button>
          </>
        }
      >
        {editPlan && (
          <div className="space-y-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className="label">Plan Code</label>
                <input
                  className="input font-mono"
                  placeholder="e.g. pro_monthly"
                  value={editPlan.code}
                  onChange={(e) =>
                    setEditPlan({ ...editPlan, code: e.target.value })
                  }
                />
              </div>
              <div>
                <label className="label">Display Name</label>
                <input
                  className="input"
                  placeholder="e.g. Pro Monthly"
                  value={editPlan.name}
                  onChange={(e) =>
                    setEditPlan({ ...editPlan, name: e.target.value })
                  }
                />
              </div>
              <div>
                <label className="label">Price (₹ INR)</label>
                <input
                  type="number"
                  className="input"
                  value={editPlan.price_paise / 100}
                  onChange={(e) =>
                    setEditPlan({
                      ...editPlan,
                      price_paise: Math.round(Number(e.target.value || 0) * 100),
                    })
                  }
                />
              </div>
              <div>
                <label className="label">Duration (Days)</label>
                <input
                  type="number"
                  className="input"
                  value={editPlan.duration_days}
                  onChange={(e) =>
                    setEditPlan({
                      ...editPlan,
                      duration_days: Number(e.target.value || 30),
                    })
                  }
                />
              </div>
              <div>
                <label className="label">Badge (optional)</label>
                <input
                  className="input"
                  placeholder="Popular / Best Value"
                  value={editPlan.badge}
                  onChange={(e) =>
                    setEditPlan({ ...editPlan, badge: e.target.value })
                  }
                />
              </div>
              <div>
                <label className="label">Max Students (0 = Unlimited)</label>
                <input
                  type="number"
                  className="input"
                  value={editPlan.max_students}
                  onChange={(e) =>
                    setEditPlan({
                      ...editPlan,
                      max_students: Number(e.target.value || 0),
                    })
                  }
                />
              </div>
            </div>

            <div>
              <label className="label">Description</label>
              <input
                className="input"
                value={editPlan.description}
                onChange={(e) =>
                  setEditPlan({ ...editPlan, description: e.target.value })
                }
              />
            </div>

            <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
              {(
                [
                  ["allow_ai", "AI Assistant"],
                  ["allow_route_map", "Route Map"],
                  ["allow_reports", "Reports"],
                  ["allow_qr_share", "QR Share"],
                  ["allow_cloud_sync", "Cloud Sync"],
                  ["allow_backup", "Backup"],
                  ["is_active", "Plan Active"],
                ] as [keyof Plan, string][]
              ).map(([key, label]) => (
                <label
                  key={key}
                  className="flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 px-3 py-2 text-xs font-medium dark:border-slate-700"
                >
                  <input
                    type="checkbox"
                    className="h-4 w-4 accent-brand-600"
                    checked={Boolean(editPlan[key])}
                    onChange={(e) =>
                      setEditPlan({ ...editPlan, [key]: e.target.checked })
                    }
                  />
                  {label}
                </label>
              ))}
            </div>

            <div>
              <label className="label">Feature Bullets (one per line)</label>
              <textarea
                rows={4}
                className="input"
                value={featuresText}
                onChange={(e) => setFeaturesText(e.target.value)}
                placeholder={"Unlimited students\nPriority WhatsApp support"}
              />
            </div>
          </div>
        )}
      </Modal>

      <ConfirmDialog
        open={Boolean(deletePlanCode)}
        title="Delete Pricing Plan"
        message={`Are you sure you want to permanently delete the plan "${deletePlanCode}"?`}
        onConfirm={handleDeletePlan}
        onClose={() => setDeletePlanCode(null)}
      />

      <Modal
        open={Boolean(receiptPreview)}
        onClose={() => setReceiptPreview(null)}
        title="Payment Receipt"
        subtitle={receiptPreview ? `UTR: ${receiptPreview.utr} · ${receiptPreview.driver_name}` : ""}
        variant="center"
        size="md"
      >
        {receiptPreview && (
          <div className="space-y-3">
            <p className="rounded-xl bg-zinc-100 px-3 py-2 font-mono text-xs break-all dark:bg-zinc-900">
              {receiptPreview.receipt_url}
            </p>
            {receiptPreview.receipt_url?.startsWith("http") ? (
              <img
                src={receiptPreview.receipt_url}
                alt="Payment receipt"
                className="max-h-96 w-full rounded-xl border border-zinc-200 object-contain dark:border-zinc-700"
              />
            ) : (
              <p className="text-xs text-zinc-500">
                Stored in private Supabase Storage bucket{" "}
                <code className="font-mono font-bold">payment-receipts</code>. Use Supabase Storage dashboard to view or download the signed file.
              </p>
            )}
          </div>
        )}
      </Modal>
    </div>
  );
}
