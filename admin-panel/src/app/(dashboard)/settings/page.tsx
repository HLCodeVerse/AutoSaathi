"use client";

import React, { useCallback, useEffect, useState } from "react";
import {
  Save,
  ShieldPlus,
  Trash2,
  ShieldCheck,
  Settings2,
  Landmark,
  Headphones,
  Megaphone,
  Wrench,
  Edit3,
  RefreshCw,
} from "lucide-react";
import { PageHeader } from "@/components/ui/PageHeader";
import { Badge } from "@/components/ui/Badge";
import { Modal } from "@/components/ui/Modal";
import { ActionOverlay, CardGridSkeleton, Spinner } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import { formatDateTime } from "@/lib/utils";

interface PlanConfig {
  monthly_price_paise: number;
  trial_days: number;
  grace_days: number;
  owner_upi_id: string;
  owner_name: string;
  owner_email: string;
  owner_phone: string;
  support_whatsapp: string;
  support_hours: string;
  payment_instructions: string;
  upi_qr_note: string;
  gst_percent: number;
  bank_account_name: string;
  bank_account_no: string;
  bank_ifsc: string;
  announcement_text: string;
  announcement_active: boolean;
  min_app_version_code: number;
  maintenance_mode: boolean;
  maintenance_message: string;
  privacy_policy_url: string;
  terms_url: string;
  referral_bonus_days: number;
  payment_api_url: string;
}

interface AdminRow {
  user_id: string;
  email: string | null;
  full_name: string;
  phone: string;
  role: "owner" | "super_admin" | "support" | "finance";
  is_active: boolean;
  notes: string;
  last_login_at: string | null;
  created_at: string;
}

const initialConfig: PlanConfig = {
  monthly_price_paise: 9900,
  trial_days: 3,
  grace_days: 3,
  owner_upi_id: "",
  owner_name: "AutoSaathi",
  owner_email: "",
  owner_phone: "",
  support_whatsapp: "",
  support_hours: "",
  payment_instructions: "",
  upi_qr_note: "AutoSaathi Subscription",
  gst_percent: 0,
  bank_account_name: "",
  bank_account_no: "",
  bank_ifsc: "",
  announcement_text: "",
  announcement_active: false,
  min_app_version_code: 1,
  maintenance_mode: false,
  maintenance_message:
    "AutoSaathi is under brief maintenance. Please try again shortly.",
  privacy_policy_url: "",
  terms_url: "",
  referral_bonus_days: 0,
  payment_api_url: "",
};

