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
    return NextResponse.json({ error: "Invalid student UUID" }, { status: 400 });
  }

  try {
    const [student, guardians, attendance, invoices, payments, messages] =
      await Promise.all([
        queryOne(
          `SELECT st.*,
                  sc.name AS school_name, sc.address AS school_address,
                  d.name AS driver_name, d.phone AS driver_phone, d.vehicle_no AS driver_vehicle
           FROM autosaathi.students st
           LEFT JOIN autosaathi.schools sc ON sc.id = st.school_id
           LEFT JOIN autosaathi.drivers d ON d.id = st.driver_id
           WHERE st.id = $1 AND st.deleted_at IS NULL`,
          [id]
        ),
        query(
          `SELECT * FROM autosaathi.guardians
           WHERE student_id = $1 AND deleted_at IS NULL
           ORDER BY is_primary DESC, name ASC`,
          [id]
        ),
        query(
          `SELECT * FROM autosaathi.attendance
           WHERE student_id = $1 AND deleted_at IS NULL
           ORDER BY date DESC, marked_at DESC
           LIMIT 60`,
          [id]
        ),
        query(
          `SELECT i.*,
                  (SELECT COALESCE(SUM(p.amount_paise), 0) FROM autosaathi.payments p WHERE p.invoice_id = i.id AND p.deleted_at IS NULL)::text AS paid_paise
           FROM autosaathi.fee_invoices i
           WHERE i.student_id = $1 AND i.deleted_at IS NULL
           ORDER BY i.month DESC`,
          [id]
        ),
        query(
          `SELECT p.*, i.month AS invoice_month
           FROM autosaathi.payments p
           INNER JOIN autosaathi.fee_invoices i ON i.id = p.invoice_id
           WHERE i.student_id = $1 AND p.deleted_at IS NULL
           ORDER BY p.paid_on DESC`,
          [id]
        ),
        query(
          `SELECT * FROM autosaathi.message_log
           WHERE student_id = $1 AND deleted_at IS NULL
           ORDER BY opened_at DESC
           LIMIT 50`,
          [id]
        ),
      ]);

    if (!student) {
      return NextResponse.json({ error: "Student not found" }, { status: 404 });
    }

    return NextResponse.json({
      student: {
        ...student,
        monthly_fee_paise: Number(
          (student as { monthly_fee_paise: string }).monthly_fee_paise
        ),
      },
      guardians,
      attendance,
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
      messages,
    });
  } catch (err) {
    return apiError(err, "Failed to load student details");
  }
}
