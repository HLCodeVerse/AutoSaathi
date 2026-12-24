"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { Plus, Edit3, Trash2, School, BookOpen, RefreshCw } from "lucide-react";
import { PageHeader } from "@/components/ui/PageHeader";
import { Badge } from "@/components/ui/Badge";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, TableSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";

interface SchoolRow {
  id?: string;
  driver_id: string;
  name: string;
  address: string;
  pickup_time?: string;
  drop_time?: string;
  driver_name?: string;
  student_count?: number;
}

interface ClassRow {
  id?: string;
  name: string;
  sort_order: number;
  is_active: boolean;
}

export default function SchoolsPage() {
  const { toast } = useToast();
  const [tab, setTab] = useState<"schools" | "classes">("schools");
  const [schools, setSchools] = useState<SchoolRow[]>([]);
  const [classes, setClasses] = useState<ClassRow[]>([]);
  const [drivers, setDrivers] = useState<{ id: string; name: string }[]>([]);
  const [loading, setLoading] = useState(true);
  const [editSchool, setEditSchool] = useState<SchoolRow | null>(null);
  const [editClass, setEditClass] = useState<ClassRow | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [sRes, cRes, dRes] = await Promise.all([
        fetch("/api/schools"),
        fetch("/api/classes"),
        fetch("/api/drivers"),
      ]);
      const [sJson, cJson, dJson] = await Promise.all([
        sRes.json(),
        cRes.json(),
        dRes.json(),
      ]);
      setSchools(sJson.schools ?? []);
      setClasses(cJson.classes ?? []);
      setDrivers(dJson.drivers ?? []);
    } catch {
      toast("error", "Failed to load schools & classes");
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    load();
  }, [load]);

  const saveSchool = async () => {
    if (!editSchool) return;
    const res = await fetch("/api/schools", {
      method: editSchool.id ? "PATCH" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(editSchool),
    });
    if (res.ok) {
      toast("success", "School saved");
      setEditSchool(null);
      load();
    } else {
      toast("error", "Failed to save school");
    }
  };

  const deleteSchool = async (id: string) => {
    await fetch(`/api/schools?id=${id}`, { method: "DELETE" });
    toast("success", "School removed");
    load();
  };

  const saveClass = async () => {
    if (!editClass) return;
    const res = await fetch("/api/classes", {
      method: editClass.id ? "PATCH" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(editClass),
    });
    if (res.ok) {
      toast("success", "Class saved");
      setEditClass(null);
      load();
    } else {
      toast("error", "Failed to save class");
    }
  };

  const deleteClass = async (id: string) => {
    await fetch(`/api/classes?id=${id}`, { method: "DELETE" });
    toast("success", "Class removed");
    load();
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Schools & Classes"
        description="Manage schools served by drivers and global school class dropdown options."
        actions={
          <>
            <button onClick={load} className="btn-secondary">
              <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} />
              Refresh
            </button>
            <button
              onClick={() =>
                tab === "schools"
                  ? setEditSchool({
                      driver_id: drivers[0]?.id || "",
                      name: "",
                      address: "",
                    })
                  : setEditClass({ name: "", sort_order: 10, is_active: true })
              }
              className="btn-primary"
            >
              <Plus className="h-4 w-4" />
              {tab === "schools" ? "Add School" : "Add Class"}
            </button>
          </>
        }
      />

      <div className="flex gap-2 border-b border-slate-200 pb-3 dark:border-slate-800">
        <button
          onClick={() => setTab("schools")}
          className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-medium transition ${
            tab === "schools"
              ? "bg-brand-600 text-white"
              : "text-slate-600 hover:bg-slate-100 dark:text-slate-400"
          }`}
        >
          <School className="h-4 w-4" /> Schools ({schools.length})
        </button>
        <button
          onClick={() => setTab("classes")}
          className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-medium transition ${
            tab === "classes"
              ? "bg-brand-600 text-white"
              : "text-slate-600 hover:bg-slate-100 dark:text-slate-400"
          }`}
        >
          <BookOpen className="h-4 w-4" /> Class List ({classes.length})
        </button>
      </div>

      {tab === "schools" ? (
        <div className="card overflow-hidden">
          {loading ? (
            <TableSkeleton />
          ) : schools.length === 0 ? (
            <div className="p-6">
              <EmptyState title="No schools added yet" />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                  <tr>
                    <th className="table-th">School Name</th>
                    <th className="table-th">Address</th>
                    <th className="table-th">Driver</th>
                    <th className="table-th">Students</th>
                    <th className="table-th text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {schools.map((s) => (
                    <tr key={s.id} className="hover:bg-slate-50/80 dark:hover:bg-slate-800/30">
                      <td className="table-td font-semibold text-slate-900 dark:text-white">
                        <Link
                          href={`/schools/${s.id}`}
                          className="hover:text-orange-600 hover:underline dark:hover:text-yellow-400"
                        >
                          {s.name}
                        </Link>
                      </td>
                      <td className="table-td text-xs text-slate-500">
                        {s.address || "—"}
                      </td>
                      <td className="table-td text-xs">{s.driver_name || "—"}</td>
                      <td className="table-td">
                        <Badge variant="brand">{s.student_count ?? 0}</Badge>
                      </td>
                      <td className="table-td">
                        <div className="flex justify-end gap-1">
                          <button
                            onClick={() => setEditSchool({ ...s })}
                            className="btn-ghost p-2"
                          >
                            <Edit3 className="h-4 w-4" />
                          </button>
                          <button
                            onClick={() => s.id && deleteSchool(s.id)}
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
      ) : (
        <div className="card overflow-hidden">
          {loading ? (
            <TableSkeleton />
          ) : classes.length === 0 ? (
            <div className="p-6">
              <EmptyState title="No school classes configured" />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                  <tr>
                    <th className="table-th">Class Name</th>
                    <th className="table-th">Sort Order</th>
                    <th className="table-th">Status</th>
                    <th className="table-th text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {classes.map((c) => (
                    <tr key={c.id}>
                      <td className="table-td font-semibold text-slate-900 dark:text-white">
                        {c.name}
                      </td>
                      <td className="table-td font-mono text-xs">{c.sort_order}</td>
                      <td className="table-td">
                        <Badge variant={c.is_active ? "success" : "neutral"}>
                          {c.is_active ? "Active" : "Inactive"}
                        </Badge>
                      </td>
                      <td className="table-td">
                        <div className="flex justify-end gap-1">
                          <button
                            onClick={() => setEditClass({ ...c })}
                            className="btn-ghost p-2"
                          >
                            <Edit3 className="h-4 w-4" />
                          </button>
                          <button
                            onClick={() => c.id && deleteClass(c.id)}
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
      )}

      {/* School Modal */}
      <Modal
        open={Boolean(editSchool)}
        onClose={() => setEditSchool(null)}
        title={editSchool?.id ? "Edit School" : "Add School"}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setEditSchool(null)}>
              Cancel
            </button>
            <button className="btn-primary" onClick={saveSchool}>
              Save School
            </button>
          </>
        }
      >
        {editSchool && (
          <div className="space-y-4">
            <div>
              <label className="label">Driver</label>
              <select
                className="input"
                value={editSchool.driver_id}
                onChange={(e) =>
                  setEditSchool({ ...editSchool, driver_id: e.target.value })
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
              <label className="label">School Name</label>
              <input
                className="input"
                value={editSchool.name}
                onChange={(e) =>
                  setEditSchool({ ...editSchool, name: e.target.value })
                }
              />
            </div>
            <div>
              <label className="label">Address</label>
              <input
                className="input"
                value={editSchool.address}
                onChange={(e) =>
                  setEditSchool({ ...editSchool, address: e.target.value })
                }
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="label">Pickup Time</label>
                <input
                  className="input"
                  placeholder="07:15 AM"
                  value={editSchool.pickup_time || ""}
                  onChange={(e) =>
                    setEditSchool({ ...editSchool, pickup_time: e.target.value })
                  }
                />
              </div>
              <div>
                <label className="label">Drop Time</label>
                <input
                  className="input"
                  placeholder="02:30 PM"
                  value={editSchool.drop_time || ""}
                  onChange={(e) =>
                    setEditSchool({ ...editSchool, drop_time: e.target.value })
                  }
                />
              </div>
            </div>
          </div>
        )}
      </Modal>

      {/* Class Modal */}
      <Modal
        open={Boolean(editClass)}
        onClose={() => setEditClass(null)}
        title={editClass?.id ? "Edit Class" : "Add Class"}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setEditClass(null)}>
              Cancel
            </button>
            <button className="btn-primary" onClick={saveClass}>
              Save Class
            </button>
          </>
        }
      >
        {editClass && (
          <div className="space-y-4">
            <div>
              <label className="label">Class Name</label>
              <input
                className="input"
                placeholder="e.g. Nursery, LKG, Class 5"
                value={editClass.name}
                onChange={(e) =>
                  setEditClass({ ...editClass, name: e.target.value })
                }
              />
            </div>
            <div>
              <label className="label">Sort Order</label>
              <input
                type="number"
                className="input"
                value={editClass.sort_order}
                onChange={(e) =>
                  setEditClass({
                    ...editClass,
                    sort_order: Number(e.target.value || 10),
                  })
                }
              />
            </div>
            <label className="flex items-center gap-2 text-sm font-medium">
              <input
                type="checkbox"
                className="h-4 w-4 accent-brand-600"
                checked={editClass.is_active}
                onChange={(e) =>
                  setEditClass({ ...editClass, is_active: e.target.checked })
                }
              />
              Active
            </label>
          </div>
        )}
      </Modal>
    </div>
  );
}
