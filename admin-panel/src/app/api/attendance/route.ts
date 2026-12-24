import { NextRequest, NextResponse } from "next/server";
import crypto from "crypto";
import { query, queryOne, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const date = (req.nextUrl.searchParams.get("date") || "").trim();
    const trip = (req.nextUrl.searchParams.get("trip") || "all").trim();
    const status = (req.nextUrl.searchParams.get("status") || "all").trim();
    const params: unknown[] = [];
    const where: string[] = ["a.deleted_at IS NULL"];

    if (date) {
      params.push(date);
      where.push(`a.date = $${params.length}`);
    }
    if (trip !== "all") {
      params.push(trip);
      where.push(`a.trip = $${params.length}`);
    }
    if (status !== "all") {
      params.push(status);
      where.push(`a.status = $${params.length}`);
    }

    const records = await query(
      `SELECT
        a.id, a.driver_id, a.student_id, a.date, a.trip, a.status, a.marked_at::text,
        COALESCE(st.name, 'Unknown') AS student_name,
        COALESCE(st.student_class, '') AS student_class,
        COALESCE(d.name, '') AS driver_name
       FROM autosaathi.attendance a
       LEFT JOIN autosaathi.students st ON st.id = a.student_id
       LEFT JOIN autosaathi.drivers d ON d.id = a.driver_id
       WHERE ${where.join(" AND ")}
       ORDER BY a.date DESC, a.marked_at DESC
       LIMIT 300`,
      params
    );

    const holidays = await query(
      `SELECT h.*, COALESCE(sc.name, 'All Schools') AS school_name, COALESCE(d.name, '') AS driver_name
       FROM autosaathi.holidays h
       LEFT JOIN autosaathi.schools sc ON sc.id = h.school_id
       LEFT JOIN autosaathi.drivers d ON d.id = h.driver_id
       WHERE h.deleted_at IS NULL
       ORDER BY h.date DESC
       LIMIT 100`
    );

    return NextResponse.json({ records, holidays });
  } catch (err) {
    return apiError(err, "Failed to load attendance");
  }
}

export async function POST(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const resource = body.resource || "attendance";
    const now = Date.now();
    const id = crypto.randomUUID();

    if (resource === "holiday") {
      if (!isValidUuid(body.driver_id || "") || !body.date) {
        return NextResponse.json(
          { error: "driver_id and date are required" },
          { status: 400 }
        );
      }
      const schoolId =
        body.school_id && isValidUuid(body.school_id) ? body.school_id : null;
      const holiday = await queryOne(
        `INSERT INTO autosaathi.holidays (id, driver_id, date, reason, school_id, created_at, updated_at, version)
         VALUES ($1,$2,$3,$4,$5,$6,$6,1) RETURNING *`,
        [id, body.driver_id, body.date, String(body.reason || "").trim(), schoolId, now]
      );
      return NextResponse.json({ holiday }, { status: 201 });
    }

    if (!isValidUuid(body.driver_id || "") || !isValidUuid(body.student_id || "")) {
      return NextResponse.json(
        { error: "driver_id and student_id are required" },
        { status: 400 }
      );
    }

    const record = await queryOne(
      `INSERT INTO autosaathi.attendance (id, driver_id, student_id, date, trip, status, marked_at, created_at, updated_at, version)
       VALUES ($1,$2,$3,$4,$5,$6,$7,$7,$7,1)
       ON CONFLICT (student_id, date, trip) DO UPDATE SET
         status = EXCLUDED.status,
         marked_at = EXCLUDED.marked_at,
         deleted_at = NULL,
         updated_at = EXCLUDED.updated_at,
         version = autosaathi.attendance.version + 1,
         sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       RETURNING *`,
      [
        id,
        body.driver_id,
        body.student_id,
        body.date || new Date().toISOString().slice(0, 10),
        body.trip === "return" ? "return" : "morning",
        ["present", "absent", "leave"].includes(body.status) ? body.status : "present",
        now,
      ]
    );
    return NextResponse.json({ record }, { status: 201 });
  } catch (err) {
    return apiError(err, "Failed to save record");
  }
}

export async function PATCH(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const id = String(body.id || "");
    if (!isValidUuid(id)) {
      return NextResponse.json({ error: "Invalid id" }, { status: 400 });
    }
    const now = Date.now();
    const record = await queryOne(
      `UPDATE autosaathi.attendance
       SET status = $2, updated_at = $3, version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1
       RETURNING *`,
      [id, body.status, now]
    );
    return NextResponse.json({ record });
  } catch (err) {
    return apiError(err, "Failed to update attendance");
  }
}

export async function DELETE(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const id = req.nextUrl.searchParams.get("id") || "";
  const resource = req.nextUrl.searchParams.get("resource") || "attendance";
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid id" }, { status: 400 });
  }
  try {
    const now = Date.now();
    const table = resource === "holiday" ? "holidays" : "attendance";
    await query(
      `UPDATE autosaathi.${table}
       SET deleted_at = $2, updated_at = $2, version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1`,
      [id, now]
    );
    return NextResponse.json({ ok: true });
  } catch (err) {
    return apiError(err, "Failed to delete record");
  }
}
