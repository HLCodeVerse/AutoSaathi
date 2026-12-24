import { NextRequest, NextResponse } from "next/server";
import { query, queryOne, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET() {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const classes = await query(
      `SELECT * FROM autosaathi.school_classes ORDER BY sort_order ASC, name ASC`
    );
    return NextResponse.json({ classes });
  } catch (err) {
    return apiError(err, "Failed to load school classes");
  }
}

export async function POST(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const name = String(body.name || "").trim();
    if (!name) {
      return NextResponse.json({ error: "Class name is required" }, { status: 400 });
    }
    const row = await queryOne(
      `INSERT INTO autosaathi.school_classes (name, sort_order, is_active, updated_at)
       VALUES ($1, $2, $3, NOW())
       RETURNING *`,
      [name, Number(body.sort_order ?? 10), Boolean(body.is_active ?? true)]
    );
    return NextResponse.json({ schoolClass: row }, { status: 201 });
  } catch (err) {
    return apiError(err, "Failed to create school class");
  }
}

export async function PATCH(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const id = String(body.id || "");
    if (!isValidUuid(id)) {
      return NextResponse.json({ error: "Invalid class id" }, { status: 400 });
    }
    const row = await queryOne(
      `UPDATE autosaathi.school_classes
       SET name = COALESCE($2, name),
           sort_order = COALESCE($3, sort_order),
           is_active = COALESCE($4, is_active),
           updated_at = NOW()
       WHERE id = $1
       RETURNING *`,
      [
        id,
        body.name ?? null,
        body.sort_order !== undefined ? Number(body.sort_order) : null,
        body.is_active !== undefined ? Boolean(body.is_active) : null,
      ]
    );
    return NextResponse.json({ schoolClass: row });
  } catch (err) {
    return apiError(err, "Failed to update school class");
  }
}

export async function DELETE(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const id = req.nextUrl.searchParams.get("id") || "";
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid class id" }, { status: 400 });
  }
  try {
    await query(`DELETE FROM autosaathi.school_classes WHERE id = $1`, [id]);
    return NextResponse.json({ ok: true });
  } catch (err) {
    return apiError(err, "Failed to delete school class");
  }
}
