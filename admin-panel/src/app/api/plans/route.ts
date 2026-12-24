import { NextRequest, NextResponse } from "next/server";
import { query, queryOne } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET() {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const plans = await query(
      `SELECT * FROM autosaathi.subscription_plans ORDER BY sort_order ASC, code ASC`
    );
    return NextResponse.json({
      plans: plans.map((p) => ({
        ...p,
        price_paise: Number((p as { price_paise: string }).price_paise),
      })),
    });
  } catch (err) {
    return apiError(err, "Failed to load plans");
  }
}

export async function POST(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const code = String(body.code || "").trim().toLowerCase().replace(/[^a-z0-9_-]/g, "");
    const name = String(body.name || "").trim();
    if (!code || !name) {
      return NextResponse.json(
        { error: "Plan code and name are required." },
        { status: 400 }
      );
    }

    const plan = await queryOne(
      `INSERT INTO autosaathi.subscription_plans (
        code, name, description, price_paise, duration_days, badge, max_students,
        allow_ai, allow_route_map, allow_reports, allow_qr_share, allow_cloud_sync,
        allow_backup, features, is_active, sort_order, updated_at
      ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14::jsonb,$15,$16,NOW())
      ON CONFLICT (code) DO UPDATE SET
        name = EXCLUDED.name,
        description = EXCLUDED.description,
        price_paise = EXCLUDED.price_paise,
        duration_days = EXCLUDED.duration_days,
        badge = EXCLUDED.badge,
        max_students = EXCLUDED.max_students,
        allow_ai = EXCLUDED.allow_ai,
        allow_route_map = EXCLUDED.allow_route_map,
        allow_reports = EXCLUDED.allow_reports,
        allow_qr_share = EXCLUDED.allow_qr_share,
        allow_cloud_sync = EXCLUDED.allow_cloud_sync,
        allow_backup = EXCLUDED.allow_backup,
        features = EXCLUDED.features,
        is_active = EXCLUDED.is_active,
        sort_order = EXCLUDED.sort_order,
        updated_at = NOW()
      RETURNING *`,
      [
        code,
        name,
        body.description ?? "",
        Number(body.price_paise ?? 9900),
        Number(body.duration_days ?? 30),
        body.badge ?? "",
        Number(body.max_students ?? 0),
        Boolean(body.allow_ai ?? true),
        Boolean(body.allow_route_map ?? true),
        Boolean(body.allow_reports ?? true),
        Boolean(body.allow_qr_share ?? true),
        Boolean(body.allow_cloud_sync ?? true),
        Boolean(body.allow_backup ?? true),
        JSON.stringify(Array.isArray(body.features) ? body.features : []),
        Boolean(body.is_active ?? true),
        Number(body.sort_order ?? 10),
      ]
    );

    return NextResponse.json({ plan }, { status: 201 });
  } catch (err) {
    return apiError(err, "Failed to save plan");
  }
}

export async function PATCH(req: NextRequest) {
  return POST(req);
}

export async function PUT(req: NextRequest) {
  return POST(req);
}

export async function DELETE(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const code = (req.nextUrl.searchParams.get("code") || "").trim();
  if (!code) {
    return NextResponse.json({ error: "code is required" }, { status: 400 });
  }
  try {
    await query(`DELETE FROM autosaathi.subscription_plans WHERE code = $1`, [code]);
    return NextResponse.json({ ok: true });
  } catch (err) {
    return apiError(err, "Failed to delete plan");
  }
}
