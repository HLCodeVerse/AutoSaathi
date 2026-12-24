import { NextRequest, NextResponse } from "next/server";
import { withTransaction, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function PATCH(
  req: NextRequest,
  context: { params: Promise<{ id: string }> }
) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const { id } = await context.params;
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid payment UUID" }, { status: 400 });
  }

  try {
    const body = await req.json();
    const action = body.action as "approve" | "reject";
    if (action !== "approve" && action !== "reject") {
      return NextResponse.json(
        { error: "action must be 'approve' or 'reject'" },
        { status: 400 }
      );
    }

    const result = await withTransaction(async (client) => {
      const paymentRes = await client.query<{
        id: string;
        driver_id: string;
        status: string;
        plan_months: number;
        plan_code: string;
      }>(`SELECT * FROM autosaathi.subscription_payments WHERE id = $1 FOR UPDATE`, [
        id,
      ]);

      const payment = paymentRes.rows[0];
      if (!payment) {
        return { notFound: true as const };
      }

      if (action === "reject") {
        await client.query(
          `UPDATE autosaathi.subscription_payments
           SET status = 'rejected', reviewed_at = NOW()
           WHERE id = $1`,
          [id]
        );
        return { notFound: false as const, status: "rejected", message: "Rejected" };
      }

      if (payment.status === "approved") {
        return {
          notFound: false as const,
          status: "approved",
          message: "Already approved",
        };
      }

      // Match autosaathi.admin_approve_payment logic:
      // 1. Prefer subscription_plans.duration_days for matched plan_code
      // 2. Extend from GREATEST(now, paid_until, trial_ends_at)
      const normalizedCode = (payment.plan_code || "").trim().toLowerCase();
      const planRes = await client.query<{ duration_days: number }>(
        `SELECT duration_days FROM autosaathi.subscription_plans WHERE code = $1`,
        [normalizedCode]
      );
      const planDays = planRes.rows[0]?.duration_days;
      const daysToAdd =
        planDays && planDays > 0
          ? planDays
          : Math.max(1, Number(payment.plan_months || 1)) * 30;

      const subRes = await client.query<{
        paid_until: string | null;
        trial_ends_at: string | null;
      }>(
        `SELECT paid_until, trial_ends_at FROM autosaathi.subscriptions WHERE driver_id = $1 FOR UPDATE`,
        [payment.driver_id]
      );

      let baseMs = Date.now();
      if (subRes.rows[0]?.paid_until) {
        baseMs = Math.max(baseMs, new Date(subRes.rows[0].paid_until).getTime());
      }
      if (subRes.rows[0]?.trial_ends_at) {
        baseMs = Math.max(baseMs, new Date(subRes.rows[0].trial_ends_at).getTime());
      }
      const nextPaidUntil = new Date(baseMs + daysToAdd * 86400000).toISOString();
      const finalPlanCode = normalizedCode || "premium";

      if (subRes.rows.length === 0) {
        await client.query(
          `INSERT INTO autosaathi.subscriptions (driver_id, trial_ends_at, paid_until, is_blocked, plan_code, updated_at)
           VALUES ($1, NOW(), $2, false, $3, NOW())`,
          [payment.driver_id, nextPaidUntil, finalPlanCode]
        );
      } else {
        await client.query(
          `UPDATE autosaathi.subscriptions
           SET paid_until = $2,
               plan_code = $3,
               is_blocked = false,
               updated_at = NOW()
           WHERE driver_id = $1`,
          [payment.driver_id, nextPaidUntil, finalPlanCode]
        );
      }

      await client.query(
        `UPDATE autosaathi.subscription_payments
         SET status = 'approved', reviewed_at = NOW()
         WHERE id = $1`,
        [id]
      );

      return {
        notFound: false as const,
        status: "approved",
        paidUntil: nextPaidUntil,
        planCode: finalPlanCode,
        daysAdded: daysToAdd,
      };
    });

    if (result.notFound) {
      return NextResponse.json({ error: "Payment not found" }, { status: 404 });
    }

    return NextResponse.json({ ok: true, ...result });
  } catch (err) {
    return apiError(err, "Failed to review subscription payment");
  }
}
