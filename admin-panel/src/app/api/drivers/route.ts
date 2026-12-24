import { NextRequest, NextResponse } from "next/server";
import { query } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const search = (req.nextUrl.searchParams.get("search") || "").trim();
    const status = (req.nextUrl.searchParams.get("status") || "all").trim();

    const params: unknown[] = [];
    const where: string[] = ["d.deleted_at IS NULL"];

    if (search) {
      params.push(`%${search}%`);
      const idx = params.length;
      where.push(
        `(d.name ILIKE $${idx} OR d.phone ILIKE $${idx} OR d.vehicle_no ILIKE $${idx} OR d.upi_id ILIKE $${idx})`
      );
    }

    if (status === "blocked") {
      where.push(`s.is_blocked = true`);
    } else if (status === "active") {
      where.push(`COALESCE(s.is_blocked, false) = false AND s.paid_until > NOW()`);
    } else if (status === "trial") {
      where.push(
        `COALESCE(s.is_blocked, false) = false AND (s.paid_until IS NULL OR s.paid_until <= NOW()) AND s.trial_ends_at > NOW()`
      );
    } else if (status === "expired") {
      where.push(
        `COALESCE(s.is_blocked, false) = false AND (s.paid_until IS NULL OR s.paid_until <= NOW()) AND (s.trial_ends_at IS NULL OR s.trial_ends_at <= NOW())`
      );
    }

    const rows = await query<{
      id: string;
      name: string;
      phone: string;
      vehicle_no: string;
      upi_id: string;
      language: string;
      created_at: string;
      updated_at: string;
      plan_code: string | null;
      trial_ends_at: string | null;
      paid_until: string | null;
      is_blocked: boolean | null;
      student_count: string;
      school_count: string;
      collected_paise: string;
      expense_paise: string;
    }>(
      `SELECT
        d.id,
        d.name,
        d.phone,
        d.vehicle_no,
        d.upi_id,
        d.language,
        d.created_at::text,
        d.updated_at::text,
        s.plan_code,
        s.trial_ends_at,
        s.paid_until,
        s.is_blocked,
        (SELECT COUNT(*) FROM autosaathi.students st WHERE st.driver_id = d.id AND st.deleted_at IS NULL)::text AS student_count,
        (SELECT COUNT(*) FROM autosaathi.schools sc WHERE sc.driver_id = d.id AND sc.deleted_at IS NULL)::text AS school_count,
        (SELECT COALESCE(SUM(p.amount_paise), 0) FROM autosaathi.payments p WHERE p.driver_id = d.id AND p.deleted_at IS NULL)::text AS collected_paise,
        (SELECT COALESCE(SUM(e.amount_paise), 0) FROM autosaathi.expenses e WHERE e.driver_id = d.id AND e.deleted_at IS NULL)::text AS expense_paise
       FROM autosaathi.drivers d
       LEFT JOIN autosaathi.subscriptions s ON s.driver_id = d.id
       WHERE ${where.join(" AND ")}
       ORDER BY d.created_at DESC
       LIMIT 250`,
      params
    );

    return NextResponse.json({
      drivers: rows.map((r) => ({
        ...r,
        student_count: Number(r.student_count),
        school_count: Number(r.school_count),
        collected_paise: Number(r.collected_paise),
        expense_paise: Number(r.expense_paise),
      })),
    });
  } catch (err) {
    return apiError(err, "Failed to load drivers");
  }
}
