import { NextRequest, NextResponse } from "next/server";
import { query } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const status = (req.nextUrl.searchParams.get("status") || "all").trim();
    const params: unknown[] = [];
    const where: string[] = [];

    if (status && status !== "all") {
      params.push(status);
      where.push(`sp.status = $${params.length}`);
    }

    const whereClause = where.length ? `WHERE ${where.join(" AND ")}` : "";
    const payments = await query(
      `SELECT
        sp.id,
        sp.driver_id,
        sp.amount_paise::text,
        sp.utr,
        sp.status,
        sp.submitted_at,
        sp.reviewed_at,
        sp.plan_months,
        sp.plan_code,
        sp.receipt_url,
        COALESCE(d.name, 'Unknown') AS driver_name,
        COALESCE(d.phone, '') AS driver_phone,
        COALESCE(d.vehicle_no, '') AS vehicle_no,
        p.name AS plan_name
       FROM autosaathi.subscription_payments sp
       LEFT JOIN autosaathi.drivers d ON d.id = sp.driver_id
       LEFT JOIN autosaathi.subscription_plans p ON p.code = sp.plan_code
       ${whereClause}
       ORDER BY
         CASE WHEN sp.status = 'pending' THEN 0 ELSE 1 END,
         sp.submitted_at DESC`,
      params
    );

    return NextResponse.json({
      payments: payments.map((p) => ({
        ...p,
        amount_paise: Number((p as { amount_paise: string }).amount_paise),
      })),
    });
  } catch (err) {
    return apiError(err, "Failed to load subscription payments");
  }
}
