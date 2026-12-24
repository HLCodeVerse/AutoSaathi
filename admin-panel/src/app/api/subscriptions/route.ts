import { NextRequest, NextResponse } from "next/server";
import { query, queryOne, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET() {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const subscriptions = await query(
      `SELECT
        s.driver_id,
        s.trial_ends_at,
        s.paid_until,
        s.is_blocked,
        s.plan_code,
        s.updated_at,
        COALESCE(d.name, 'Unnamed Driver') AS driver_name,
        COALESCE(d.phone, '') AS driver_phone,
        COALESCE(d.vehicle_no, '') AS vehicle_no,
        p.name AS plan_name
       FROM autosaathi.subscriptions s
       LEFT JOIN autosaathi.drivers d ON d.id = s.driver_id
       LEFT JOIN autosaathi.subscription_plans p ON p.code = s.plan_code
       ORDER BY s.updated_at DESC`
    );
    return NextResponse.json({ subscriptions });
  } catch (err) {
    return apiError(err, "Failed to load subscriptions");
  }
}

export async function PATCH(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const driverId = String(body.driver_id || "");
    if (!isValidUuid(driverId)) {
      return NextResponse.json({ error: "Invalid driver_id" }, { status: 400 });
    }

    // Quick extend trial matching autosaathi.admin_extend_driver_trial(driver_id, days)
    if (body.extend_trial_days && Number(body.extend_trial_days) > 0) {
      const days = Math.max(1, Math.floor(Number(body.extend_trial_days)));
      const extended = await queryOne(
        `UPDATE autosaathi.subscriptions
         SET trial_ends_at = GREATEST(NOW(), trial_ends_at) + make_interval(days => $2),
             updated_at = NOW()
         WHERE driver_id = $1
         RETURNING *`,
        [driverId, days]
      );
      if (!extended) {
        return NextResponse.json({ error: "Subscription not found" }, { status: 404 });
      }
      return NextResponse.json({ subscription: extended });
    }

    const existing = await queryOne<{
      trial_ends_at: string;
      paid_until: string | null;
      is_blocked: boolean;
      plan_code: string;
    }>(`SELECT * FROM autosaathi.subscriptions WHERE driver_id = $1`, [
      driverId,
    ]);

    if (!existing) {
      const trialEnds =
        body.trial_ends_at ||
        new Date(Date.now() + 3 * 86400000).toISOString();
      const inserted = await queryOne(
        `INSERT INTO autosaathi.subscriptions (driver_id, trial_ends_at, paid_until, is_blocked, plan_code, updated_at)
         VALUES ($1, $2, $3, $4, $5, NOW())
         RETURNING *`,
        [
          driverId,
          trialEnds,
          body.paid_until || null,
          Boolean(body.is_blocked ?? false),
          body.plan_code || "premium",
        ]
      );
      return NextResponse.json({ subscription: inserted });
    }

    const updated = await queryOne(
      `UPDATE autosaathi.subscriptions
       SET trial_ends_at = $2,
           paid_until = $3,
           is_blocked = $4,
           plan_code = $5,
           updated_at = NOW()
       WHERE driver_id = $1
       RETURNING *`,
      [
        driverId,
        body.trial_ends_at ?? existing.trial_ends_at,
        body.paid_until !== undefined ? body.paid_until || null : existing.paid_until,
        body.is_blocked !== undefined ? Boolean(body.is_blocked) : existing.is_blocked,
        body.plan_code ?? existing.plan_code,
      ]
    );
    return NextResponse.json({ subscription: updated });
  } catch (err) {
    return apiError(err, "Failed to update subscription");
  }
}
