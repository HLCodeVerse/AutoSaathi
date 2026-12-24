import crypto from "crypto";
import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { queryOne } from "@/lib/db";
import { apiError } from "@/lib/api";
import {
  calculateAuthoritativeTotalPaise,
  getRazorpayConfig,
  verifySupabaseDriverToken,
} from "@/lib/razorpay";

export const dynamic = "force-dynamic";

const createOrderSchema = z.object({
  plan_code: z.string().trim().min(1).max(64),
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
    const parsed = createOrderSchema.safeParse(rawBody);
    if (!parsed.success) {
      return NextResponse.json(
        { error: "Invalid plan_code" },
        { status: 400 }
      );
    }

    const planCode = parsed.data.plan_code.toLowerCase();

    // Always look up authoritative plan price & GST % from the database (never trust client amounts)
    const plan = await queryOne<{
      code: string;
      name: string;
      price_paise: string | number;
      duration_days: number;
      is_active: boolean;
    }>(
      `SELECT code, name, price_paise, duration_days, is_active
       FROM autosaathi.subscription_plans
       WHERE LOWER(code) = $1 AND is_active = true
       LIMIT 1`,
      [planCode]
    );

    if (!plan) {
      return NextResponse.json(
        { error: "Selected subscription plan is not available." },
        { status: 404 }
      );
    }

    const planConfig = await queryOne<{
      gst_percent: string | number | null;
      owner_name: string | null;
    }>(`SELECT gst_percent, owner_name FROM autosaathi.plan_config WHERE id = 1`);

    const driver = await queryOne<{
      name: string | null;
      phone: string | null;
    }>(`SELECT name, phone FROM autosaathi.drivers WHERE id = $1 LIMIT 1`, [
      driverAuth.user.id,
    ]);

    const { basePaise, gstPaise, totalPaise } = calculateAuthoritativeTotalPaise(
      Number(plan.price_paise),
      Number(planConfig?.gst_percent ?? 0)
    );

    if (totalPaise < 100) {
      return NextResponse.json(
        { error: "Plan amount must be at least ₹1.00 for online payment." },
        { status: 400 }
      );
    }

    const durationDays = Math.max(1, Number(plan.duration_days || 30));
    const planMonths = Math.max(1, Math.floor((durationDays + 15) / 30));
    const paymentRowId = crypto.randomUUID();
    const receiptRef = `as_${paymentRowId.replace(/-/g, "").slice(0, 24)}`;

    const basicAuth = Buffer.from(`${rzp.keyId}:${rzp.keySecret}`).toString(
      "base64"
    );

    const rzpRes = await fetch("https://api.razorpay.com/v1/orders", {
      method: "POST",
      headers: {
        Authorization: `Basic ${basicAuth}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        amount: totalPaise,
        currency: "INR",
        receipt: receiptRef,
        notes: {
          driver_id: driverAuth.user.id,
          plan_code: plan.code,
          plan_months: String(planMonths),
          base_paise: String(basePaise),
          gst_paise: String(gstPaise),
        },
      }),
      cache: "no-store",
    });

    if (!rzpRes.ok) {
      const errText = await rzpRes.text().catch(() => "");
      console.error("[Razorpay Create Order Failed]", rzpRes.status, errText);
      return NextResponse.json(
        { error: "Could not initialize payment order with Razorpay." },
        { status: 502 }
      );
    }

    const order = (await rzpRes.json()) as {
      id: string;
      amount: number;
      currency: string;
    };

    if (!order?.id) {
      return NextResponse.json(
        { error: "Invalid order response from Razorpay." },
        { status: 502 }
      );
    }

    // Store pending payment keyed by order.id in utr column so verify/webhook can match atomically
    await queryOne(
      `INSERT INTO autosaathi.subscription_payments
         (id, driver_id, amount_paise, utr, status, plan_months, plan_code, receipt_url, submitted_at)
       VALUES ($1, $2, $3, $4, 'pending', $5, $6, $7, NOW())
       RETURNING id`,
      [
        paymentRowId,
        driverAuth.user.id,
        totalPaise,
        order.id,
        planMonths,
        plan.code,
        `razorpay:${order.id}`,
      ]
    );

    const merchantName = (planConfig?.owner_name || "AutoSaathi").trim() || "AutoSaathi";

    return NextResponse.json({
      key_id: rzp.keyId,
      order_id: order.id,
      amount_paise: order.amount,
      currency: order.currency || "INR",
      plan_code: plan.code,
      plan_name: plan.name,
      merchant_name: merchantName,
      description: `${plan.name} (${durationDays} days)`,
      driver_name: driver?.name || "",
      driver_email: driverAuth.user.email || "",
      driver_phone: driver?.phone || driverAuth.user.phone || "",
    });
  } catch (err) {
    return apiError(err, "Failed to create Razorpay order");
  }
}
