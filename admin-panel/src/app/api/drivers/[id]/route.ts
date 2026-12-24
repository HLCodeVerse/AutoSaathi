import { NextRequest, NextResponse } from "next/server";
import { query, queryOne, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET(
  _req: NextRequest,
  context: { params: Promise<{ id: string }> }
) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const { id } = await context.params;
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid driver UUID" }, { status: 400 });
  }

  try {
    const [driver, schools, students, subPayments, invoices, payments, expenses, messages] =
      await Promise.all([
        queryOne(
          `SELECT d.*, s.plan_code, s.trial_ends_at, s.paid_until, s.is_blocked
           FROM autosaathi.drivers d
           LEFT JOIN autosaathi.subscriptions s ON s.driver_id = d.id
           WHERE d.id = $1 AND d.deleted_at IS NULL`,
          [id]
        ),
        query(
          `SELECT sc.*,
                  (SELECT COUNT(*) FROM autosaathi.students st WHERE st.school_id = sc.id AND st.deleted_at IS NULL)::text AS student_count
           FROM autosaathi.schools sc
           WHERE sc.driver_id = $1 AND sc.deleted_at IS NULL
           ORDER BY sc.name`,
          [id]
        ),
        query(
          `SELECT st.*, sc.name AS school_name
           FROM autosaathi.students st
           LEFT JOIN autosaathi.schools sc ON sc.id = st.school_id
           WHERE st.driver_id = $1 AND st.deleted_at IS NULL
           ORDER BY st.route_order, st.name`,
          [id]
        ),
        query(
          `SELECT * FROM autosaathi.subscription_payments
           WHERE driver_id = $1 ORDER BY submitted_at DESC`,
          [id]
        ),
        query(
          `SELECT i.*, st.name AS student_name,
                  (SELECT COALESCE(SUM(p.amount_paise), 0) FROM autosaathi.payments p WHERE p.invoice_id = i.id AND p.deleted_at IS NULL)::text AS paid_paise
           FROM autosaathi.fee_invoices i
           LEFT JOIN autosaathi.students st ON st.id = i.student_id
           WHERE i.driver_id = $1 AND i.deleted_at IS NULL
           ORDER BY i.month DESC LIMIT 100`,
          [id]
        ),
        query(
          `SELECT p.*, st.name AS student_name, i.month AS invoice_month
           FROM autosaathi.payments p
           LEFT JOIN autosaathi.fee_invoices i ON i.id = p.invoice_id
           LEFT JOIN autosaathi.students st ON st.id = i.student_id
           WHERE p.driver_id = $1 AND p.deleted_at IS NULL
           ORDER BY p.paid_on DESC LIMIT 100`,
          [id]
        ),
        query(
          `SELECT * FROM autosaathi.expenses
           WHERE driver_id = $1 AND deleted_at IS NULL
           ORDER BY date DESC LIMIT 100`,
          [id]
        ),
        query(
          `SELECT m.*, st.name AS student_name
           FROM autosaathi.message_log m
           LEFT JOIN autosaathi.students st ON st.id = m.student_id
           WHERE m.driver_id = $1 AND m.deleted_at IS NULL
           ORDER BY m.opened_at DESC LIMIT 50`,
          [id]
        ),
      ]);

    if (!driver) {
      return NextResponse.json({ error: "Driver not found" }, { status: 404 });
    }

    return NextResponse.json({
      driver,
      schools: schools.map((s) => ({
        ...s,
        student_count: Number((s as { student_count: string }).student_count),
      })),
      students: students.map((s) => ({
        ...s,
        monthly_fee_paise: Number(
          (s as { monthly_fee_paise: string }).monthly_fee_paise
        ),
      })),
      subPayments: subPayments.map((p) => ({
        ...p,
        amount_paise: Number((p as { amount_paise: string }).amount_paise),
      })),
      invoices: invoices.map((i) => ({
        ...i,
        amount_paise: Number((i as { amount_paise: string }).amount_paise),
        discount_paise: Number((i as { discount_paise: string }).discount_paise),
        paid_paise: Number((i as { paid_paise: string }).paid_paise),
      })),
      payments: payments.map((p) => ({
        ...p,
        amount_paise: Number((p as { amount_paise: string }).amount_paise),
      })),
      expenses: expenses.map((e) => ({
        ...e,
        amount_paise: Number((e as { amount_paise: string }).amount_paise),
      })),
      messages,
    });
  } catch (err) {
    return apiError(err, "Failed to load driver details");
  }
}

export async function PATCH(
  req: NextRequest,
  context: { params: Promise<{ id: string }> }
) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const { id } = await context.params;
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid driver UUID" }, { status: 400 });
  }

  try {
    const body = await req.json();
    const now = Date.now();
    const updated = await queryOne(
      `UPDATE autosaathi.drivers
       SET name = COALESCE($2, name),
           phone = COALESCE($3, phone),
           vehicle_no = COALESCE($4, vehicle_no),
           upi_id = COALESCE($5, upi_id),
           language = COALESCE($6, language),
           updated_at = $7,
           version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1
       RETURNING *`,
      [
        id,
        body.name ?? null,
        body.phone ?? null,
        body.vehicle_no ?? null,
        body.upi_id ?? null,
        body.language ?? null,
        now,
      ]
    );

    if (!updated) {
      return NextResponse.json({ error: "Driver not found" }, { status: 404 });
    }
    return NextResponse.json({ driver: updated });
  } catch (err) {
    return apiError(err, "Failed to update driver");
  }
}

export async function DELETE(
  _req: NextRequest,
  context: { params: Promise<{ id: string }> }
) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const { id } = await context.params;
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid driver UUID" }, { status: 400 });
  }

  try {
    const now = Date.now();
    await query(
      `UPDATE autosaathi.drivers
       SET deleted_at = $2, updated_at = $2, version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1`,
      [id, now]
    );
    return NextResponse.json({ ok: true });
  } catch (err) {
    return apiError(err, "Failed to delete driver");
  }
}
