import { NextRequest, NextResponse } from "next/server";
import crypto from "crypto";
import { query, queryOne, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const studentId = req.nextUrl.searchParams.get("student_id") || "";
    const params: unknown[] = [];
    const where: string[] = ["g.deleted_at IS NULL"];
    if (studentId && isValidUuid(studentId)) {
      params.push(studentId);
      where.push(`g.student_id = $${params.length}`);
    }

    const guardians = await query(
      `SELECT g.*, COALESCE(st.name, '') AS student_name
       FROM autosaathi.guardians g
       LEFT JOIN autosaathi.students st ON st.id = g.student_id
       WHERE ${where.join(" AND ")}
       ORDER BY g.is_primary DESC, g.name ASC
       LIMIT 300`,
      params
    );
    return NextResponse.json({ guardians });
  } catch (err) {
    return apiError(err, "Failed to load guardians");
  }
}

export async function POST(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    if (!isValidUuid(body.driver_id || "") || !isValidUuid(body.student_id || "")) {
      return NextResponse.json(
        { error: "Valid driver_id and student_id are required." },
        { status: 400 }
      );
    }
    const id = crypto.randomUUID();
    const now = Date.now();
    const guardian = await queryOne(
      `INSERT INTO autosaathi.guardians (
        id, driver_id, student_id, name, relation, phone, whatsapp_number, is_primary,
        created_at, updated_at, version
      ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$9,1)
      RETURNING *`,
      [
        id,
        body.driver_id,
        body.student_id,
        String(body.name || "").trim(),
        String(body.relation || "Parent").trim(),
        String(body.phone || "").trim(),
        String(body.whatsapp_number || "").trim(),
        Boolean(body.is_primary ?? true),
        now,
      ]
    );
    return NextResponse.json({ guardian }, { status: 201 });
  } catch (err) {
    return apiError(err, "Failed to create guardian");
  }
}

export async function DELETE(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const id = req.nextUrl.searchParams.get("id") || "";
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid guardian id" }, { status: 400 });
  }
  try {
    const now = Date.now();
    await query(
      `UPDATE autosaathi.guardians
       SET deleted_at = $2, updated_at = $2, version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1`,
      [id, now]
    );
    return NextResponse.json({ ok: true });
  } catch (err) {
    return apiError(err, "Failed to delete guardian");
  }
}
