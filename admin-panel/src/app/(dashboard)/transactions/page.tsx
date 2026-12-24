"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import {
  Search,
  Download,
  RefreshCw,
  ArrowDownLeft,
  ArrowUpRight,
} from "lucide-react";
import { PageHeader } from "@/components/ui/PageHeader";
import { Badge } from "@/components/ui/Badge";
import { EmptyState, TableSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import { formatINR } from "@/lib/utils";

interface TxRow {
  id: string;
  date: string;
  type: "fee_payment" | "subscription" | "expense";
  direction: "in" | "out";
  amount_paise: number;
  reference: string;
  method: string;
  status: string;
  party: string;
  driver_id: string;
  driver_name: string;
  note: string;
}

export default function TransactionsPage() {
  const { toast } = useToast();
  const [rows, setRows] = useState<TxRow[]>([]);
  const [totals, setTotals] = useState({ feePaise: 0, subPaise: 0, expensePaise: 0 });
  const [type, setType] = useState("all");
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ type, search });
      const res = await fetch(`/api/transactions?${qs}`);
      const json = await res.json();
      setRows(json.transactions ?? []);
      if (json.totals) setTotals(json.totals);
    } catch {
      toast("error", "Failed to load transactions");
    } finally {
      setLoading(false);
    }
  }, [type, search, toast]);

  useEffect(() => {
    const t = setTimeout(load, 200);
    return () => clearTimeout(t);
  }, [load]);

  const exportCsv = () => {
    const header = ["Date", "Type", "Reference", "Driver", "Party", "Method", "Status", "Amount (INR)", "Note"];
    const csvRows = [
      header.join(","),
      ...rows.map((r) =>
        [
          r.date,
          r.type,
          r.reference,
          `"${r.driver_name.replace(/"/g, '""')}"`,
          `"${r.party.replace(/"/g, '""')}"`,
          r.method,
          r.status,
          (r.direction === "out" ? "-" : "") + (r.amount_paise / 100).toFixed(2),
          `"${(r.note || "").replace(/"/g, '""')}"`,
        ].join(",")
      ),
    ];
    const blob = new Blob([csvRows.join("\n")], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `autosaathi-transactions-${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
    toast("success", "CSV exported");
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="All Transactions"
        description="Unified ledger combining student fee payments, platform subscription UTRs, and vehicle expenses."
        actions={
          <>
            <button onClick={load} className="btn-cyan text-xs">
              <RefreshCw className={`h-3.5 w-3.5 ${loading ? "animate-spin" : ""}`} />
              Refresh
            </button>
            <button onClick={exportCsv} className="btn-green text-xs" disabled={rows.length === 0}>
              <Download className="h-3.5 w-3.5" />
              Export CSV
            </button>
          </>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <div className="card-dark p-5">
          <p className="text-[10px] font-bold uppercase text-yellow-400">Approved Subscriptions</p>
          <p className="mt-1 font-mono text-2xl font-extrabold text-white">{formatINR(totals.subPaise)}</p>
        </div>
        <div className="card p-5">
          <p className="text-[10px] font-bold uppercase text-zinc-500">Student Fee Receipts</p>
          <p className="mt-1 font-mono text-2xl font-extrabold text-emerald-600">{formatINR(totals.feePaise)}</p>
        </div>
        <div className="card p-5">
          <p className="text-[10px] font-bold uppercase text-zinc-500">Recorded Expenses</p>
          <p className="mt-1 font-mono text-2xl font-extrabold text-red-600">{formatINR(totals.expensePaise)}</p>
        </div>
      </div>

      <div className="card flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex flex-wrap gap-1.5">
          {[
            { key: "all", label: "All" },
            { key: "subscription", label: "Subscriptions" },
            { key: "fee_payment", label: "Fee Payments" },
            { key: "expense", label: "Expenses" },
          ].map((t) => (
            <button
              key={t.key}
              onClick={() => setType(t.key)}
              className={`rounded-xl px-3 py-1.5 text-xs font-bold transition ${
                type === t.key
                  ? "bg-zinc-950 text-yellow-400 dark:bg-yellow-400 dark:text-zinc-950"
                  : "bg-zinc-100 text-zinc-600 dark:bg-zinc-800 dark:text-zinc-300"
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>
        <div className="relative w-full sm:w-72">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-zinc-400" />
          <input
            className="input pl-9"
            placeholder="Search UTR, receipt, driver..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <TableSkeleton />
        ) : rows.length === 0 ? (
          <div className="p-6"><EmptyState title="No transactions found" /></div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-zinc-50 dark:bg-zinc-900">
                <tr>
                  <th className="table-th">Date</th>
                  <th className="table-th">Type</th>
                  <th className="table-th">Reference</th>
                  <th className="table-th">Driver</th>
                  <th className="table-th">Details</th>
                  <th className="table-th">Status</th>
                  <th className="table-th text-right">Amount</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-zinc-100 dark:divide-zinc-800">
                {rows.map((r) => (
                  <tr key={`${r.type}-${r.id}`} className="hover:bg-orange-50/40 dark:hover:bg-zinc-900/50">
                    <td className="table-td font-mono text-xs">{r.date}</td>
                    <td className="table-td">
                      <Badge
                        variant={
                          r.type === "subscription"
                            ? "warning"
                            : r.type === "fee_payment"
                              ? "success"
                              : "danger"
                        }
                      >
                        {r.type === "fee_payment" ? "Fee" : r.type === "subscription" ? "Subscription" : "Expense"}
                      </Badge>
                    </td>
                    <td className="table-td font-mono text-xs">{r.reference}</td>
                    <td className="table-td text-xs">
                      <Link href={`/drivers/${r.driver_id}`} className="font-semibold text-blue-600 hover:underline dark:text-cyan-400">
                        {r.driver_name}
                      </Link>
                    </td>
                    <td className="table-td text-xs">
                      {r.party} · <span className="uppercase text-zinc-400">{r.method}</span>
                    </td>
                    <td className="table-td">
                      <Badge variant={r.status === "approved" || r.status === "completed" ? "success" : r.status === "rejected" ? "danger" : "neutral"}>
                        {r.status}
                      </Badge>
                    </td>
                    <td className={`table-td text-right font-mono font-bold ${r.direction === "in" ? "text-emerald-600" : "text-red-600"}`}>
                      <span className="inline-flex items-center gap-1">
                        {r.direction === "in" ? <ArrowDownLeft className="h-3.5 w-3.5" /> : <ArrowUpRight className="h-3.5 w-3.5" />}
                        {r.direction === "out" ? "-" : "+"}{formatINR(r.amount_paise)}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
