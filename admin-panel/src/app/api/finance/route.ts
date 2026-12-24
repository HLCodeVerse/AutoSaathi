import { NextRequest, NextResponse } from "next/server";
import crypto from "crypto";
import { query, queryOne, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const resource = req.nextUrl.searchParams.get("resource") || "summary";

    if (resource === "invoices") {
      const invoices = await query(
        `SELECT i.*, i.amount_paise::text, i.discount_paise::text,
                COALESCE(st.name, '') AS student_name,
                COALESCE(d.name, '') AS driver_name,
                (SELECT COALESCE(SUM(p.amount_paise), 0) FROM autosaathi.payments p WHERE p.invoice_id = i.id AND p.deleted_at IS NULL)::text AS paid_paise
         FROM autosaathi.fee_invoices i
         LEFT JOIN autosaathi.students st ON st.id = i.student_id
         LEFT JOIN autosaathi.drivers d ON d.id = i.driver_id
         WHERE i.deleted_at IS NULL
         ORDER BY i.month DESC, i.created_at DESC
         LIMIT 250`
      );
      return NextResponse.json({
        invoices: invoices.map((r) => ({
          ...r,
          amount_paise: Number((r as { amount_paise: string }).amount_paise),
          discount_paise: Number((r as { discount_paise: string }).discount_paise),
          paid_paise: Number((r as { paid_paise: string }).paid_paise),
        })),
      });
    }

    if (resource === "payments") {
      const payments = await query(
        `SELECT p.*, p.amount_paise::text,
                i.month AS invoice_month,
                COALESCE(st.name, '') AS student_name,
                COALESCE(d.name, '') AS driver_name
         FROM autosaathi.payments p
         LEFT JOIN autosaathi.fee_invoices i ON i.id = p.invoice_id
         LEFT JOIN autosaathi.students st ON st.id = i.student_id
         LEFT JOIN autosaathi.drivers d ON d.id = p.driver_id
         WHERE p.deleted_at IS NULL
         ORDER BY p.paid_on DESC, p.created_at DESC
         LIMIT 250`
      );
      return NextResponse.json({
        payments: payments.map((r) => ({
          ...r,
          amount_paise: Number((r as { amount_paise: string }).amount_paise),
        })),
      });
    }

    if (resource === "expenses") {
      const expenses = await query(
        `SELECT e.*, e.amount_paise::text,
                COALESCE(d.name, '') AS driver_name
         FROM autosaathi.expenses e
         LEFT JOIN autosaathi.drivers d ON d.id = e.driver_id
         WHERE e.deleted_at IS NULL
         ORDER BY e.date DESC, e.created_at DESC
         LIMIT 250`
      );
      return NextResponse.json({
        expenses: expenses.map((r) => ({
          ...r,
          amount_paise: Number((r as { amount_paise: string }).amount_paise),
        })),
      });
    }

    const summary = await queryOne<{
      invoiced: string;
      collected: string;
      expenses: string;
      invoice_count: string;
      payment_count: string;
      expense_count: string;
    }>(`
      SELECT
        (SELECT COALESCE(SUM(GREATEST(amount_paise - discount_paise, 0)), 0) FROM autosaathi.fee_invoices WHERE deleted_at IS NULL)::text AS invoiced,
        (SELECT COALESCE(SUM(amount_paise), 0) FROM autosaathi.payments WHERE deleted_at IS NULL)::text AS collected,
        (SELECT COALESCE(SUM(amount_paise), 0) FROM autosaathi.expenses WHERE deleted_at IS NULL)::text AS expenses,
        (SELECT COUNT(*) FROM autosaathi.fee_invoices WHERE deleted_at IS NULL)::text AS invoice_count,
        (SELECT COUNT(*) FROM autosaathi.payments WHERE deleted_at IS NULL)::text AS payment_count,
        (SELECT COUNT(*) FROM autosaathi.expenses WHERE deleted_at IS NULL)::text AS expense_count
    `);
    return NextResponse.json({
      summary: {
        invoicedPaise: Number(summary?.invoiced ?? 0),
        collectedPaise: Number(summary?.collected ?? 0),
        expensesPaise: Number(summary?.expenses ?? 0),
        invoiceCount: Number(summary?.invoice_count ?? 0),
        paymentCount: Number(summary?.payment_count ?? 0),
        expenseCount: Number(summary?.expense_count ?? 0),
      },
    });
  } catch (err) {
    return apiError(err, "Failed to load finance data");
  }
}

