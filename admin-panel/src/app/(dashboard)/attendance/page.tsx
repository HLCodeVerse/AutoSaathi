"use client";

import React, { useCallback, useEffect, useState } from "react";
import { Plus, Trash2, Calendar, RefreshCw } from "lucide-react";
import { PageHeader } from "@/components/ui/PageHeader";
import { Badge } from "@/components/ui/Badge";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, TableSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import { todayISO } from "@/lib/utils";

interface AttendanceRow {
  id: string;
  student_name: string;
  student_class: string;
  driver_name: string;
  date: string;
  trip: "morning" | "return";
  status: "present" | "absent" | "leave";
}

interface HolidayRow {
  id: string;
  date: string;
  reason: string;
  school_name: string;
  driver_name: string;
}

export default function AttendancePage() {
  const { toast } = useToast();
  const [tab, setTab] = useState<"attendance" | "holidays">("attendance");
  const [records, setRecords] = useState<AttendanceRow[]>([]);
  const [holidays, setHolidays] = useState<HolidayRow[]>([]);
  const [drivers, setDrivers] = useState<{ id: string; name: string }[]>([]);
  const [loading, setLoading] = useState(true);
  const [date, setDate] = useState("");
  const [trip, setTrip] = useState("all");
  const [status, setStatus] = useState("all");
  const [newHolidayOpen, setNewHolidayOpen] = useState(false);
  const [holidayForm, setHolidayForm] = useState({
    driver_id: "",
    date: todayISO(),
    reason: "",
  });

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ date, trip, status });
      const [aRes, dRes] = await Promise.all([
        fetch(`/api/attendance?${qs}`),
        fetch("/api/drivers"),
      ]);
      const [aJson, dJson] = await Promise.all([aRes.json(), dRes.json()]);
      setRecords(aJson.records ?? []);
      setHolidays(aJson.holidays ?? []);
      setDrivers(dJson.drivers ?? []);
      if (!holidayForm.driver_id && dJson.drivers?.[0]?.id) {
        setHolidayForm((prev) => ({ ...prev, driver_id: dJson.drivers[0].id }));
      }
    } catch {
      toast("error", "Failed to load attendance");
    } finally {
      setLoading(false);
    }
  }, [date, trip, status, toast, holidayForm.driver_id]);

  useEffect(() => {
    load();
  }, [load]);

  const updateStatus = async (id: string, nextStatus: string) => {
    const res = await fetch("/api/attendance", {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ id, status: nextStatus }),
    });
    if (res.ok) {
      toast("success", "Attendance updated");
      load();
    }
  };

  const addHoliday = async () => {
    const res = await fetch("/api/attendance", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ resource: "holiday", ...holidayForm }),
    });
    if (res.ok) {
      toast("success", "Holiday added");
      setNewHolidayOpen(false);
      setHolidayForm({ ...holidayForm, reason: "" });
      load();
    } else {
      toast("error", "Failed to add holiday");
    }
  };

  const deleteRow = async (id: string, resource: "attendance" | "holiday") => {
    await fetch(`/api/attendance?id=${id}&resource=${resource}`, {
      method: "DELETE",
    });
    toast("success", "Deleted");
    load();
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Attendance & Holidays"
        description="Inspect daily morning/return trip logs and manage scheduled holidays."
        actions={
          <>
            <button onClick={load} className="btn-secondary">
              <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} />
              Refresh
            </button>
            <button
              onClick={() => setNewHolidayOpen(true)}
              className="btn-primary"
            >
              <Plus className="h-4 w-4" />
              Add Holiday
            </button>
          </>
        }
      />

      <div className="flex gap-2 border-b border-slate-200 pb-3 dark:border-slate-800">
        <button
          onClick={() => setTab("attendance")}
          className={`rounded-xl px-4 py-2 text-sm font-medium ${
            tab === "attendance"
              ? "bg-brand-600 text-white"
              : "text-slate-600 hover:bg-slate-100 dark:text-slate-400"
          }`}
        >
          Attendance Logs ({records.length})
        </button>
        <button
          onClick={() => setTab("holidays")}
          className={`rounded-xl px-4 py-2 text-sm font-medium ${
            tab === "holidays"
              ? "bg-brand-600 text-white"
              : "text-slate-600 hover:bg-slate-100 dark:text-slate-400"
          }`}
        >
          Holidays ({holidays.length})
        </button>
      </div>

      {tab === "attendance" ? (
        <>
          <div className="card grid grid-cols-1 gap-3 p-4 sm:grid-cols-3">
            <input
              type="date"
              className="input"
              value={date}
              onChange={(e) => setDate(e.target.value)}
            />
            <select
              className="input"
              value={trip}
              onChange={(e) => setTrip(e.target.value)}
            >
              <option value="all">All Trips</option>
              <option value="morning">Morning Trip</option>
              <option value="return">Return Trip</option>
            </select>
            <select
              className="input"
              value={status}
              onChange={(e) => setStatus(e.target.value)}
            >
              <option value="all">All Statuses</option>
              <option value="present">Present</option>
              <option value="absent">Absent</option>
              <option value="leave">Leave</option>
            </select>
          </div>

          <div className="card overflow-hidden">
            {loading ? (
              <TableSkeleton />
            ) : records.length === 0 ? (
              <div className="p-6">
                <EmptyState title="No attendance records found" />
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full">
                  <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                    <tr>
                      <th className="table-th">Date</th>
                      <th className="table-th">Student</th>
                      <th className="table-th">Driver</th>
                      <th className="table-th">Trip</th>
                      <th className="table-th">Status</th>
                      <th className="table-th text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                    {records.map((r) => (
                      <tr key={r.id}>
                        <td className="table-td font-mono text-xs">{r.date}</td>
                        <td className="table-td">
                          <p className="font-semibold text-slate-900 dark:text-white">
                            {r.student_name}
                          </p>
                          <p className="text-xs text-slate-500">
                            {r.student_class || "—"}
                          </p>
                        </td>
                        <td className="table-td text-xs">{r.driver_name || "—"}</td>
                        <td className="table-td">
                          <Badge variant={r.trip === "morning" ? "info" : "brand"}>
                            {r.trip}
                          </Badge>
                        </td>
                        <td className="table-td">
                          <select
                            value={r.status}
                            onChange={(e) => updateStatus(r.id, e.target.value)}
                            className="rounded-lg border border-slate-200 bg-white px-2 py-1 text-xs font-medium dark:border-slate-700 dark:bg-slate-800"
                          >
                            <option value="present">Present</option>
                            <option value="absent">Absent</option>
                            <option value="leave">Leave</option>
                          </select>
                        </td>
                        <td className="table-td text-right">
                          <button
                            onClick={() => deleteRow(r.id, "attendance")}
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
        </>
      ) : (
        <div className="card overflow-hidden">
          {holidays.length === 0 ? (
            <div className="p-6">
              <EmptyState
                icon={<Calendar className="h-6 w-6" />}
                title="No holidays scheduled"
              />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                  <tr>
                    <th className="table-th">Date</th>
                    <th className="table-th">Reason</th>
                    <th className="table-th">School</th>
                    <th className="table-th">Driver</th>
                    <th className="table-th text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {holidays.map((h) => (
                    <tr key={h.id}>
                      <td className="table-td font-mono text-xs">{h.date}</td>
                      <td className="table-td font-semibold">{h.reason || "Holiday"}</td>
                      <td className="table-td text-xs">{h.school_name}</td>
                      <td className="table-td text-xs">{h.driver_name || "—"}</td>
                      <td className="table-td text-right">
                        <button
                          onClick={() => deleteRow(h.id, "holiday")}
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
      )}

      <Modal
        open={newHolidayOpen}
        onClose={() => setNewHolidayOpen(false)}
        title="Add Holiday"
        footer={
          <>
            <button className="btn-secondary" onClick={() => setNewHolidayOpen(false)}>
              Cancel
            </button>
            <button className="btn-primary" onClick={addHoliday}>
              Save Holiday
            </button>
          </>
        }
      >
        <div className="space-y-4">
          <div>
            <label className="label">Driver</label>
            <select
              className="input"
              value={holidayForm.driver_id}
              onChange={(e) =>
                setHolidayForm({ ...holidayForm, driver_id: e.target.value })
              }
            >
              {drivers.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name || d.id.slice(0, 8)}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">Date</label>
            <input
              type="date"
              className="input"
              value={holidayForm.date}
              onChange={(e) =>
                setHolidayForm({ ...holidayForm, date: e.target.value })
              }
            />
          </div>
          <div>
            <label className="label">Reason</label>
            <input
              className="input"
              placeholder="e.g. Summer Vacation, Festival"
              value={holidayForm.reason}
              onChange={(e) =>
                setHolidayForm({ ...holidayForm, reason: e.target.value })
              }
            />
          </div>
        </div>
      </Modal>
    </div>
  );
}