export default function SettingsPage() {
  const { toast } = useToast();
  const [tab, setTab] = useState<"billing" | "support" | "app" | "admins">("billing");
  const [config, setConfig] = useState<PlanConfig>(initialConfig);
  const [admins, setAdmins] = useState<AdminRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [adminDrawer, setAdminDrawer] = useState<{
    isNew: boolean;
    identifier: string;
    user_id: string;
    full_name: string;
    phone: string;
    role: AdminRow["role"];
    is_active: boolean;
    notes: string;
  } | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [cRes, aRes] = await Promise.all([
        fetch("/api/plan-config", { cache: "no-store" }),
        fetch("/api/admins", { cache: "no-store" }),
      ]);
      const [cJson, aJson] = await Promise.all([cRes.json(), aRes.json()]);
      if (cJson.config) setConfig({ ...initialConfig, ...cJson.config });
      setAdmins(aJson.admins ?? []);
    } catch {
      toast("error", "Failed to load settings");
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    load();
  }, [load]);

  const saveConfig = async (e?: React.FormEvent) => {
    e?.preventDefault();
    setSaving(true);
    try {
      const res = await fetch("/api/plan-config", {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(config),
      });
      const json = await res.json();
      if (!res.ok) throw new Error(json.error || "Failed to save");
      if (json.config) setConfig({ ...initialConfig, ...json.config });
      toast("success", "Platform settings saved", `UPI ID: ${json.config?.owner_upi_id || "—"}`);
    } catch {
      toast("error", "Failed to save settings");
    } finally {
      setSaving(false);
    }
  };

  const saveAdmin = async () => {
    if (!adminDrawer) return;
    const isEmail = adminDrawer.identifier.includes("@");
    const method = adminDrawer.isNew ? "POST" : "PATCH";
    const payload = adminDrawer.isNew
      ? {
          ...(isEmail
            ? { email: adminDrawer.identifier.trim() }
            : { user_id: adminDrawer.identifier.trim() }),
          full_name: adminDrawer.full_name,
          phone: adminDrawer.phone,
          role: adminDrawer.role,
          is_active: adminDrawer.is_active,
          notes: adminDrawer.notes,
        }
      : {
          user_id: adminDrawer.user_id,
          full_name: adminDrawer.full_name,
          phone: adminDrawer.phone,
          role: adminDrawer.role,
          is_active: adminDrawer.is_active,
          notes: adminDrawer.notes,
        };

    const res = await fetch("/api/admins", {
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    const json = await res.json();
    if (res.ok) {
      toast("success", adminDrawer.isNew ? "Admin added" : "Admin updated");
      setAdminDrawer(null);
      load();
    } else {
      toast("error", json.error || "Could not save admin");
    }
  };

  const removeAdmin = async (userId: string) => {
    await fetch(`/api/admins?user_id=${userId}`, { method: "DELETE" });
    toast("success", "Admin removed");
    load();
  };

  return (
    <div className="space-y-6">
      <ActionOverlay show={saving} label="Saving settings to Supabase..." />
      <PageHeader
        title="Platform Settings"
        description="Full control over billing, UPI, bank details, support contacts, app announcements, maintenance mode & admin roles."
        actions={
          <>
            <button onClick={load} className="btn-cyan text-xs">
              <RefreshCw className="h-3.5 w-3.5" /> Refresh
            </button>
            {tab !== "admins" ? (
              <button
                onClick={() => saveConfig()}
                disabled={saving || loading}
                className="btn-green text-xs"
              >
                {saving ? <Spinner size="xs" /> : <Save className="h-3.5 w-3.5" />}
                {saving ? "Saving..." : "Save All Settings"}
              </button>
            ) : (
              <button
                onClick={() =>
                  setAdminDrawer({
                    isNew: true,
                    identifier: "",
                    user_id: "",
                    full_name: "Owner",
                    phone: "",
                    role: "owner",
                    is_active: true,
                    notes: "",
                  })
                }
                className="btn-green text-xs"
              >
                <ShieldPlus className="h-3.5 w-3.5" />
                Add Admin
              </button>
            )}
          </>
        }
      />

      {/* Tabs */}
      <div className="flex flex-wrap gap-2 border-b border-zinc-200 pb-3 dark:border-zinc-800">
        {[
          { key: "billing", label: "Billing, UPI & Bank", icon: Landmark },
          { key: "support", label: "Support & Policies", icon: Headphones },
          { key: "app", label: "Announcements & App", icon: Megaphone },
          { key: "admins", label: `Admins & Roles (${admins.length})`, icon: ShieldCheck },
        ].map((t) => {
          const Icon = t.icon;
          return (
            <button
              key={t.key}
              onClick={() => setTab(t.key as typeof tab)}
              className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-xs font-bold transition ${
                tab === t.key
                  ? "bg-zinc-950 text-yellow-400 dark:bg-yellow-400 dark:text-zinc-950"
                  : "bg-white text-zinc-600 hover:bg-zinc-100 dark:bg-zinc-900 dark:text-zinc-400"
              }`}
            >
              <Icon className="h-3.5 w-3.5" />
              {t.label}
            </button>
          );
        })}
      </div>

      {/* TAB 1: Billing, UPI & Bank */}
      {loading && <CardGridSkeleton count={2} />}
      {!loading && tab === "billing" && (
        <div className="grid grid-cols-1 gap-6 xl:grid-cols-2">
          <div className="card space-y-4 p-6">
            <h2 className="flex items-center gap-2 text-base font-bold">
              <Settings2 className="h-4 w-4 text-orange-500" />
              Subscription & UPI
            </h2>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className="label">Owner Display Name</label>
                <input className="input" value={config.owner_name} onChange={(e) => setConfig({ ...config, owner_name: e.target.value })} />
              </div>
              <div>
                <label className="label">Owner UPI ID</label>
                <input className="input font-mono" placeholder="name@upi" value={config.owner_upi_id} onChange={(e) => setConfig({ ...config, owner_upi_id: e.target.value })} />
              </div>
              <div>
                <label className="label">UPI QR Note</label>
                <input className="input" value={config.upi_qr_note} onChange={(e) => setConfig({ ...config, upi_qr_note: e.target.value })} />
              </div>
              <div>
                <label className="label">Default Monthly Price (₹)</label>
                <input type="number" className="input" value={config.monthly_price_paise / 100} onChange={(e) => setConfig({ ...config, monthly_price_paise: Math.round(Number(e.target.value || 0) * 100) })} />
              </div>
              <div>
                <label className="label">Trial Days</label>
                <input type="number" className="input" value={config.trial_days} onChange={(e) => setConfig({ ...config, trial_days: Number(e.target.value || 0) })} />
              </div>
              <div>
                <label className="label">Grace Days</label>
                <input type="number" className="input" value={config.grace_days} onChange={(e) => setConfig({ ...config, grace_days: Number(e.target.value || 0) })} />
              </div>
              <div>
                <label className="label">GST Percent (%)</label>
                <input type="number" step="0.01" className="input" value={config.gst_percent} onChange={(e) => setConfig({ ...config, gst_percent: Number(e.target.value || 0) })} />
              </div>
              <div>
                <label className="label">Referral Bonus (Days)</label>
                <input type="number" className="input" value={config.referral_bonus_days} onChange={(e) => setConfig({ ...config, referral_bonus_days: Number(e.target.value || 0) })} />
              </div>
            </div>
            <div>
              <label className="label">Payment Instructions (Shown in App)</label>
              <textarea rows={3} className="input" placeholder="Pay exact plan amount and upload a clear UTR screenshot." value={config.payment_instructions} onChange={(e) => setConfig({ ...config, payment_instructions: e.target.value })} />
            </div>
            <div>
              <div className="flex items-center justify-between gap-2">
                <label className="label">Razorpay Payment Server URL (Synced to App)</label>
                <button
                  type="button"
                  onClick={() =>
                    setConfig({
                      ...config,
                      payment_api_url:
                        typeof window !== "undefined" ? window.location.origin : "",
                    })
                  }
                  className="text-[11px] font-bold text-orange-600 hover:underline dark:text-yellow-400"
                >
                  Use This Site URL
                </button>
              </div>
              <input
                className="input font-mono"
                placeholder="https://your-admin-panel.vercel.app"
                value={config.payment_api_url}
                onChange={(e) => setConfig({ ...config, payment_api_url: e.target.value })}
              />
              <p className="mt-1 text-[11px] text-zinc-500">
                Public HTTPS URL of this Vercel panel. Every installed driver APK syncs this automatically — no rebuild needed.
              </p>
            </div>
          </div>

          <div className="card space-y-4 p-6">
            <h2 className="flex items-center gap-2 text-base font-bold">
              <Landmark className="h-4 w-4 text-orange-500" />
              Bank Account Details (Optional)
            </h2>
            <div className="space-y-4">
              <div>
                <label className="label">Account Holder Name</label>
                <input className="input" value={config.bank_account_name} onChange={(e) => setConfig({ ...config, bank_account_name: e.target.value })} />
              </div>
              <div>
                <label className="label">Account Number</label>
                <input className="input font-mono" value={config.bank_account_no} onChange={(e) => setConfig({ ...config, bank_account_no: e.target.value })} />
              </div>
              <div>
                <label className="label">IFSC Code</label>
                <input className="input font-mono uppercase" placeholder="SBIN0001234" value={config.bank_ifsc} onChange={(e) => setConfig({ ...config, bank_ifsc: e.target.value })} />
              </div>
            </div>
          </div>
        </div>
      )}

      {/* TAB 2: Support & Policies */}
      {!loading && tab === "support" && (
        <div className="card space-y-5 p-6">
          <h2 className="flex items-center gap-2 text-base font-bold">
            <Headphones className="h-4 w-4 text-orange-500" />
            Owner Contact, Support & Legal URLs
          </h2>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="label">Owner Email</label>
              <input type="email" className="input" value={config.owner_email} onChange={(e) => setConfig({ ...config, owner_email: e.target.value })} />
            </div>
            <div>
              <label className="label">Owner Phone</label>
              <input className="input" placeholder="+919876543210" value={config.owner_phone} onChange={(e) => setConfig({ ...config, owner_phone: e.target.value })} />
            </div>
            <div>
              <label className="label">Support WhatsApp Number</label>
              <input className="input" placeholder="919876543210" value={config.support_whatsapp} onChange={(e) => setConfig({ ...config, support_whatsapp: e.target.value })} />
            </div>
            <div>
              <label className="label">Support Hours</label>
              <input className="input" placeholder="9 AM – 8 PM IST" value={config.support_hours} onChange={(e) => setConfig({ ...config, support_hours: e.target.value })} />
            </div>
            <div>
              <label className="label">Privacy Policy URL</label>
              <input className="input" placeholder="https://..." value={config.privacy_policy_url} onChange={(e) => setConfig({ ...config, privacy_policy_url: e.target.value })} />
            </div>
            <div>
              <label className="label">Terms of Service URL</label>
              <input className="input" placeholder="https://..." value={config.terms_url} onChange={(e) => setConfig({ ...config, terms_url: e.target.value })} />
            </div>
          </div>
        </div>
      )}

      {/* TAB 3: Announcements & Maintenance */}
      {!loading && tab === "app" && (
        <div className="grid grid-cols-1 gap-6 xl:grid-cols-2">
          <div className="card space-y-4 p-6">
            <h2 className="flex items-center gap-2 text-base font-bold">
              <Megaphone className="h-4 w-4 text-orange-500" />
              In-App Announcement Banner
            </h2>
            <label className="flex cursor-pointer items-center justify-between rounded-xl border border-zinc-200 p-3.5 dark:border-zinc-700">
              <div>
                <p className="text-sm font-bold">Show Banner to Drivers</p>
                <p className="text-xs text-zinc-500">Displays live notice on the Android app</p>
              </div>
              <input
                type="checkbox"
                className="h-4 w-4 accent-orange-500"
                checked={config.announcement_active}
                onChange={(e) => setConfig({ ...config, announcement_active: e.target.checked })}
              />
            </label>
            <div>
              <label className="label">Announcement Text</label>
              <textarea rows={3} className="input" placeholder="New update available with live GPS tracking!" value={config.announcement_text} onChange={(e) => setConfig({ ...config, announcement_text: e.target.value })} />
            </div>
          </div>

          <div className="card space-y-4 p-6">
            <h2 className="flex items-center gap-2 text-base font-bold">
              <Wrench className="h-4 w-4 text-red-500" />
              Maintenance Mode & App Version
            </h2>
            <label className="flex cursor-pointer items-center justify-between rounded-xl border border-red-200 bg-red-50/50 p-3.5 dark:border-red-900/50 dark:bg-red-950/20">
              <div>
                <p className="text-sm font-bold text-red-700 dark:text-red-400">Enable Maintenance Mode</p>
                <p className="text-xs text-red-600/80 dark:text-red-400/70">Shows maintenance notice to all drivers</p>
              </div>
              <input
                type="checkbox"
                className="h-4 w-4 accent-red-600"
                checked={config.maintenance_mode}
                onChange={(e) => setConfig({ ...config, maintenance_mode: e.target.checked })}
              />
            </label>
            <div>
              <label className="label">Maintenance Message</label>
              <textarea rows={2} className="input" value={config.maintenance_message} onChange={(e) => setConfig({ ...config, maintenance_message: e.target.value })} />
            </div>
            <div>
              <label className="label">Minimum App Version Code</label>
              <input type="number" min={1} className="input font-mono" value={config.min_app_version_code} onChange={(e) => setConfig({ ...config, min_app_version_code: Math.max(1, Number(e.target.value || 1)) })} />
            </div>
          </div>
        </div>
      )}

      {/* TAB 4: Admins & Roles */}
      {!loading && tab === "admins" && (
        <div className="card overflow-hidden">
          {admins.length === 0 ? (
            <div className="p-10 text-center text-sm text-zinc-400">
              No admins registered in autosaathi.admins yet. Click <strong>Add Admin</strong> to register your first owner.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-zinc-50 dark:bg-zinc-900">
                  <tr>
                    <th className="table-th">Admin</th>
                    <th className="table-th">Role</th>
                    <th className="table-th">Phone</th>
                    <th className="table-th">Status</th>
                    <th className="table-th">Last Login</th>
                    <th className="table-th text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-zinc-100 dark:divide-zinc-800">
                  {admins.map((a) => (
                    <tr key={a.user_id}>
                      <td className="table-td">
                        <p className="font-bold text-zinc-950 dark:text-white">
                          {a.full_name || "Admin User"}
                        </p>
                        <p className="font-mono text-xs text-zinc-500">
                          {a.email || a.user_id}
                        </p>
                      </td>
                      <td className="table-td">
                        <Badge variant={a.role === "owner" ? "warning" : "info"}>
                          {a.role}
                        </Badge>
                      </td>
                      <td className="table-td text-xs">{a.phone || "—"}</td>
                      <td className="table-td">
                        <Badge variant={a.is_active ? "success" : "danger"}>
                          {a.is_active ? "Active" : "Disabled"}
                        </Badge>
                      </td>
                      <td className="table-td text-xs text-zinc-500">
                        {a.last_login_at ? formatDateTime(a.last_login_at) : "Never"}
                      </td>
                      <td className="table-td">
                        <div className="flex justify-end gap-1">
                          <button
                            onClick={() =>
                              setAdminDrawer({
                                isNew: false,
                                identifier: a.email || a.user_id,
                                user_id: a.user_id,
                                full_name: a.full_name || "Owner",
                                phone: a.phone || "",
                                role: a.role || "owner",
                                is_active: Boolean(a.is_active),
                                notes: a.notes || "",
                              })
                            }
                            className="btn-blue p-2"
                            title="Edit Admin"
                          >
                            <Edit3 className="h-3.5 w-3.5" />
                          </button>
                          <button
                            onClick={() => removeAdmin(a.user_id)}
                            className="btn-red p-2"
                            title="Remove Admin"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Admin Add/Edit Drawer */}
      <Modal
        open={Boolean(adminDrawer)}
        onClose={() => setAdminDrawer(null)}
        title={adminDrawer?.isNew ? "Add Administrator" : "Edit Administrator"}
        subtitle="Passwords stay securely bcrypt-hashed in Supabase Auth"
        footer={
          <>
            <button className="btn-secondary" onClick={() => setAdminDrawer(null)}>Cancel</button>
            <button className="btn-green" onClick={saveAdmin}>Save Admin</button>
          </>
        }
      >
        {adminDrawer && (
          <div className="space-y-4">
            {adminDrawer.isNew && (
              <div>
                <label className="label">Supabase User Email or UUID</label>
                <input
                  className="input"
                  placeholder="owner@yourdomain.com"
                  value={adminDrawer.identifier}
                  onChange={(e) => setAdminDrawer({ ...adminDrawer, identifier: e.target.value })}
                />
              </div>
            )}
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className="label">Full Name</label>
                <input className="input" value={adminDrawer.full_name} onChange={(e) => setAdminDrawer({ ...adminDrawer, full_name: e.target.value })} />
              </div>
              <div>
                <label className="label">Phone</label>
                <input className="input" value={adminDrawer.phone} onChange={(e) => setAdminDrawer({ ...adminDrawer, phone: e.target.value })} />
              </div>
            </div>
            <div>
              <label className="label">Role</label>
              <select
                className="input"
                value={adminDrawer.role}
                onChange={(e) => setAdminDrawer({ ...adminDrawer, role: e.target.value as AdminRow["role"] })}
              >
                <option value="owner">Owner</option>
                <option value="super_admin">Super Admin</option>
                <option value="finance">Finance</option>
                <option value="support">Support</option>
              </select>
            </div>
            <div>
              <label className="label">Notes</label>
              <textarea rows={2} className="input" value={adminDrawer.notes} onChange={(e) => setAdminDrawer({ ...adminDrawer, notes: e.target.value })} />
            </div>
            <label className="flex items-center gap-2 text-sm font-semibold">
              <input
                type="checkbox"
                className="h-4 w-4 accent-emerald-600"
                checked={adminDrawer.is_active}
                onChange={(e) => setAdminDrawer({ ...adminDrawer, is_active: e.target.checked })}
              />
              Admin Account Active
            </label>
          </div>
        )}
      </Modal>
    </div>
  );
}
