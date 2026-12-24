import { NextResponse } from "next/server";
import { getRazorpayConfig } from "@/lib/razorpay";

export const dynamic = "force-dynamic";

export async function GET() {
  const configured = Boolean(getRazorpayConfig());
  return NextResponse.json(
    {
      ok: true,
      razorpay_configured: configured,
    },
    { headers: { "Cache-Control": "no-store, max-age=0" } }
  );
}
