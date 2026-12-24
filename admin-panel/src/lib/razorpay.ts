import crypto from "crypto";
import type { PoolClient } from "pg";

export interface RazorpayConfig {
  keyId: string;
  keySecret: string;
  webhookSecret: string;
}

export function getRazorpayConfig(): RazorpayConfig | null {
  const keyId = (process.env.RAZORPAY_KEY_ID || "").trim();
  const keySecret = (process.env.RAZORPAY_KEY_SECRET || "").trim();
  const webhookSecret = (process.env.RAZORPAY_WEBHOOK_SECRET || "").trim();
  if (!keyId || !keySecret) return null;
  return { keyId, keySecret, webhookSecret };
}

export interface VerifiedDriverUser {
  id: string;
  email: string;
  phone: string;
}

/**
 * Verifies a driver's Supabase access token (Bearer JWT) directly against Supabase Auth.
 * Fails closed if SUPABASE_URL / SUPABASE_ANON_KEY are missing or the token is invalid.
 */
export async function verifySupabaseDriverToken(
  authHeader: string | null
): Promise<
  { user: VerifiedDriverUser; error: null } | { user: null; error: string; status: number }
> {
  if (!authHeader || !authHeader.toLowerCase().startsWith("bearer ")) {
    return { user: null, error: "Missing Authorization Bearer token", status: 401 };
  }
  const token = authHeader.slice(7).trim();
  if (!token) {
    return { user: null, error: "Empty Authorization token", status: 401 };
  }

  const supabaseUrl = (process.env.SUPABASE_URL || "").trim().replace(/\/+$/, "");
  const supabaseAnonKey = (process.env.SUPABASE_ANON_KEY || "").trim();
  if (!supabaseUrl || !supabaseAnonKey) {
    return {
      user: null,
      error: "Server authentication is not configured (missing SUPABASE_URL / SUPABASE_ANON_KEY).",
      status: 503,
    };
  }

  try {
    const res = await fetch(`${supabaseUrl}/auth/v1/user`, {
      method: "GET",
      headers: {
        apikey: supabaseAnonKey,
        Authorization: `Bearer ${token}`,
      },
      cache: "no-store",
    });

    if (!res.ok) {
      return { user: null, error: "Invalid or expired session token", status: 401 };
    }

    const data = (await res.json()) as {
      id?: string;
      email?: string;
      phone?: string;
    };
    if (!data?.id) {
      return { user: null, error: "Invalid user profile in token", status: 401 };
    }

    return {
      user: {
        id: data.id,
        email: data.email || "",
        phone: data.phone || "",
      },
      error: null,
    };
  } catch {
    return { user: null, error: "Could not verify driver session", status: 502 };
  }
}

export function computeHmacSha256Hex(payload: string, secret: string): string {
  return crypto.createHmac("sha256", secret).update(payload, "utf8").digest("hex");
}

export function timingSafeHexEquals(expectedHex: string, receivedHex: string): boolean {
  const cleanExpected = expectedHex.trim().toLowerCase();
  const cleanReceived = receivedHex.trim().toLowerCase();
  if (!cleanExpected || !cleanReceived || cleanExpected.length !== cleanReceived.length) {
    return false;
  }
  try {
    const a = Buffer.from(cleanExpected, "hex");
    const b = Buffer.from(cleanReceived, "hex");
    if (a.length === 0 || a.length !== b.length) return false;
    return crypto.timingSafeEqual(a, b);
  } catch {
    return false;
  }
}

export function calculateAuthoritativeTotalPaise(
  basePricePaise: number,
  gstPercent: number
): { basePaise: number; gstPaise: number; totalPaise: number } {
  const basePaise = Math.max(0, Math.round(basePricePaise));
  const safeGst = Math.max(0, Number.isFinite(gstPercent) ? gstPercent : 0);
  const gstPaise = safeGst > 0 ? Math.round((basePaise * safeGst) / 100) : 0;
  return {
    basePaise,
    gstPaise,
    totalPaise: basePaise + gstPaise,
  };
}

export interface ActivationResult {
  alreadyApproved: boolean;
  paidUntil: string;
  planCode: string;
  daysAdded: number;
}

/**
 * Atomically and idempotently approves a subscription payment and extends
 * autosaathi.subscriptions using the exact same rules as admin approval.
 */
export async function activateSubscriptionForPayment(
  client: PoolClient,
  payment: {
    id: string;
    driver_id: string;
    status: string;
    plan_months: number;
    plan_code: string;
  },
  razorpayPaymentId?: string
): Promise<ActivationResult> {
  const normalizedCode = (payment.plan_code || "").trim().toLowerCase() || "premium";

  if (payment.status === "approved") {
    const existingSub = await client.query<{ paid_until: string | null }>(
      `SELECT paid_until FROM autosaathi.subscriptions WHERE driver_id = $1`,
      [payment.driver_id]
    );
    return {
      alreadyApproved: true,
      paidUntil: existingSub.rows[0]?.paid_until || new Date().toISOString(),
      planCode: normalizedCode,
      daysAdded: 0,
    };
  }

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

  if (subRes.rows.length === 0) {
    await client.query(
      `INSERT INTO autosaathi.subscriptions (driver_id, trial_ends_at, paid_until, is_blocked, plan_code, updated_at)
       VALUES ($1, NOW(), $2, false, $3, NOW())`,
      [payment.driver_id, nextPaidUntil, normalizedCode]
    );
  } else {
    await client.query(
      `UPDATE autosaathi.subscriptions
       SET paid_until = $2,
           plan_code = $3,
           is_blocked = false,
           updated_at = NOW()
       WHERE driver_id = $1`,
      [payment.driver_id, nextPaidUntil, normalizedCode]
    );
  }

  if (razorpayPaymentId) {
    await client.query(
      `UPDATE autosaathi.subscription_payments
       SET status = 'approved',
           utr = $2,
           reviewed_at = NOW()
       WHERE id = $1`,
      [payment.id, razorpayPaymentId]
    );
  } else {
    await client.query(
      `UPDATE autosaathi.subscription_payments
       SET status = 'approved',
           reviewed_at = NOW()
       WHERE id = $1`,
      [payment.id]
    );
  }

  return {
    alreadyApproved: false,
    paidUntil: nextPaidUntil,
    planCode: normalizedCode,
    daysAdded: daysToAdd,
  };
}
