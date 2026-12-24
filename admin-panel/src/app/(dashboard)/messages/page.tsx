"use client";

import React, { useCallback, useEffect, useState } from "react";
import { MessageSquare, FileText, Edit3, RefreshCw } from "lucide-react";
import { PageHeader } from "@/components/ui/PageHeader";
import { Badge } from "@/components/ui/Badge";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, TableSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import { formatDateTime, languageLabel } from "@/lib/utils";

interface MessageLog {
  id: string;
  student_name: string;
  driver_name: string;
  type: string;
  channel: string;
  text: string;
  opened_at: string;
}

interface Template {
  id: string;
  driver_name: string;
  type: string;
  language: string;
  body: string;
  updated_at: string;
}

export default function MessagesPage() {
  const { toast } = useToast();
  const [tab, setTab] = useState<"logs" | "templates">("logs");
  const [logs, setLogs] = useState<MessageLog[]>([]);
  const [templates, setTemplates] = useState<Template[]>([]);
  const [loading, setLoading] = useState(true);
  const [editing, setEditing] = useState<Template | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await fetch("/api/messages");
      const json = await res.json();
      setLogs(json.logs ?? []);
      setTemplates(json.templates ?? []);
    } catch {
      toast("error", "Failed to load messages");
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    load();
  }, [load]);

  const saveTemplate = async () => {
    if (!editing) return;
    const res = await fetch("/api/messages", {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ id: editing.id, body: editing.body }),
    });
    if (res.ok) {
      toast("success", "Template updated");
      setEditing(null);
      load();
    } else {
      toast("error", "Failed to update template");
    }
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Messages & Templates"
        description="Audit WhatsApp/SMS reminder logs and edit driver message templates."
        actions={
          <button onClick={load} className="btn-secondary">
            <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} />
            Refresh
          </button>
        }
      />

      <div className="flex gap-2 border-b border-slate-200 pb-3 dark:border-slate-800">
        <button
          onClick={() => setTab("logs")}
          className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-medium ${
            tab === "logs"
              ? "bg-brand-600 text-white"
              : "text-slate-600 hover:bg-slate-100 dark:text-slate-400"
          }`}
        >
          <MessageSquare className="h-4 w-4" /> Message Log ({logs.length})
        </button>
        <button
          onClick={() => setTab("templates")}
          className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-medium ${
            tab === "templates"
              ? "bg-brand-600 text-white"
              : "text-slate-600 hover:bg-slate-100 dark:text-slate-400"
          }`}
        >
          <FileText className="h-4 w-4" /> Templates ({templates.length})
        </button>
      </div>

      {loading ? (
        <div className="card"><TableSkeleton /></div>
      ) : tab === "logs" ? (
        <div className="card overflow-hidden">
          {logs.length === 0 ? (
            <div className="p-6"><EmptyState title="No messages logged yet" /></div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                  <tr>
                    <th className="table-th">Time</th>
                    <th className="table-th">Student / Driver</th>
                    <th className="table-th">Channel</th>
                    <th className="table-th">Type</th>
                    <th className="table-th">Message</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {logs.map((m) => (
                    <tr key={m.id}>
                      <td className="table-td whitespace-nowrap text-xs text-slate-500">
                        {formatDateTime(m.opened_at)}
                      </td>
                      <td className="table-td">
                        <p className="font-semibold text-slate-900 dark:text-white">
                          {m.student_name || "—"}
                        </p>
                        <p className="text-xs text-slate-500">{m.driver_name}</p>
                      </td>
                      <td className="table-td">
                        <Badge variant={m.channel === "whatsapp" ? "success" : "info"}>
                          {m.channel}
                        </Badge>
                      </td>
                      <td className="table-td text-xs">{m.type}</td>
                      <td className="table-td max-w-md truncate text-xs text-slate-600 dark:text-slate-300">
                        {m.text}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      ) : templates.length === 0 ? (
        <div className="card p-6"><EmptyState title="No custom message templates yet" /></div>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {templates.map((t) => (
            <div key={t.id} className="card flex flex-col justify-between p-5">
              <div>
                <div className="mb-2 flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge variant="brand">{t.type}</Badge>
                    <Badge variant="neutral">{languageLabel(t.language)}</Badge>
                  </div>
                  <button
                    onClick={() => setEditing({ ...t })}
                    className="btn-ghost p-1.5"
                  >
                    <Edit3 className="h-4 w-4" />
                  </button>
                </div>
                <p className="whitespace-pre-wrap rounded-xl bg-slate-50 p-3 text-xs leading-relaxed text-slate-700 dark:bg-slate-800/60 dark:text-slate-300">
                  {t.body}
                </p>
              </div>
              <p className="mt-3 text-[11px] text-slate-400">
                Driver: {t.driver_name || "—"} · Updated {formatDateTime(t.updated_at)}
              </p>
            </div>
          ))}
        </div>
      )}

      <Modal
        open={Boolean(editing)}
        onClose={() => setEditing(null)}
        title={`Edit Template · ${editing?.type || ""}`}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setEditing(null)}>Cancel</button>
            <button className="btn-primary" onClick={saveTemplate}>Save Template</button>
          </>
        }
      >
        {editing && (
          <textarea
            rows={6}
            className="input"
            value={editing.body}
            onChange={(e) => setEditing({ ...editing, body: e.target.value })}
          />
        )}
      </Modal>
    </div>
  );
}
