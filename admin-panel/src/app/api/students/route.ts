import { NextRequest, NextResponse } from "next/server";
import crypto from "crypto";
import { query, queryOne, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const search = (req.nextUrl.searchParams.get("search") || "").trim();
    const active = req.nextUrl.searchParams.get("active") || "all";
    const driverId = req.nextUrl.searchParams.get("driver_id") || "";

    const params: unknown[] = [];
    const where: string[] = ["st.deleted_at IS NULL"];

    if (search) {
      params.push(`%${search}%`);
      const i = params.length;
      where.push(
        `(st.name ILIKE $${i} OR st.student_class ILIKE $${i} OR st.pickup_point ILIKE $${i} OR st.drop_point ILIKE $${i} OR sc.name ILIKE $${i} OR d.name ILIKE $${i})`
      );
    }
    if (active === "true" || active === "false") {
      params.push(active === "true");
      where.push(`st.active = $${params.length}`);
    }
    if (driverId && isValidUuid(driverId)) {
      params.push(driverId);
      where.push(`st.driver_id = $${params.length}`);
    }

    const students = await query(
      `SELECT
        st.id, st.driver_id, st.name, st.student_class, st.school_id,
        st.pickup_point, st.drop_point, st.route_name, st.pickup_time, st.drop_time,
        st.route_order,
        st.monthly_fee_paise::text, st.due_day, st.join_date, st.leave_date,
        st.active, st.notes, st.created_at::text,
        COALESCE(sc.name, '') AS school_name,
        COALESCE(d.name, '') AS driver_name,
        (SELECT COUNT(*) FROM autosaathi.guardians g WHERE g.student_id = st.id AND g.deleted_at IS NULL)::text AS guardian_count,
        (SELECT g.phone FROM autosaathi.guardians g WHERE g.student_id = st.id AND g.deleted_at IS NULL ORDER BY g.is_primary DESC LIMIT 1) AS primary_phone
       FROM autosaathi.students st
       LEFT JOIN autosaathi.schools sc ON sc.id = st.school_id
       LEFT JOIN autosaathi.drivers d ON d.id = st.driver_id
       WHERE ${where.join(" AND ")}
       ORDER BY st.created_at DESC
       LIMIT 300`,
      params
    );

    return NextResponse.json({
      students: students.map((s) => ({
        ...s,
        monthly_fee_paise: Number(
          (s as { monthly_fee_paise: string }).monthly_fee_paise
        ),
        guardian_count: Number((s as { guardian_count: string }).guardian_count),
      })),
    });
  } catch (err) {
    return apiError(err, "Failed to load students");
  }
}

export async function POST(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const driverId = String(body.driver_id || "");
    const name = String(body.name || "").trim();
    if (!isValidUuid(driverId) || !name) {
      return NextResponse.json(
        { error: "Valid driver_id and student name are required." },
        { status: 400 }
      );
    }

    const id = crypto.randomUUID();
    const now = Date.now();
    const joinDate = body.join_date || new Date().toISOString().slice(0, 10);
    const schoolId = body.school_id && isValidUuid(body.school_id) ? body.school_id : null;

    const student = await queryOne(
      `INSERT INTO autosaathi.students (
        id, driver_id, name, student_class, school_id, pickup_point, drop_point,
        route_name, pickup_time, drop_time,
        route_order, monthly_fee_paise, due_day, join_date, leave_date, active,
        notes, created_at, updated_at, version
      ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15,$16,$17,$18,$18,1)
      RETURNING *`,
      [
        id,
        driverId,
        name,
        String(body.student_class || "").trim(),
        schoolId,
        String(body.pickup_point || "").trim(),
        String(body.drop_point || "").trim(),
        String(body.route_name || "").trim(),
        String(body.pickup_time || "").trim(),
        String(body.drop_time || "").trim(),
        Number(body.route_order ?? 1),
        Math.max(0, Number(body.monthly_fee_paise ?? 0)),
        Math.min(28, Math.max(1, Number(body.due_day ?? 5))),
        joinDate,
        body.leave_date || null,
        Boolean(body.active ?? true),
        String(body.notes || "").trim(),
        now,
      ]
    );

    return NextResponse.json({ student }, { status: 201 });
  } catch (err) {
    return apiError(err, "Failed to create student");
  }
}

export async function PATCH(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const id = String(body.id || "");
    if (!isValidUuid(id)) {
      return NextResponse.json({ error: "Invalid student id" }, { status: 400 });
    }
    const existing = await queryOne<Record<string, unknown>>(
      `SELECT * FROM autosaathi.students WHERE id = $1`,
      [id]
    );
    if (!existing) {
      return NextResponse.json({ error: "Student not found" }, { status: 404 });
    }
    const now = Date.now();
    const schoolId =
      body.school_id !== undefined
        ? body.school_id && isValidUuid(body.school_id)
          ? body.school_id
          : null
        : existing.school_id;

    const student = await queryOne(
      `UPDATE autosaathi.students
       SET name = $2,
           student_class = $3,
           school_id = $4,
           pickup_point = $5,
           drop_point = $6,
           route_name = $7,
           pickup_time = $8,
           drop_time = $9,
           route_order = $10,
           monthly_fee_paise = $11,
           due_day = $12,
           join_date = $13,
           leave_date = $14,
           active = $15,
           notes = $16,
           updated_at = $17,
           version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1
       RETURNING *`,
      [
        id,
        body.name ?? existing.name,
        body.student_class ?? existing.student_class,
        schoolId,
        body.pickup_point ?? existing.pickup_point,
        body.drop_point ?? existing.drop_point,
        body.route_name ?? existing.route_name ?? "",
        body.pickup_time ?? existing.pickup_time ?? "",
        body.drop_time ?? existing.drop_time ?? "",
        Number(body.route_order ?? existing.route_order ?? 1),
        Math.max(0, Number(body.monthly_fee_paise ?? existing.monthly_fee_paise ?? 0)),
        Math.min(28, Math.max(1, Number(body.due_day ?? existing.due_day ?? 5))),
        body.join_date ?? existing.join_date,
        body.leave_date !== undefined ? body.leave_date || null : existing.leave_date,
        body.active !== undefined ? Boolean(body.active) : Boolean(existing.active),
        body.notes ?? existing.notes,
        now,
      ]
    );
    return NextResponse.json({ student });
  } catch (err) {
    return apiError(err, "Failed to update student");
  }
}

export async function DELETE(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const id = req.nextUrl.searchParams.get("id") || "";
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid student id" }, { status: 400 });
  }
  try {
    const now = Date.now();
    await query(
      `UPDATE autosaathi.students
       SET deleted_at = $2, updated_at = $2, version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1`,
      [id, now]
    );
    return NextResponse.json({ ok: true });
  } catch (err) {
    return apiError(err, "Failed to delete student");
  }
}
