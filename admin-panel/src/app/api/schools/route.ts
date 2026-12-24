import { NextRequest, NextResponse } from "next/server";
import crypto from "crypto";
import { query, queryOne, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const search = (req.nextUrl.searchParams.get("search") || "").trim();
    const params: unknown[] = [];
    const where: string[] = ["sc.deleted_at IS NULL"];
    if (search) {
      params.push(`%${search}%`);
      where.push(`(sc.name ILIKE $1 OR sc.address ILIKE $1 OR d.name ILIKE $1)`);
    }

    const schools = await query(
      `SELECT
        sc.id, sc.driver_id, sc.name, sc.address, sc.pickup_time, sc.drop_time,
        sc.created_at::text, sc.updated_at::text,
        COALESCE(d.name, 'Unknown') AS driver_name,
        COALESCE(d.phone, '') AS driver_phone,
        (SELECT COUNT(*) FROM autosaathi.students st WHERE st.school_id = sc.id AND st.deleted_at IS NULL)::text AS student_count
       FROM autosaathi.schools sc
       LEFT JOIN autosaathi.drivers d ON d.id = sc.driver_id
       WHERE ${where.join(" AND ")}
       ORDER BY sc.name ASC`,
      params
    );

    return NextResponse.json({
      schools: schools.map((s) => ({
        ...s,
        student_count: Number((s as { student_count: string }).student_count),
      })),
    });
  } catch (err) {
    return apiError(err, "Failed to load schools");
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
        { error: "Valid driver_id and school name are required." },
        { status: 400 }
      );
    }

    const id = crypto.randomUUID();
    const now = Date.now();
    const school = await queryOne(
      `INSERT INTO autosaathi.schools (id, driver_id, name, address, pickup_time, drop_time, created_at, updated_at, version)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $7, 1)
       RETURNING *`,
      [
        id,
        driverId,
        name,
        String(body.address || "").trim(),
        String(body.pickup_time || "").trim(),
        String(body.drop_time || "").trim(),
        now,
      ]
    );
    return NextResponse.json({ school }, { status: 201 });
  } catch (err) {
    return apiError(err, "Failed to create school");
  }
}

export async function PATCH(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const id = String(body.id || "");
    if (!isValidUuid(id)) {
      return NextResponse.json({ error: "Invalid school id" }, { status: 400 });
    }
    const now = Date.now();
    const school = await queryOne(
      `UPDATE autosaathi.schools
       SET name = COALESCE($2, name),
           address = COALESCE($3, address),
           driver_id = COALESCE($4, driver_id),
           pickup_time = COALESCE($5, pickup_time),
           drop_time = COALESCE($6, drop_time),
           updated_at = $7,
           version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1
       RETURNING *`,
      [
        id,
        body.name ?? null,
        body.address ?? null,
        body.driver_id ?? null,
        body.pickup_time ?? null,
        body.drop_time ?? null,
        now,
      ]
    );
    return NextResponse.json({ school });
  } catch (err) {
    return apiError(err, "Failed to update school");
  }
}

export async function DELETE(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const id = req.nextUrl.searchParams.get("id") || "";
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid school id" }, { status: 400 });
  }
  try {
    const now = Date.now();
    await query(
      `UPDATE autosaathi.schools
       SET deleted_at = $2, updated_at = $2, version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1`,
      [id, now]
    );
    return NextResponse.json({ ok: true });
  } catch (err) {
    return apiError(err, "Failed to delete school");
  }
}
