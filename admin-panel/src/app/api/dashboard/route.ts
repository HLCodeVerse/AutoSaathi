import { NextResponse } from "next/server";
import { query, queryOne } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET() {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const [
      counts,
      revenueTotals,
      subBreakdown,
      monthlyFinance,
      attendanceTrend,
      pendingPayments,
      recentDrivers,
    ] = await Promise.all([
      queryOne<{
        drivers: string;
        students: string;
        active_students: string;
        schools: string;
        guardians: string;
        pending_sub_payments: string;
        messages_sent: string;
      }>(`
        SELECT
          (SELECT COUNT(*) FROM autosaathi.drivers WHERE deleted_at IS NULL)::text AS drivers,
          (SELECT COUNT(*) FROM autosaathi.students WHERE deleted_at IS NULL)::text AS students,
          (SELECT COUNT(*) FROM autosaathi.students WHERE deleted_at IS NULL AND active = true)::text AS active_students,
          (SELECT COUNT(*) FROM autosaathi.schools WHERE deleted_at IS NULL)::text AS schools,
          (SELECT COUNT(*) FROM autosaathi.guardians WHERE deleted_at IS NULL)::text AS guardians,
          (SELECT COUNT(*) FROM autosaathi.subscription_payments WHERE status = 'pending')::text AS pending_sub_payments,
          (SELECT COUNT(*) FROM autosaathi.message_log WHERE deleted_at IS NULL)::text AS messages_sent
      `),
      queryOne<{
        sub_revenue_paise: string;
        fee_collected_paise: string;
        fee_invoiced_paise: string;
        expenses_paise: string;
      }>(`
        SELECT
          (SELECT COALESCE(SUM(amount_paise), 0) FROM autosaathi.subscription_payments WHERE status = 'approved')::text AS sub_revenue_paise,
          (SELECT COALESCE(SUM(amount_paise), 0) FROM autosaathi.payments WHERE deleted_at IS NULL)::text AS fee_collected_paise,
          (SELECT COALESCE(SUM(GREATEST(amount_paise - discount_paise, 0)), 0) FROM autosaathi.fee_invoices WHERE deleted_at IS NULL)::text AS fee_invoiced_paise,
          (SELECT COALESCE(SUM(amount_paise), 0) FROM autosaathi.expenses WHERE deleted_at IS NULL)::text AS expenses_paise
      `),
      query<{ status: string; count: string }>(`
        SELECT
          CASE
            WHEN s.is_blocked THEN 'blocked'
            WHEN s.paid_until IS NOT NULL AND s.paid_until > NOW() THEN 'active'
            WHEN s.trial_ends_at > NOW() THEN 'trial'
            ELSE 'expired'
          END AS status,
          COUNT(*)::text AS count
        FROM autosaathi.subscriptions s
        GROUP BY 1
      `),
      query<{
        month: string;
        fees_paise: string;
        expenses_paise: string;
      }>(`
        WITH months AS (
          SELECT TO_CHAR(DATE_TRUNC('month', NOW()) - (n || ' months')::interval, 'YYYY-MM') AS month
          FROM generate_series(5, 0, -1) AS n
        ),
        pay AS (
          SELECT LEFT(paid_on, 7) AS month, SUM(amount_paise) AS total
          FROM autosaathi.payments
          WHERE deleted_at IS NULL
          GROUP BY 1
        ),
        exp AS (
          SELECT LEFT(date, 7) AS month, SUM(amount_paise) AS total
          FROM autosaathi.expenses
          WHERE deleted_at IS NULL
          GROUP BY 1
        )
        SELECT
          m.month,
          COALESCE(pay.total, 0)::text AS fees_paise,
          COALESCE(exp.total, 0)::text AS expenses_paise
        FROM months m
        LEFT JOIN pay ON pay.month = m.month
        LEFT JOIN exp ON exp.month = m.month
        ORDER BY m.month ASC
      `),
      query<{
        date: string;
        present: string;
        absent: string;
        leave: string;
      }>(`
        SELECT
          date,
          COUNT(*) FILTER (WHERE status = 'present')::text AS present,
          COUNT(*) FILTER (WHERE status = 'absent')::text AS absent,
          COUNT(*) FILTER (WHERE status = 'leave')::text AS leave
        FROM autosaathi.attendance
        WHERE deleted_at IS NULL
        GROUP BY date
        ORDER BY date DESC
        LIMIT 7
      `),
      query<{
        id: string;
        driver_id: string;
        driver_name: string;
        driver_phone: string;
        amount_paise: string;
        utr: string;
        plan_months: number;
        plan_code: string;
        receipt_url: string | null;
        submitted_at: string;
        status: string;
      }>(`
        SELECT
          sp.id,
          sp.driver_id,
          COALESCE(d.name, 'Unknown') AS driver_name,
          COALESCE(d.phone, '') AS driver_phone,
          sp.amount_paise::text,
          sp.utr,
          sp.plan_months,
          sp.plan_code,
          sp.receipt_url,
          sp.submitted_at,
          sp.status
        FROM autosaathi.subscription_payments sp
        LEFT JOIN autosaathi.drivers d ON d.id = sp.driver_id
        WHERE sp.status = 'pending'
        ORDER BY sp.submitted_at DESC
        LIMIT 6
      `),
      query<{
        id: string;
        name: string;
        phone: string;
        vehicle_no: string;
        language: string;
        created_at: string;
        plan_code: string | null;
        is_blocked: boolean | null;
        paid_until: string | null;
        trial_ends_at: string | null;
        student_count: string;
      }>(`
        SELECT
          d.id,
          d.name,
          d.phone,
          d.vehicle_no,
          d.language,
          d.created_at::text,
          s.plan_code,
          s.is_blocked,
          s.paid_until,
          s.trial_ends_at,
          (SELECT COUNT(*) FROM autosaathi.students st WHERE st.driver_id = d.id AND st.deleted_at IS NULL)::text AS student_count
        FROM autosaathi.drivers d
        LEFT JOIN autosaathi.subscriptions s ON s.driver_id = d.id
        WHERE d.deleted_at IS NULL
        ORDER BY d.created_at DESC
        LIMIT 6
      `),
    ]);

    return NextResponse.json({
      counts: {
        drivers: Number(counts?.drivers ?? 0),
        students: Number(counts?.students ?? 0),
        activeStudents: Number(counts?.active_students ?? 0),
        schools: Number(counts?.schools ?? 0),
        guardians: Number(counts?.guardians ?? 0),
        pendingSubPayments: Number(counts?.pending_sub_payments ?? 0),
        messagesSent: Number(counts?.messages_sent ?? 0),
      },
      revenue: {
        subRevenuePaise: Number(revenueTotals?.sub_revenue_paise ?? 0),
        feeCollectedPaise: Number(revenueTotals?.fee_collected_paise ?? 0),
        feeInvoicedPaise: Number(revenueTotals?.fee_invoiced_paise ?? 0),
        expensesPaise: Number(revenueTotals?.expenses_paise ?? 0),
      },
      subBreakdown: subBreakdown.map((r) => ({
        status: r.status,
        count: Number(r.count),
      })),
      monthlyFinance: monthlyFinance.map((r) => ({
        month: r.month,
        fees: Math.round(Number(r.fees_paise) / 100),
        expenses: Math.round(Number(r.expenses_paise) / 100),
      })),
      attendanceTrend: attendanceTrend
        .map((r) => ({
          date: r.date,
          present: Number(r.present),
          absent: Number(r.absent),
          leave: Number(r.leave),
        }))
        .reverse(),
      pendingPayments: pendingPayments.map((p) => ({
        ...p,
        amount_paise: Number(p.amount_paise),
      })),
      recentDrivers: recentDrivers.map((d) => ({
        ...d,
        student_count: Number(d.student_count),
      })),
    });
  } catch (err) {
    return apiError(err, "Failed to load dashboard metrics");
  }
}
