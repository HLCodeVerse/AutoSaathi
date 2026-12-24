import { NextRequest, NextResponse } from "next/server";
import { query } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const type = (req.nextUrl.searchParams.get("type") || "all").trim();
    const search = (req.nextUrl.searchParams.get("search") || "").trim().toLowerCase();

    const [feePayments, subPayments, expenses] = await Promise.all([
      query<{
        id: string;
        date: string;
        amount_paise: string;
        reference: string;
        method: string;
        status: string;
        party: string;
        driver_id: string;
        driver_name: string;
        note: string;
      }>(`
        SELECT
          p.id,
          p.paid_on AS date,
          p.amount_paise::text,
          p.receipt_no AS reference,
          p.mode AS method,
          'completed' AS status,
          COALESCE(st.name, 'Student') AS party,
          p.driver_id,
          COALESCE(d.name, 'Unknown') AS driver_name,
          p.note
        FROM autosaathi.payments p
        LEFT JOIN autosaathi.fee_invoices i ON i.id = p.invoice_id
        LEFT JOIN autosaathi.students st ON st.id = i.student_id
        LEFT JOIN autosaathi.drivers d ON d.id = p.driver_id
        WHERE p.deleted_at IS NULL
        ORDER BY p.paid_on DESC, p.created_at DESC
        LIMIT 250
      `),
      query<{
        id: string;
        date: string;
        amount_paise: string;
        reference: string;
        method: string;
        status: string;
        party: string;
        driver_id: string;
        driver_name: string;
        note: string;
      }>(`
        SELECT
          sp.id,
          TO_CHAR(sp.submitted_at, 'YYYY-MM-DD') AS date,
          sp.amount_paise::text,
          sp.utr AS reference,
          'UPI' AS method,
          sp.status,
          (sp.plan_code || ' (' || sp.plan_months || ' mo)') AS party,
          sp.driver_id,
          COALESCE(d.name, 'Unknown') AS driver_name,
          '' AS note
        FROM autosaathi.subscription_payments sp
        LEFT JOIN autosaathi.drivers d ON d.id = sp.driver_id
        ORDER BY sp.submitted_at DESC
        LIMIT 250
      `),
      query<{
        id: string;
        date: string;
        amount_paise: string;
        reference: string;
        method: string;
        status: string;
        party: string;
        driver_id: string;
        driver_name: string;
        note: string;
      }>(`
        SELECT
          e.id,
          e.date,
          e.amount_paise::text,
          ('EXP-' || UPPER(LEFT(e.id::text, 6))) AS reference,
          e.category AS method,
          'recorded' AS status,
          INITCAP(e.category) AS party,
          e.driver_id,
          COALESCE(d.name, 'Unknown') AS driver_name,
          e.note
        FROM autosaathi.expenses e
        LEFT JOIN autosaathi.drivers d ON d.id = e.driver_id
        WHERE e.deleted_at IS NULL
        ORDER BY e.date DESC, e.created_at DESC
        LIMIT 250
      `),
    ]);

    const combined = [
      ...feePayments.map((r) => ({
        ...r,
        type: "fee_payment" as const,
        direction: "in" as const,
        amount_paise: Number(r.amount_paise),
      })),
      ...subPayments.map((r) => ({
        ...r,
        type: "subscription" as const,
        direction: "in" as const,
        amount_paise: Number(r.amount_paise),
      })),
      ...expenses.map((r) => ({
        ...r,
        type: "expense" as const,
        direction: "out" as const,
        amount_paise: Number(r.amount_paise),
      })),
    ];

    const filtered = combined
      .filter((t) => (type === "all" ? true : t.type === type))
      .filter((t) => {
        if (!search) return true;
        return (
          t.reference.toLowerCase().includes(search) ||
          t.party.toLowerCase().includes(search) ||
          t.driver_name.toLowerCase().includes(search) ||
          t.note.toLowerCase().includes(search) ||
          t.method.toLowerCase().includes(search)
        );
      })
      .sort((a, b) => (a.date < b.date ? 1 : a.date > b.date ? -1 : 0));

    const totals = combined.reduce(
      (acc, t) => {
        if (t.type === "fee_payment") acc.feePaise += t.amount_paise;
        if (t.type === "subscription" && t.status === "approved") {
          acc.subPaise += t.amount_paise;
        }
        if (t.type === "expense") acc.expensePaise += t.amount_paise;
        return acc;
      },
      { feePaise: 0, subPaise: 0, expensePaise: 0 }
    );

    return NextResponse.json({ transactions: filtered, totals });
  } catch (err) {
    return apiError(err, "Failed to load transactions");
  }
}
