"use client";

import React, { useCallback, useEffect, useState } from "react";
import { Plus, Edit3, Trash2, MapPin, Cpu, Star, RefreshCw } from "lucide-react";
import { PageHeader } from "@/components/ui/PageHeader";
import { Badge } from "@/components/ui/Badge";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, TableSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";

interface LocationRow {
  id?: string;
  name: string;
  area: string;
  latitude: number | string | null;
  longitude: number | string | null;
  is_active: boolean;
}

interface ModelRow {
  id?: string;
  model_id: string;
  display_name: string;
  is_default: boolean;
  is_active: boolean;
  sort_order: number;
}

export default function CatalogPage() {
  const { toast } = useToast();
  const [tab, setTab] = useState<"locations" | "models">("locations");
  const [locations, setLocations] = useState<LocationRow[]>([]);
  const [models, setModels] = useState<ModelRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [editLoc, setEditLoc] = useState<LocationRow | null>(null);
  const [editModel, setEditModel] = useState<ModelRow | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await fetch("/api/catalog");
      const json = await res.json();
      setLocations(json.locations ?? []);
      setModels(json.models ?? []);
    } catch {
      toast("error", "Failed to load catalog");
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    load();
  }, [load]);

  const saveLoc = async () => {
    if (!editLoc) return;
    const res = await fetch("/api/catalog", {
      method: editLoc.id ? "PATCH" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ resource: "location", ...editLoc }),
    });
    if (res.ok) {
      toast("success", "Location saved");
      setEditLoc(null);
      load();
    } else {
      toast("error", "Failed to save location");
    }
  };

  const saveModel = async () => {
    if (!editModel) return;
    const res = await fetch("/api/catalog", {
      method: editModel.id ? "PATCH" : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ resource: "model", ...editModel }),
    });
    if (res.ok) {
      toast("success", "AI model saved");
      setEditModel(null);
      load();
    } else {
      toast("error", "Failed to save AI model");
    }
  };

  const setDefaultModel = async (m: ModelRow) => {
    await fetch("/api/catalog", {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ resource: "model", id: m.id, is_default: true }),
    });
    toast("success", `${m.display_name} set as default`);
    load();
  };

  const deleteItem = async (id: string, resource: "location" | "model") => {
    await fetch(`/api/catalog?id=${id}&resource=${resource}`, { method: "DELETE" });
    toast("success", "Deleted");
    load();
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Pickup Locations & AI Models"
        description="Manage curated pickup stops with GPS coordinates and configure AI assistant models."
        actions={
          <>
            <button onClick={load} className="btn-secondary">
              <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} />
              Refresh
            </button>
            <button
              onClick={() =>
                tab === "locations"
                  ? setEditLoc({ name: "", area: "", latitude: "", longitude: "", is_active: true })
                  : setEditModel({
                      model_id: "",
                      display_name: "",
                      is_default: false,
                      is_active: true,
                      sort_order: 10,
                    })
              }
              className="btn-primary"
            >
              <Plus className="h-4 w-4" />
              {tab === "locations" ? "Add Location" : "Add AI Model"}
            </button>
          </>
        }
      />

      <div className="flex gap-2 border-b border-slate-200 pb-3 dark:border-slate-800">
        <button
          onClick={() => setTab("locations")}
          className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-medium ${
            tab === "locations"
              ? "bg-brand-600 text-white"
              : "text-slate-600 hover:bg-slate-100 dark:text-slate-400"
          }`}
        >
          <MapPin className="h-4 w-4" /> Pickup Locations ({locations.length})
        </button>
        <button
          onClick={() => setTab("models")}
          className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-medium ${
            tab === "models"
              ? "bg-brand-600 text-white"
              : "text-slate-600 hover:bg-slate-100 dark:text-slate-400"
          }`}
        >
          <Cpu className="h-4 w-4" /> AI Models ({models.length})
        </button>
      </div>

      <div className="card overflow-hidden">
        {loading ? (
          <TableSkeleton />
        ) : tab === "locations" ? (
          locations.length === 0 ? (
            <div className="p-6"><EmptyState title="No pickup locations yet" /></div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                  <tr>
                    <th className="table-th">Location Name</th>
                    <th className="table-th">Area</th>
                    <th className="table-th">Coordinates</th>
                    <th className="table-th">Status</th>
                    <th className="table-th text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {locations.map((loc) => (
                    <tr key={loc.id}>
                      <td className="table-td font-semibold text-slate-900 dark:text-white">
                        {loc.name}
                      </td>
                      <td className="table-td text-xs text-slate-500">{loc.area || "—"}</td>
                      <td className="table-td font-mono text-xs">
                        {loc.latitude != null && loc.longitude != null
                          ? `${loc.latitude}, ${loc.longitude}`
                          : "—"}
                      </td>
                      <td className="table-td">
                        <Badge variant={loc.is_active ? "success" : "neutral"}>
                          {loc.is_active ? "Active" : "Hidden"}
                        </Badge>
                      </td>
                      <td className="table-td">
                        <div className="flex justify-end gap-1">
                          <button onClick={() => setEditLoc({ ...loc })} className="btn-ghost p-2">
                            <Edit3 className="h-4 w-4" />
                          </button>
                          <button
                            onClick={() => loc.id && deleteItem(loc.id, "location")}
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
          )
        ) : models.length === 0 ? (
          <div className="p-6"><EmptyState title="No AI models configured" /></div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-slate-50/80 dark:bg-slate-800/40">
                <tr>
                  <th className="table-th">Display Name</th>
                  <th className="table-th">Model ID</th>
                  <th className="table-th">Order</th>
                  <th className="table-th">Status</th>
                  <th className="table-th text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                {models.map((m) => (
                  <tr key={m.id}>
                    <td className="table-td">
                      <div className="flex items-center gap-2">
                        <span className="font-semibold text-slate-900 dark:text-white">
                          {m.display_name}
                        </span>
                        {m.is_default && (
                          <Badge variant="brand">
                            <Star className="h-3 w-3" /> Default
                          </Badge>
                        )}
                      </div>
                    </td>
                    <td className="table-td font-mono text-xs">{m.model_id}</td>
                    <td className="table-td text-xs">{m.sort_order}</td>
                    <td className="table-td">
                      <Badge variant={m.is_active ? "success" : "neutral"}>
                        {m.is_active ? "Active" : "Disabled"}
                      </Badge>
                    </td>
                    <td className="table-td">
                      <div className="flex justify-end gap-1">
                        {!m.is_default && (
                          <button
                            onClick={() => setDefaultModel(m)}
                            className="btn-secondary px-2.5 py-1 text-xs"
                          >
                            Set Default
                          </button>
                        )}
                        <button onClick={() => setEditModel({ ...m })} className="btn-ghost p-2">
                          <Edit3 className="h-4 w-4" />
                        </button>
                        <button
                          onClick={() => m.id && deleteItem(m.id, "model")}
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

      {/* Location Modal */}
      <Modal
        open={Boolean(editLoc)}
        onClose={() => setEditLoc(null)}
        title={editLoc?.id ? "Edit Location" : "Add Pickup Location"}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setEditLoc(null)}>Cancel</button>
            <button className="btn-primary" onClick={saveLoc}>Save Location</button>
          </>
        }
      >
        {editLoc && (
          <div className="space-y-4">
            <div>
              <label className="label">Name</label>
              <input className="input" value={editLoc.name} onChange={(e) => setEditLoc({ ...editLoc, name: e.target.value })} />
            </div>
            <div>
              <label className="label">Area</label>
              <input className="input" value={editLoc.area} onChange={(e) => setEditLoc({ ...editLoc, area: e.target.value })} />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="label">Latitude</label>
                <input type="number" step="any" className="input" value={editLoc.latitude ?? ""} onChange={(e) => setEditLoc({ ...editLoc, latitude: e.target.value })} />
              </div>
              <div>
                <label className="label">Longitude</label>
                <input type="number" step="any" className="input" value={editLoc.longitude ?? ""} onChange={(e) => setEditLoc({ ...editLoc, longitude: e.target.value })} />
              </div>
            </div>
            <label className="flex items-center gap-2 text-sm font-medium">
              <input type="checkbox" className="h-4 w-4 accent-brand-600" checked={editLoc.is_active} onChange={(e) => setEditLoc({ ...editLoc, is_active: e.target.checked })} />
              Active
            </label>
          </div>
        )}
      </Modal>

      {/* AI Model Modal */}
      <Modal
        open={Boolean(editModel)}
        onClose={() => setEditModel(null)}
        title={editModel?.id ? "Edit AI Model" : "Add AI Model"}
        footer={
          <>
            <button className="btn-secondary" onClick={() => setEditModel(null)}>Cancel</button>
            <button className="btn-primary" onClick={saveModel}>Save Model</button>
          </>
        }
      >
        {editModel && (
          <div className="space-y-4">
            <div>
              <label className="label">Model ID</label>
              <input className="input font-mono" placeholder="gemini-2.5-flash" value={editModel.model_id} onChange={(e) => setEditModel({ ...editModel, model_id: e.target.value })} />
            </div>
            <div>
              <label className="label">Display Name</label>
              <input className="input" placeholder="Gemini 2.5 Flash" value={editModel.display_name} onChange={(e) => setEditModel({ ...editModel, display_name: e.target.value })} />
            </div>
            <div>
              <label className="label">Sort Order</label>
              <input type="number" className="input" value={editModel.sort_order} onChange={(e) => setEditModel({ ...editModel, sort_order: Number(e.target.value || 10) })} />
            </div>
            <div className="flex gap-4">
              <label className="flex items-center gap-2 text-sm font-medium">
                <input type="checkbox" className="h-4 w-4 accent-brand-600" checked={editModel.is_active} onChange={(e) => setEditModel({ ...editModel, is_active: e.target.checked })} />
                Active
              </label>
              <label className="flex items-center gap-2 text-sm font-medium">
                <input type="checkbox" className="h-4 w-4 accent-brand-600" checked={editModel.is_default} onChange={(e) => setEditModel({ ...editModel, is_default: e.target.checked })} />
                Default Model
              </label>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
