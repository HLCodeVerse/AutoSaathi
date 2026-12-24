"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import {
  Search,
  Plus,
  Edit3,
  Trash2,
  Users,
  Phone,
  RefreshCw,
} from "lucide-react";
import { PageHeader } from "@/components/ui/PageHeader";
import { Badge } from "@/components/ui/Badge";
import { Modal } from "@/components/ui/Modal";
import { ConfirmDialog } from "@/components/ui/ConfirmDialog";
import { EmptyState, TableSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import { formatINR, initials, todayISO } from "@/lib/utils";

interface Student {
  id?: string;
  driver_id: string;
  name: string;
  student_class: string;
  school_id: string | null;
  pickup_point: string;
  drop_point: string;
  route_name?: string;
  pickup_time?: string;
  drop_time?: string;
  route_order: number;
  monthly_fee_paise: number;
  due_day: number;
  join_date: string;
  active: boolean;
  notes: string;
  school_name?: string;
  driver_name?: string;
  guardian_count?: number;
  primary_phone?: string | null;
}

interface Guardian {
  id: string;
  name: string;
  relation: string;
  phone: string;
  whatsapp_number: string;
  is_primary: boolean;
}

export default function StudentsPage() {
  const { toast } = useToast();
  const [students, setStudents] = useState<Student[]>([]);
  const [drivers, setDrivers] = useState<{ id: string; name: string }[]>([]);
  const [schools, setSchools] = useState<{ id: string; name: string; driver_id: string }[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [activeFilter, setActiveFilter] = useState("all");
  const [editing, setEditing] = useState<Student | null>(null);
  const [deleteId, setDeleteId] = useState<string | null>(null);
  const [guardianStudent, setGuardianStudent] = useState<Student | null>(null);
  const [guardians, setGuardians] = useState<Guardian[]>([]);
  const [newGuardian, setNewGuardian] = useState({
    name: "",
    relation: "Parent",
    phone: "",
    whatsapp_number: "",
    is_primary: true,
  });

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const qs = new URLSearchParams({ search, active: activeFilter });
      const [stRes, dRes, scRes] = await Promise.all([
        fetch(`/api/students?${qs}`),
        fetch("/api/drivers"),
        fetch("/api/schools"),
      ]);
      const [stJson, dJson, scJson] = await Promise.all([
        stRes.json(),
        dRes.json(),
        scRes.json(),
      ]);
      setStudents(stJson.students ?? []);
      setDrivers(dJson.drivers ?? []);
      setSchools(scJson.schools ?? []);
    } catch {
      toast("error", "Failed to load students");
    } finally {
      setLoading(false);
    }
  }, [search, activeFilter, toast]);

  useEffect(() => {
    const t = setTimeout(load, 200);
    return () => clearTimeout(t);
  }, [load]);

  const openNew = () => {
    setEditing({
      driver_id: drivers[0]?.id || "",
      name: "",
      student_class: "",
      school_id: null,
      pickup_point: "",
      drop_point: "",
      route_order: 1,
      monthly_fee_paise: 50000,
      due_day: 5,
      join_date: todayISO(),
      active: true,
      notes: "",
    });
  };

  const handleSave = async () => {
    if (!editing) return;
    try {
      const res = await fetch("/api/students", {
        method: editing.id ? "PATCH" : "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(editing),
      });
      const json = await res.json();
      if (!res.ok) throw new Error(json.error);
      toast("success", editing.id ? "Student updated" : "Student added");
      setEditing(null);
      load();
    } catch (e) {
      toast("error", (e as Error).message || "Save failed");
    }
  };

  const handleDelete = async () => {
    if (!deleteId) return;
    try {
      await fetch(`/api/students?id=${deleteId}`, { method: "DELETE" });
      toast("success", "Student removed");
      setDeleteId(null);
      load();
    } catch {
      toast("error", "Delete failed");
    }
  };

  const openGuardians = async (st: Student) => {
    setGuardianStudent(st);
    const res = await fetch(`/api/guardians?student_id=${st.id}`);
    const json = await res.json();
    setGuardians(json.guardians ?? []);
  };

  const addGuardian = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!guardianStudent?.id) return;
    const res = await fetch("/api/guardians", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        driver_id: guardianStudent.driver_id,
        student_id: guardianStudent.id,
        ...newGuardian,
      }),
    });
    if (res.ok) {
      toast("success", "Guardian added");
      setNewGuardian({
        name: "",
        relation: "Parent",
        phone: "",
        whatsapp_number: "",
        is_primary: false,
      });
      openGuardians(guardianStudent);
      load();
    } else {
      toast("error", "Failed to add guardian");
    }
  };

  const deleteGuardian = async (id: string) => {
    await fetch(`/api/guardians?id=${id}`, { method: "DELETE" });
    if (guardianStudent) openGuardians(guardianStudent);
    load();
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Students & Guardians"
        description="Manage student enrollments, pickup routes, monthly fees, and guardian contacts."
        actions={
          <>
            <button onClick={load} className="btn-secondary">
              <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} />
              Refresh
            </button>
            <button onClick={openNew} className="btn-primary">
              <Plus className="h-4 w-4" />
              Add Student
            </button>
          </>
        }
      />

      <div className="card flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex gap-1.5">
          {[
            { key: "all", label: "All" },
            { key: "true", label: "Active" },
            { key: "false", label: "Inactive" },
          ].map((f) => (
            <button
              key={f.key}
              onClick={() => setActiveFilter(f.key)}
              className={`rounded-xl px-3 py-1.5 text-xs font-semibold transition ${
                activeFilter === f.key
                  ? "bg-brand-600 text-white"
                  : "bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300"
              }`}
            >
              {f.label}
            </button>
          ))}
        </div>
        <div className="relative w-full sm:w-72">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            className="input pl-9"
            placeholder="Search student, class, stop..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <TableSkeleton />
        ) : students.length === 0 ? (
          <div className="p-6">
            <EmptyState title="No students found" />
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                <tr>
                  <th className="table-th">Student</th>
                  <th className="table-th">School / Driver</th>
                  <th className="table-th">Route</th>
                  <th className="table-th">Fee</th>
                  <th className="table-th">Guardians</th>
                  <th className="table-th">Status</th>
                  <th className="table-th text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {students.map((st) => (
                  <tr key={st.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/30">
                    <td className="table-td">
                      <div className="flex items-center gap-3">
                        <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-emerald-100 text-xs font-bold text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300">
                          {initials(st.name)}
                        </div>
                        <div>
                          <Link
                            href={`/students/${st.id}`}
                            className="font-semibold text-slate-900 hover:text-orange-600 hover:underline dark:text-white dark:hover:text-yellow-400"
                          >
                            {st.name}
                          </Link>
                          <p className="text-xs text-slate-500">
                            Class: {st.student_class || "—"}
                          </p>
                        </div>
                      </div>
                    </td>
                    <td className="table-td">
                      <p className="text-xs font-medium text-slate-900 dark:text-white">
                        {st.school_name || "No school"}
                      </p>
                      <p className="text-xs text-slate-500">
                        {st.driver_name || "—"}
                      </p>
                    </td>
                    <td className="table-td text-xs">
                      <p>{st.pickup_point || "—"} → {st.drop_point || "—"}</p>
                      <p className="text-slate-400">Stop #{st.route_order}</p>
                    </td>
                    <td className="table-td">
                      <p className="font-semibold text-slate-900 dark:text-white">
                        {formatINR(st.monthly_fee_paise)}
                      </p>
                      <p className="text-[11px] text-slate-500">
                        Due day {st.due_day}
                      </p>
                    </td>
                    <td className="table-td">
                      <button
                        onClick={() => openGuardians(st)}
                        className="inline-flex items-center gap-1.5 rounded-lg bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-brand-50 hover:text-brand-700 dark:bg-slate-800 dark:text-slate-300"
                      >
                        <Users className="h-3.5 w-3.5" />
                        {st.guardian_count ?? 0}
                        {st.primary_phone ? ` · ${st.primary_phone}` : ""}
                      </button>
                    </td>
                    <td className="table-td">
                      <Badge variant={st.active ? "success" : "neutral"}>
                        {st.active ? "Active" : "Inactive"}
                      </Badge>
                    </td>
                    <td className="table-td">
                      <div className="flex justify-end gap-1">
                        <button
                          onClick={() => setEditing({ ...st })}
                          className="btn-ghost p-2"
                        >
                          <Edit3 className="h-4 w-4" />
                        </button>
                        <button
                          onClick={() => setDeleteId(st.id || null)}
                          className="btn-ghost p-2 text-rose-600"
                        >
                          <Trash2 className="h-4 w-4" />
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

      {/* Add/Edit Student Modal */}
      <Modal
        open={Boolean(editing)}
        onClose={() => setEditing(null)}
        title={editing?.id ? "Edit Student" : "Add Student"}
        size="lg"
        footer={
          <>
            <button className="btn-secondary" onClick={() => setEditing(null)}>
              Cancel
            </button>
            <button className="btn-primary" onClick={handleSave}>
              Save Student
            </button>
          </>
        }
      >
        {editing && (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="label">Driver</label>
              <select
                className="input"
                value={editing.driver_id}
                onChange={(e) => setEditing({ ...editing, driver_id: e.target.value })}
              >
                <option value="">Select driver...</option>
                {drivers.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name || d.id.slice(0, 8)}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label">School</label>
              <select
                className="input"
                value={editing.school_id || ""}
                onChange={(e) =>
                  setEditing({ ...editing, school_id: e.target.value || null })
                }
              >
                <option value="">None</option>
                {schools.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label">Student Name</label>
              <input
                className="input"
                value={editing.name}
                onChange={(e) => setEditing({ ...editing, name: e.target.value })}
              />
            </div>
            <div>
              <label className="label">Class</label>
              <input
                className="input"
                value={editing.student_class}
                onChange={(e) =>
                  setEditing({ ...editing, student_class: e.target.value })
                }
              />
            </div>
            <div>
              <label className="label">Pickup Point</label>
              <input
                className="input"
                value={editing.pickup_point}
                onChange={(e) =>
                  setEditing({ ...editing, pickup_point: e.target.value })
                }
              />
            </div>
            <div>
              <label className="label">Drop Point</label>
              <input
                className="input"
                value={editing.drop_point}
                onChange={(e) =>
                  setEditing({ ...editing, drop_point: e.target.value })
                }
              />
            </div>
            <div>
              <label className="label">Route Name</label>
              <input
                className="input"
                placeholder="e.g. Surada Morning Route A"
                value={editing.route_name || ""}
                onChange={(e) =>
                  setEditing({ ...editing, route_name: e.target.value })
                }
              />
            </div>
            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="label">Pickup Time</label>
                <input
                  className="input"
                  placeholder="07:20 AM"
                  value={editing.pickup_time || ""}
                  onChange={(e) =>
                    setEditing({ ...editing, pickup_time: e.target.value })
                  }
                />
              </div>
              <div>
                <label className="label">Drop Time</label>
                <input
                  className="input"
                  placeholder="02:40 PM"
                  value={editing.drop_time || ""}
                  onChange={(e) =>
                    setEditing({ ...editing, drop_time: e.target.value })
                  }
                />
              </div>
            </div>
            <div>
              <label className="label">Monthly Fee (₹)</label>
              <input
                type="number"
                className="input"
                value={editing.monthly_fee_paise / 100}
                onChange={(e) =>
                  setEditing({
                    ...editing,
                    monthly_fee_paise: Math.round(Number(e.target.value || 0) * 100),
                  })
                }
              />
            </div>
            <div>
              <label className="label">Due Day (1–28)</label>
              <input
                type="number"
                min={1}
                max={28}
                className="input"
                value={editing.due_day}
                onChange={(e) =>
                  setEditing({ ...editing, due_day: Number(e.target.value || 5) })
                }
              />
            </div>
            <div>
              <label className="label">Join Date</label>
              <input
                type="date"
                className="input"
                value={editing.join_date}
                onChange={(e) =>
                  setEditing({ ...editing, join_date: e.target.value })
                }
              />
            </div>
            <div>
              <label className="label">Route Order</label>
              <input
                type="number"
                className="input"
                value={editing.route_order}
                onChange={(e) =>
                  setEditing({
                    ...editing,
                    route_order: Number(e.target.value || 1),
                  })
                }
              />
            </div>
            <label className="flex items-center gap-2 text-sm font-medium sm:col-span-2">
              <input
                type="checkbox"
                className="h-4 w-4 accent-brand-600"
                checked={editing.active}
                onChange={(e) =>
                  setEditing({ ...editing, active: e.target.checked })
                }
              />
              Active Student
            </label>
          </div>
        )}
      </Modal>

      {/* Guardians Modal */}
      <Modal
        open={Boolean(guardianStudent)}
        onClose={() => setGuardianStudent(null)}
        title={`Guardians · ${guardianStudent?.name}`}
        size="lg"
      >
        <div className="space-y-5">
          {guardians.length === 0 ? (
            <p className="text-sm text-slate-400">No guardians added yet.</p>
          ) : (
            <div className="space-y-2">
              {guardians.map((g) => (
                <div
                  key={g.id}
                  className="flex items-center justify-between rounded-xl border border-slate-200 p-3 dark:border-slate-700"
                >
                  <div>
                    <div className="flex items-center gap-2">
                      <p className="text-sm font-semibold">{g.name}</p>
                      <Badge variant="neutral">{g.relation}</Badge>
                      {g.is_primary && <Badge variant="success">Primary</Badge>}
                    </div>
                    <p className="mt-0.5 flex items-center gap-2 text-xs text-slate-500">
                      <Phone className="h-3 w-3" /> {g.phone}
                      {g.whatsapp_number && ` · WA: ${g.whatsapp_number}`}
                    </p>
                  </div>
                  <button
                    onClick={() => deleteGuardian(g.id)}
                    className="btn-ghost p-2 text-rose-600"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              ))}
            </div>
          )}

          <form
            onSubmit={addGuardian}
            className="space-y-3 rounded-2xl border border-slate-200 bg-slate-50 p-4 dark:border-slate-800 dark:bg-slate-800/40"
          >
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
              Add Guardian
            </p>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <input
                required
                className="input"
                placeholder="Guardian Name"
                value={newGuardian.name}
                onChange={(e) =>
                  setNewGuardian({ ...newGuardian, name: e.target.value })
                }
              />
              <input
                className="input"
                placeholder="Relation (Parent / Mother / Father)"
                value={newGuardian.relation}
                onChange={(e) =>
                  setNewGuardian({ ...newGuardian, relation: e.target.value })
                }
              />
              <input
                required
                className="input"
                placeholder="Phone Number"
                value={newGuardian.phone}
                onChange={(e) =>
                  setNewGuardian({ ...newGuardian, phone: e.target.value })
                }
              />
              <input
                className="input"
                placeholder="WhatsApp Number"
                value={newGuardian.whatsapp_number}
                onChange={(e) =>
                  setNewGuardian({
                    ...newGuardian,
                    whatsapp_number: e.target.value,
                  })
                }
              />
            </div>
            <button type="submit" className="btn-primary py-1.5 text-xs">
              <Plus className="h-3.5 w-3.5" />
              Add Guardian
            </button>
          </form>
        </div>
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteId)}
        title="Remove Student"
        message="This will soft-delete the student record and sync the change to the driver app."
        onConfirm={handleDelete}
        onClose={() => setDeleteId(null)}
      />
    </div>
  );
}