export async function POST(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const resource = body.resource;
    const now = Date.now();
    const id = crypto.randomUUID();

    if (resource === "expense") {
      if (!isValidUuid(body.driver_id || "")) {
        return NextResponse.json({ error: "driver_id is required" }, { status: 400 });
      }
      const row = await queryOne(
        `INSERT INTO autosaathi.expenses (id, driver_id, date, category, amount_paise, note, created_at, updated_at, version)
         VALUES ($1,$2,$3,$4,$5,$6,$7,$7,1) RETURNING *`,
        [
          id,
          body.driver_id,
          body.date || new Date().toISOString().slice(0, 10),
          body.category || "fuel",
          Math.max(0, Number(body.amount_paise ?? 0)),
          String(body.note || "").trim(),
          now,
        ]
      );
      return NextResponse.json({ expense: row }, { status: 201 });
    }

    if (resource === "invoice") {
      if (!isValidUuid(body.driver_id || "") || !isValidUuid(body.student_id || "")) {
        return NextResponse.json(
          { error: "driver_id and student_id are required" },
          { status: 400 }
        );
      }
      const row = await queryOne(
        `INSERT INTO autosaathi.fee_invoices (id, driver_id, student_id, month, amount_paise, discount_paise, note, created_at, updated_at, version)
         VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$8,1) RETURNING *`,
        [
          id,
          body.driver_id,
          body.student_id,
          body.month || new Date().toISOString().slice(0, 7),
          Math.max(0, Number(body.amount_paise ?? 0)),
          Math.max(0, Number(body.discount_paise ?? 0)),
          String(body.note || "").trim(),
          now,
        ]
      );
      return NextResponse.json({ invoice: row }, { status: 201 });
    }

    if (resource === "payment") {
      if (!isValidUuid(body.driver_id || "") || !isValidUuid(body.invoice_id || "")) {
        return NextResponse.json(
          { error: "driver_id and invoice_id are required" },
          { status: 400 }
        );
      }
      const receiptNo =
        String(body.receipt_no || "").trim() ||
        `AS-${Date.now().toString().slice(-8)}`;
      const row = await queryOne(
        `INSERT INTO autosaathi.payments (id, driver_id, invoice_id, amount_paise, mode, paid_on, receipt_no, note, created_at, updated_at, version)
         VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$9,1) RETURNING *`,
        [
          id,
          body.driver_id,
          body.invoice_id,
          Math.max(1, Number(body.amount_paise ?? 100)),
          body.mode === "UPI" ? "UPI" : "cash",
          body.paid_on || new Date().toISOString().slice(0, 10),
          receiptNo,
          String(body.note || "").trim(),
          now,
        ]
      );
      return NextResponse.json({ payment: row }, { status: 201 });
    }

    return NextResponse.json({ error: "Unknown resource" }, { status: 400 });
  } catch (err) {
    return apiError(err, "Failed to create finance record");
  }
}

export async function PATCH(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const resource = body.resource;
    const id = String(body.id || "");
    if (!isValidUuid(id)) {
      return NextResponse.json({ error: "Invalid id" }, { status: 400 });
    }
    const now = Date.now();

    if (resource === "expense") {
      const row = await queryOne(
        `UPDATE autosaathi.expenses
         SET date = COALESCE($2, date),
             category = COALESCE($3, category),
             amount_paise = COALESCE($4, amount_paise),
             note = COALESCE($5, note),
             updated_at = $6, version = version + 1,
             sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
         WHERE id = $1 RETURNING *`,
        [
          id,
          body.date ?? null,
          body.category ?? null,
          body.amount_paise !== undefined ? Math.max(0, Number(body.amount_paise)) : null,
          body.note ?? null,
          now,
        ]
      );
      return NextResponse.json({ expense: row });
    }

    if (resource === "invoice") {
      const row = await queryOne(
        `UPDATE autosaathi.fee_invoices
         SET month = COALESCE($2, month),
             amount_paise = COALESCE($3, amount_paise),
             discount_paise = COALESCE($4, discount_paise),
             note = COALESCE($5, note),
             updated_at = $6, version = version + 1,
             sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
         WHERE id = $1 RETURNING *`,
        [
          id,
          body.month ?? null,
          body.amount_paise !== undefined ? Math.max(0, Number(body.amount_paise)) : null,
          body.discount_paise !== undefined ? Math.max(0, Number(body.discount_paise)) : null,
          body.note ?? null,
          now,
        ]
      );
      return NextResponse.json({ invoice: row });
    }

    if (resource === "payment") {
      const row = await queryOne(
        `UPDATE autosaathi.payments
         SET amount_paise = COALESCE($2, amount_paise),
             mode = COALESCE($3, mode),
             paid_on = COALESCE($4, paid_on),
             note = COALESCE($5, note),
             updated_at = $6, version = version + 1,
             sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
         WHERE id = $1 RETURNING *`,
        [
          id,
          body.amount_paise !== undefined ? Math.max(1, Number(body.amount_paise)) : null,
          body.mode === "UPI" || body.mode === "cash" ? body.mode : null,
          body.paid_on ?? null,
          body.note ?? null,
          now,
        ]
      );
      return NextResponse.json({ payment: row });
    }

    return NextResponse.json({ error: "Unknown resource" }, { status: 400 });
  } catch (err) {
    return apiError(err, "Failed to update finance record");
  }
}

export async function DELETE(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const id = req.nextUrl.searchParams.get("id") || "";
  const resource = req.nextUrl.searchParams.get("resource") || "";
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid id" }, { status: 400 });
  }
  const tableMap: Record<string, string> = {
    invoice: "fee_invoices",
    payment: "payments",
    expense: "expenses",
  };
  const table = tableMap[resource];
  if (!table) {
    return NextResponse.json({ error: "Invalid resource" }, { status: 400 });
  }
  try {
    const now = Date.now();
    await query(
      `UPDATE autosaathi.${table}
       SET deleted_at = $2, updated_at = $2, version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1`,
      [id, now]
    );
    return NextResponse.json({ ok: true });
  } catch (err) {
    return apiError(err, "Failed to delete finance record");
  }
}
