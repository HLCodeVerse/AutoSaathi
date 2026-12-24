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
    return NextResponse.json({ error: "Invalid school UUID" }, { status: 400 });
  }

  try {
    const [school, students, holidays] = await Promise.all([
      queryOne(
        `SELECT sc.*,
                d.name AS driver_name, d.phone AS driver_phone, d.vehicle_no AS driver_vehicle
         FROM autosaathi.schools sc
         LEFT JOIN autosaathi.drivers d ON d.id = sc.driver_id
         WHERE sc.id = $1 AND sc.deleted_at IS NULL`,
        [id]
      ),
      query(
        `SELECT st.*,
                (SELECT g.phone FROM autosaathi.guardians g WHERE g.student_id = st.id AND g.deleted_at IS NULL ORDER BY g.is_primary DESC LIMIT 1) AS primary_phone
         FROM autosaathi.students st
         WHERE st.school_id = $1 AND st.deleted_at IS NULL
         ORDER BY st.route_order ASC, st.name ASC`,
        [id]
      ),
      query(
        `SELECT * FROM autosaathi.holidays
         WHERE school_id = $1 AND deleted_at IS NULL
         ORDER BY date DESC`,
        [id]
      ),
    ]);

    if (!school) {
      return NextResponse.json({ error: "School not found" }, { status: 404 });
    }

    return NextResponse.json({
      school,
      students: students.map((s) => ({
        ...s,
        monthly_fee_paise: Number(
          (s as { monthly_fee_paise: string }).monthly_fee_paise
        ),
      })),
      holidays,
    });
  } catch (err) {
    return apiError(err, "Failed to load school details");
  }
}
