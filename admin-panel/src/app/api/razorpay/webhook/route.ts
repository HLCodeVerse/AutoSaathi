import { NextRequest, NextResponse } from "next/server";
import { withTransaction } from "@/lib/db";
import { apiError } from "@/lib/api";
import {
  activateSubscriptionForPayment,
  computeHmacSha256Hex,
  getRazorpayConfig,
  timingSafeHexEquals,
} from "@/lib/razorpay";

export const dynamic = "force-dynamic";

interface RazorpayWebhookPayload {
  event?: string;
  payload?: {
    payment?: {
      entity?: {
        id?: string;
        order_id?: string;
        status?: string;
      };
    };
    order?: {
      entity?: {
        id?: string;
      };
    };
  };
}

export async function POST(req: NextRequest) {
  const rzp = getRazorpayConfig();
  if (!rzp || !rzp.webhookSecret) {
    return NextResponse.json(
      { error: "Razorpay webhook secret is not configured." },
      { status: 503 }
    );
  }

  const receivedSig = req.headers.get("x-razorpay-signature") || "";
  const rawBody = await req.text();
  const expectedSig = computeHmacSha256Hex(rawBody, rzp.webhookSecret);

  if (!timingSafeHexEquals(expectedSig, receivedSig)) {
    return NextResponse.json({ error: "Invalid webhook signature" }, { status: 400 });
  }

  try {
    const eventData = JSON.parse(rawBody) as RazorpayWebhookPayload;
    const eventType = eventData.event || "";
    if (eventType !== "payment.captured" && eventType !== "order.paid") {
      return NextResponse.json({ ok: true, ignored: true, event: eventType });
    }

    const orderId =
      eventData.payload?.payment?.entity?.order_id ||
      eventData.payload?.order?.entity?.id ||
      "";
    const paymentId = eventData.payload?.payment?.entity?.id || "";

    if (!orderId) {
      return NextResponse.json({ ok: true, ignored: true, reason: "no_order_id" });
    }

    const result = await withTransaction(async (client) => {
      const paymentRes = await client.query<{
        id: string;
        driver_id: string;
        status: string;
        plan_months: number;
        plan_code: string;
      }>(
        `SELECT id, driver_id, status, plan_months, plan_code
         FROM autosaathi.subscription_payments
         WHERE receipt_url = $1 OR utr = $2
         ORDER BY submitted_at DESC
         LIMIT 1
         FOR UPDATE`,
        [`razorpay:${orderId}`, orderId]
      );

      const payment = paymentRes.rows[0];
      if (!payment) {
        return { matched: false as const };
      }

      const activated = await activateSubscriptionForPayment(
        client,
        payment,
        paymentId || undefined
      );
      return { matched: true as const, ...activated };
    });

    return NextResponse.json({ ok: true, ...result });
  } catch (err) {
    return apiError(err, "Failed to process Razorpay webhook");
  }
}
