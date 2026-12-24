import { NextRequest, NextResponse } from "next/server";
import { queryOne } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export const dynamic = "force-dynamic";
export const revalidate = 0;

const DEFAULT_CONFIG = {
  id: 1,
  monthly_price_paise: 9900,
  trial_days: 3,
  grace_days: 3,
  owner_upi_id: "",
  owner_name: "AutoSaathi",
  owner_email: "",
  owner_phone: "",
  support_whatsapp: "",
  support_hours: "",
  payment_instructions: "",
  upi_qr_note: "AutoSaathi Subscription",
  gst_percent: 0,
  bank_account_name: "",
  bank_account_no: "",
  bank_ifsc: "",
  announcement_text: "",
  announcement_active: false,
  min_app_version_code: 1,
  maintenance_mode: false,
  maintenance_message:
    "AutoSaathi is under brief maintenance. Please try again shortly.",
  privacy_policy_url: "",
  terms_url: "",
  referral_bonus_days: 0,
  payment_api_url: "",
};

async function ensurePaymentApiUrlColumn(): Promise<void> {
  try {
    await queryOne(
      `ALTER TABLE autosaathi.plan_config
       ADD COLUMN IF NOT EXISTS payment_api_url text NOT NULL DEFAULT ''`
    );
  } catch {
    // Ignore if DB role lacks DDL permission; column can be added via SQL editor.
  }
}

function normalizePaymentApiUrl(raw: unknown): string {
  const s = String(raw ?? "").trim().replace(/^["']+|["']+$/g, "").replace(/\/+$/, "");
  if (!s) return "";
  if (s.startsWith("https://") || s.startsWith("http://localhost") || s.startsWith("http://10.0.2.2")) {
    return s;
  }
  return `https://${s}`;
}

export async function GET() {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const config = await queryOne<Record<string, unknown>>(
      `SELECT * FROM autosaathi.plan_config WHERE id = 1`
    );
    if (!config) {
      return NextResponse.json({ config: DEFAULT_CONFIG });
    }
    return NextResponse.json(
      {
        config: {
          ...DEFAULT_CONFIG,
          ...config,
          monthly_price_paise: Number(config.monthly_price_paise ?? 9900),
          gst_percent: Number(config.gst_percent ?? 0),
          trial_days: Number(config.trial_days ?? 3),
          grace_days: Number(config.grace_days ?? 3),
          min_app_version_code: Number(config.min_app_version_code ?? 1),
          referral_bonus_days: Number(config.referral_bonus_days ?? 0),
        },
      },
      { headers: { "Cache-Control": "no-store, max-age=0" } }
    );
  } catch (err) {
    return apiError(err, "Failed to load plan config");
  }
}

export async function PUT(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const b = await req.json();
    await ensurePaymentApiUrlColumn();
    const paymentApiUrl = normalizePaymentApiUrl(b.payment_api_url);
    const updated = await queryOne<Record<string, unknown>>(
      `UPDATE autosaathi.plan_config SET
         monthly_price_paise = GREATEST($1, 0),
         trial_days = GREATEST($2, 0),
         grace_days = GREATEST($3, 0),
         owner_upi_id = $4,
         owner_name = COALESCE(NULLIF($5, ''), 'AutoSaathi'),
         owner_email = $6,
         owner_phone = $7,
         support_whatsapp = $8,
         support_hours = $9,
         payment_instructions = $10,
         upi_qr_note = COALESCE(NULLIF($11, ''), 'AutoSaathi Subscription'),
         gst_percent = GREATEST($12, 0),
         bank_account_name = $13,
         bank_account_no = $14,
         bank_ifsc = UPPER($15),
         announcement_text = $16,
         announcement_active = $17,
         min_app_version_code = GREATEST($18, 1),
         maintenance_mode = $19,
         maintenance_message = $20,
         privacy_policy_url = $21,
         terms_url = $22,
         referral_bonus_days = GREATEST($23, 0),
         payment_api_url = $24,
         updated_at = NOW()
       WHERE id = 1
       RETURNING *`,
      [
        Number(b.monthly_price_paise ?? 9900),
        Number(b.trial_days ?? 3),
        Number(b.grace_days ?? 3),
        String(b.owner_upi_id ?? "").trim(),
        String(b.owner_name ?? "AutoSaathi").trim(),
        String(b.owner_email ?? "").trim(),
        String(b.owner_phone ?? "").trim(),
        String(b.support_whatsapp ?? "").trim(),
        String(b.support_hours ?? "").trim(),
        String(b.payment_instructions ?? "").trim(),
        String(b.upi_qr_note ?? "AutoSaathi Subscription").trim(),
        Number(b.gst_percent ?? 0),
        String(b.bank_account_name ?? "").trim(),
        String(b.bank_account_no ?? "").trim(),
        String(b.bank_ifsc ?? "").trim(),
        String(b.announcement_text ?? "").trim(),
        Boolean(b.announcement_active ?? false),
        Number(b.min_app_version_code ?? 1),
        Boolean(b.maintenance_mode ?? false),
        String(
          b.maintenance_message ??
            "AutoSaathi is under brief maintenance. Please try again shortly."
        ).trim(),
        String(b.privacy_policy_url ?? "").trim(),
        String(b.terms_url ?? "").trim(),
        Number(b.referral_bonus_days ?? 0),
        paymentApiUrl,
      ]
    );
    return NextResponse.json({
      config: updated
        ? {
            ...updated,
            monthly_price_paise: Number(updated.monthly_price_paise ?? 9900),
            gst_percent: Number(updated.gst_percent ?? 0),
          }
        : null,
    });
  } catch (err) {
    return apiError(err, "Failed to update plan config");
  }
}
