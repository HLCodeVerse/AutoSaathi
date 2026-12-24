"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { ArrowLeft, School, Bus, RefreshCw, Calendar } from "lucide-react";
import { Badge } from "@/components/ui/Badge";
import { EmptyState, DetailSkeleton } from "@/components/ui/EmptyState";
import { useToast } from "@/components/ui/Toast";
import { formatINR } from "@/lib/utils";

export default function SchoolDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { toast } = useToast();
  const [data, setData] = useState<{
    school: Record<string, any>;
    students: any[];
    holidays: any[];
  } | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await fetch(`/api/schools/${id}`);
      if (!res.ok) throw new Error();
      setData(await res.json());
    } catch {
      toast("error", "Could not load school details");
    } finally {
      setLoading(false);
    }
  }, [id, toast]);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) {
    return <DetailSkeleton />;
  }

  if (!data?.school) {
    return (
      <EmptyState
        title="School not found"
        action={<Link href="/schools" className="btn-blue">Back to Schools</Link>}
      />
    );
  }

  const sc = data.school;

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between gap-2">
        <Link href="/schools" className="btn-secondary text-xs">
          <ArrowLeft className="h-3.5 w-3.5" /> Back to Schools
        </Link>
        <button onClick={load} className="btn-cyan text-xs">
          <RefreshCw className="h-3.5 w-3.5" /> Refresh
        </button>
      </div>

      <div className="card-dark relative overflow-hidden p-6">
        <div className="pointer-events-none absolute -right-12 -top-12 h-44 w-44 rounded-full bg-orange-500/25 blur-3xl" />
        <div className="relative z-10 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4">
            <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-yellow-400 to-orange-500 text-zinc-950">
              <School className="h-7 w-7" />
            </div>
            <div>
              <h1 className="text-2xl font-extrabold text-white">{sc.name}</h1>
              <p className="mt-1 text-xs text-zinc-300">{sc.address || "No address provided"}</p>
            </div>
          </div>
          <Link href={`/drivers/${sc.driver_id}`} className="inline-flex items-center gap-2 rounded-xl bg-zinc-900 px-4 py-2.5 text-xs font-semibold text-yellow-400 hover:bg-zinc-800">
            <Bus className="h-4 w-4" />
            Driver: {sc.driver_name || "Unknown"}
          </Link>
        </div>
      </div>

      <div className="card overflow-hidden">
        <div className="border-b border-zinc-200 px-5 py-4 dark:border-zinc-800">
          <h2 className="text-base font-bold">Enrolled Students ({data.students.length})</h2>
        </div>
        {data.students.length === 0 ? (
          <div className="p-6"><EmptyState title="No students enrolled at this school" /></div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-zinc-50 dark:bg-zinc-900">
                <tr>
                  <th className="table-th">Student</th>
                  <th className="table-th">Class</th>
                  <th className="table-th">Pickup → Drop</th>
                  <th className="table-th">Guardian Phone</th>
                  <th className="table-th">Monthly Fee</th>
                  <th className="table-th text-right">Details</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-zinc-100 dark:divide-zinc-800">
                {data.students.map((st) => (
                  <tr key={st.id}>
                    <td className="table-td font-bold">{st.name}</td>
                    <td className="table-td text-xs">{st.student_class || "—"}</td>
                    <td className="table-td text-xs">{st.pickup_point || "—"} → {st.drop_point || "—"}</td>
                    <td className="table-td font-mono text-xs">{st.primary_phone || "—"}</td>
                    <td className="table-td font-mono font-semibold">{formatINR(st.monthly_fee_paise)}</td>
                    <td className="table-td text-right">
                      <Link href={`/students/${st.id}`} className="btn-cyan px-3 py-1 text-xs">View</Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="card p-5">
        <h2 className="mb-3 flex items-center gap-2 text-base font-bold">
          <Calendar className="h-4 w-4 text-orange-500" />
          School Holidays ({data.holidays.length})
        </h2>
        {data.holidays.length === 0 ? (
          <p className="text-xs text-zinc-400">No school-specific holidays recorded.</p>
        ) : (
          <div className="flex flex-wrap gap-2">
            {data.holidays.map((h) => (
              <div key={h.id} className="rounded-xl border border-zinc-200 px-3 py-2 text-xs dark:border-zinc-800">
                <span className="font-mono font-bold">{h.date}</span> — {h.reason || "Holiday"}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
