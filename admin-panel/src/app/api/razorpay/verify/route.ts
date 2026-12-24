import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { withTransaction } from "@/lib/db";
import { apiError } from "@/lib/api";
import {
  activateSubscriptionForPayment,
  computeHmacSha256Hex,
  getRazorpayConfig,
  timingSafeHexEquals,
  verifySupabaseDriverToken,
} from "@/lib/razorpay";

export const dynamic = "force-dynamic";

const verifySchema = z.object({
  razorpay_order_id: z.string().trim().min(5).max(128),
  razorpay_payment_id: z.string().trim().min(5).max(128),
  razorpay_signature: z.string().trim().min(10).max(256),
});

export async function POST(req: NextRequest) {
  const driverAuth = await verifySupabaseDriverToken(
    req.headers.get("authorization")
  );
  if (driverAuth.error || !driverAuth.user) {
    return NextResponse.json(
      { error: driverAuth.error || "Unauthorized" },
      { status: driverAuth.status || 401 }
    );
  }

  const rzp = getRazorpayConfig();
  if (!rzp) {
    return NextResponse.json(
      { error: "Razorpay is not configured on the server yet." },
      { status: 503 }
    );
  }

  try {
    const rawBody = await req.json();
    const parsed = verifySchema.safeParse(rawBody);
    if (!parsed.success) {
      return NextResponse.json(
        { error: "Missing or invalid payment verification fields." },
        { status: 400 }
      );
    }

    const { razorpay_order_id, razorpay_payment_id, razorpay_signature } =
      parsed.data;

    const expectedSignature = computeHmacSha256Hex(
      `${razorpay_order_id}|${razorpay_payment_id}`,
      rzp.keySecret
    );

    if (!timingSafeHexEquals(expectedSignature, razorpay_signature)) {
      return NextResponse.json(
        { error: "Invalid payment signature. Payment was not verified." },
        { status: 400 }
      );
    }

    const outcome = await withTransaction(async (client) => {
      const paymentRes = await client.query<{
        id: string;
        driver_id: string;
        status: string;
        plan_months: number;
        plan_code: string;
      }>(
        `SELECT id, driver_id, status, plan_months, plan_code
         FROM autosaathi.subscription_payments
         WHERE (receipt_url = $1 OR utr = $2 OR utr = $3)
           AND driver_id = $4
         ORDER BY submitted_at DESC
         LIMIT 1
         FOR UPDATE`,
        [
          `razorpay:${razorpay_order_id}`,
          razorpay_order_id,
          razorpay_payment_id,
          driverAuth.user!.id,
        ]
      );

      const payment = paymentRes.rows[0];
      if (!payment) {
        return { notFound: true as const };
      }

      const activated = await activateSubscriptionForPayment(
        client,
        payment,
        razorpay_payment_id
      );

      return {
        notFound: false as const,
        ...activated,
      };
    });

    if (outcome.notFound) {
      return NextResponse.json(
        { error: "Matching payment order not found for this account." },
        { status: 404 }
      );
    }

    return NextResponse.json({
      ok: true,
      status: "approved",
      payment_id: razorpay_payment_id,
      order_id: razorpay_order_id,
      paid_until: outcome.paidUntil,
      plan_code: outcome.planCode,
      days_added: outcome.daysAdded,
      already_approved: outcome.alreadyApproved,
    });
  } catch (err) {
    return apiError(err, "Failed to verify Razorpay payment");
  }
}
