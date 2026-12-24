"use client";

import React, { useCallback, useEffect, useState } from "react";
import { Plus, Trash2, RefreshCw, IndianRupee, Receipt, Fuel } from "lucide-react";
import { PageHeader } from "@/components/ui/PageHeader";
import { Badge } from "@/components/ui/Badge";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, TableSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import { formatINR, todayISO } from "@/lib/utils";

interface Invoice {
  id: string;
  student_name: string;
  driver_name: string;
  month: string;
  amount_paise: number;
  discount_paise: number;
  paid_paise: number;
  note: string;
}

interface Payment {
  id: string;
  student_name: string;
  driver_name: string;
  invoice_month: string;
  amount_paise: number;
  mode: "cash" | "UPI";
  paid_on: string;
  receipt_no: string;
  note: string;
}

interface Expense {
  id: string;
  driver_name: string;
  date: string;
  category: string;
  amount_paise: number;
  note: string;
}

export default function FinancePage() {
  const { toast } = useToast();
  const [tab, setTab] = useState<"invoices" | "payments" | "expenses">("invoices");
  const [summary, setSummary] = useState({
    invoicedPaise: 0,
    collectedPaise: 0,
    expensesPaise: 0,
    invoiceCount: 0,
    paymentCount: 0,
    expenseCount: 0,
  });
  const [invoices, setInvoices] = useState<Invoice[]>([]);
  const [payments, setPayments] = useState<Payment[]>([]);
  const [expenses, setExpenses] = useState<Expense[]>([]);
  const [drivers, setDrivers] = useState<{ id: string; name: string }[]>([]);
  const [loading, setLoading] = useState(true);
  const [expenseOpen, setExpenseOpen] = useState(false);
  const [expenseForm, setExpenseForm] = useState({
    driver_id: "",
    date: todayISO(),
    category: "fuel",
    amount: "500",
    note: "",
  });

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [sRes, iRes, pRes, eRes, dRes] = await Promise.all([
        fetch("/api/finance?resource=summary"),
        fetch("/api/finance?resource=invoices"),
        fetch("/api/finance?resource=payments"),
        fetch("/api/finance?resource=expenses"),
        fetch("/api/drivers"),
      ]);
      const [sJson, iJson, pJson, eJson, dJson] = await Promise.all([
        sRes.json(),
        iRes.json(),
        pRes.json(),
        eRes.json(),
        dRes.json(),
      ]);
      if (sJson.summary) setSummary(sJson.summary);
      setInvoices(iJson.invoices ?? []);
      setPayments(pJson.payments ?? []);
      setExpenses(eJson.expenses ?? []);
      setDrivers(dJson.drivers ?? []);
      if (!expenseForm.driver_id && dJson.drivers?.[0]?.id) {
        setExpenseForm((prev) => ({ ...prev, driver_id: dJson.drivers[0].id }));
      }
    } catch {
      toast("error", "Failed to load finance data");
    } finally {
      setLoading(false);
    }
  }, [toast, expenseForm.driver_id]);

  useEffect(() => {
    load();
  }, [load]);

  const saveExpense = async () => {
    const res = await fetch("/api/finance", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        resource: "expense",
        driver_id: expenseForm.driver_id,
        date: expenseForm.date,
        category: expenseForm.category,
        amount_paise: Math.round(Number(expenseForm.amount || 0) * 100),
        note: expenseForm.note,
      }),
    });
    if (res.ok) {
      toast("success", "Expense logged");
      setExpenseOpen(false);
      setExpenseForm({ ...expenseForm, note: "" });
      load();
    } else {
      toast("error", "Failed to add expense");
    }
  };

  const deleteRow = async (id: string, resource: "invoice" | "payment" | "expense") => {
    await fetch(`/api/finance?id=${id}&resource=${resource}`, { method: "DELETE" });
    toast("success", "Record deleted");
    load();
  };

  const netPaise = summary.collectedPaise - summary.expensesPaise;

  return (
    <div className="space-y-5">
      <PageHeader
        title="Finance & Ledger"
        description="Track student fee invoices, cash/UPI payment receipts, and vehicle operating expenses."
        actions={
          <>
            <button onClick={load} className="btn-secondary">
              <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} />
              Refresh
            </button>
            <button onClick={() => setExpenseOpen(true)} className="btn-primary">
              <Plus className="h-4 w-4" />
              Log Expense
            </button>
          </>
        }
      />

      {/* Summary Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="card p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase text-slate-400">
            Total Invoiced <Receipt className="h-4 w-4 text-brand-500" />
          </div>
          <p className="mt-2 text-2xl font-bold">{formatINR(summary.invoicedPaise)}</p>
          <p className="mt-0.5 text-xs text-slate-500">{summary.invoiceCount} invoices</p>
        </div>
        <div className="card p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase text-slate-400">
            Total Collected <IndianRupee className="h-4 w-4 text-emerald-500" />
          </div>
          <p className="mt-2 text-2xl font-bold text-emerald-600 dark:text-emerald-400">
            {formatINR(summary.collectedPaise)}
          </p>
          <p className="mt-0.5 text-xs text-slate-500">{summary.paymentCount} receipts</p>
        </div>
        <div className="card p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase text-slate-400">
            Total Expenses <Fuel className="h-4 w-4 text-rose-500" />
          </div>
          <p className="mt-2 text-2xl font-bold text-rose-600 dark:text-rose-400">
            {formatINR(summary.expensesPaise)}
          </p>
          <p className="mt-0.5 text-xs text-slate-500">{summary.expenseCount} entries</p>
        </div>
        <div className="card p-5">
          <div className="text-xs font-semibold uppercase text-slate-400">
            Net Balance
          </div>
          <p
            className={`mt-2 text-2xl font-bold ${
              netPaise >= 0 ? "text-slate-900 dark:text-white" : "text-rose-600"
            }`}
          >
            {formatINR(netPaise)}
          </p>
          <p className="mt-0.5 text-xs text-slate-500">Collected minus expenses</p>
        </div>
      </div>

      {/* Tabs */}
      <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-3 dark:border-slate-800">
        {[
          { key: "invoices", label: `Fee Invoices (${invoices.length})` },
          { key: "payments", label: `Payments (${payments.length})` },
          { key: "expenses", label: `Expenses (${expenses.length})` },
        ].map((t) => (
          <button
            key={t.key}
            onClick={() => setTab(t.key as typeof tab)}
            className={`rounded-xl px-4 py-2 text-sm font-medium ${
              tab === t.key
                ? "bg-brand-600 text-white"
                : "text-slate-600 hover:bg-slate-100 dark:text-slate-400"
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <TableSkeleton />
        ) : tab === "invoices" ? (
          invoices.length === 0 ? (
            <div className="p-6"><EmptyState title="No invoices found" /></div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                  <tr>
                    <th className="table-th">Month</th>
                    <th className="table-th">Student / Driver</th>
                    <th className="table-th">Net Amount</th>
                    <th className="table-th">Paid</th>
                    <th className="table-th">Status</th>
                    <th className="table-th text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {invoices.map((inv) => {
                    const net = Math.max(0, inv.amount_paise - inv.discount_paise);
                    const isPaid = inv.paid_paise >= net && net > 0;
                    const isPartial = inv.paid_paise > 0 && inv.paid_paise < net;
                    return (
                      <tr key={inv.id}>
                        <td className="table-td font-mono text-xs">{inv.month}</td>
                        <td className="table-td">
                          <p className="font-semibold text-slate-900 dark:text-white">
                            {inv.student_name || "—"}
                          </p>
                          <p className="text-xs text-slate-500">{inv.driver_name}</p>
                        </td>
                        <td className="table-td font-semibold">
                          {formatINR(net)}
                          {inv.discount_paise > 0 && (
                            <span className="ml-1 text-[11px] font-normal text-slate-400">
                              (-{formatINR(inv.discount_paise)})
                            </span>
                          )}
                        </td>
                        <td className="table-td text-emerald-600 font-medium">
                          {formatINR(inv.paid_paise)}
                        </td>
                        <td className="table-td">
                          <Badge variant={isPaid ? "success" : isPartial ? "warning" : "danger"}>
                            {isPaid ? "Paid" : isPartial ? "Partial" : "Unpaid"}
                          </Badge>
                        </td>
                        <td className="table-td text-right">
                          <button
                            onClick={() => deleteRow(inv.id, "invoice")}
                            className="btn-ghost p-2 text-rose-600"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )
        ) : tab === "payments" ? (
          payments.length === 0 ? (
            <div className="p-6"><EmptyState title="No payments recorded" /></div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                  <tr>
                    <th className="table-th">Receipt No</th>
                    <th className="table-th">Student / Driver</th>
                    <th className="table-th">Paid On</th>
                    <th className="table-th">Mode</th>
                    <th className="table-th">Amount</th>
                    <th className="table-th text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {payments.map((p) => (
                    <tr key={p.id}>
                      <td className="table-td font-mono text-xs">{p.receipt_no}</td>
                      <td className="table-td">
                        <p className="font-semibold text-slate-900 dark:text-white">
                          {p.student_name || "—"}
                        </p>
                        <p className="text-xs text-slate-500">
                          {p.driver_name} · {p.invoice_month}
                        </p>
                      </td>
                      <td className="table-td text-xs">{p.paid_on}</td>
                      <td className="table-td">
                        <Badge variant={p.mode === "UPI" ? "brand" : "neutral"}>
                          {p.mode}
                        </Badge>
                      </td>
                      <td className="table-td font-bold text-emerald-600">
                        {formatINR(p.amount_paise)}
                      </td>
                      <td className="table-td text-right">
                        <button
                          onClick={() => deleteRow(p.id, "payment")}
                          className="btn-ghost p-2 text-rose-600"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )
        ) : expenses.length === 0 ? (
          <div className="p-6"><EmptyState title="No expenses logged" /></div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                <tr>
                  <th className="table-th">Date</th>
                  <th className="table-th">Category</th>
                  <th className="table-th">Driver</th>
                  <th className="table-th">Note</th>
                  <th className="table-th">Amount</th>
                  <th className="table-th text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {expenses.map((e) => (
                  <tr key={e.id}>
                    <td className="table-td font-mono text-xs">{e.date}</td>
                    <td className="table-td">
                      <Badge variant="warning">{e.category}</Badge>
                    </td>
                    <td className="table-td text-xs">{e.driver_name || "—"}</td>
                    <td className="table-td text-xs text-slate-500">{e.note || "—"}</td>
                    <td className="table-td font-bold text-rose-600">
                      {formatINR(e.amount_paise)}
                    </td>
                    <td className="table-td text-right">
                      <button
                        onClick={() => deleteRow(e.id, "expense")}
                        className="btn-ghost p-2 text-rose-600"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <Modal
        open={expenseOpen}
        onClose={() => setExpenseOpen(false)}
        title="Log Expense"
        footer={
          <>
            <button className="btn-secondary" onClick={() => setExpenseOpen(false)}>
              Cancel
            </button>
            <button className="btn-primary" onClick={saveExpense}>
              Save Expense
            </button>
          </>
        }
      >
        <div className="space-y-4">
          <div>
            <label className="label">Driver</label>
            <select
              className="input"
              value={expenseForm.driver_id}
              onChange={(e) =>
                setExpenseForm({ ...expenseForm, driver_id: e.target.value })
              }
            >
              {drivers.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name || d.id.slice(0, 8)}
                </option>
              ))}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="label">Date</label>
              <input
                type="date"
                className="input"
                value={expenseForm.date}
                onChange={(e) =>
                  setExpenseForm({ ...expenseForm, date: e.target.value })
                }
              />
            </div>
            <div>
              <label className="label">Category</label>
              <select
                className="input"
                value={expenseForm.category}
                onChange={(e) =>
                  setExpenseForm({ ...expenseForm, category: e.target.value })
                }
              >
                <option value="fuel">Fuel</option>
                <option value="repair">Repair</option>
                <option value="insurance">Insurance</option>
                <option value="permit">Permit</option>
                <option value="other">Other</option>
              </select>
            </div>
          </div>
          <div>
            <label className="label">Amount (₹)</label>
            <input
              type="number"
              className="input"
              value={expenseForm.amount}
              onChange={(e) =>
                setExpenseForm({ ...expenseForm, amount: e.target.value })
              }
            />
          </div>
          <div>
            <label className="label">Note</label>
            <input
              className="input"
              value={expenseForm.note}
              onChange={(e) =>
                setExpenseForm({ ...expenseForm, note: e.target.value })
              }
            />
          </div>
        </div>
      </Modal>
    </div>
  );
}
