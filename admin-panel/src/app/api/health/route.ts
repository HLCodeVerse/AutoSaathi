import { NextResponse } from "next/server";
import { queryOne } from "@/lib/db";

export async function GET() {
  try {
    const start = Date.now();
    const row = await queryOne<{ now: string; pending: string }>(
      `SELECT NOW()::text AS now,
              (SELECT COUNT(*)::text FROM autosaathi.subscription_payments WHERE status = 'pending') AS pending`
    );
    return NextResponse.json({
      ok: true,
      latencyMs: Date.now() - start,
      serverTime: row?.now,
      pendingPayments: Number(row?.pending ?? 0),
    });
  } catch (err) {
    return NextResponse.json(
      { ok: false, error: (err as Error).message },
      { status: 500 }
    );
  }
}
