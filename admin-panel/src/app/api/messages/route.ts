import crypto from "crypto";
import { NextRequest, NextResponse } from "next/server";
import { query, queryOne, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET() {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const [logs, templates] = await Promise.all([
      query(
        `SELECT m.id, m.driver_id, m.student_id, m.type, m.channel, m.text, m.opened_at::text,
                COALESCE(st.name, '') AS student_name,
                COALESCE(d.name, '') AS driver_name
         FROM autosaathi.message_log m
         LEFT JOIN autosaathi.students st ON st.id = m.student_id
         LEFT JOIN autosaathi.drivers d ON d.id = m.driver_id
         WHERE m.deleted_at IS NULL
         ORDER BY m.opened_at DESC
         LIMIT 200`
      ),
      query(
        `SELECT t.id, t.driver_id, t.type, t.language, t.body, t.updated_at::text,
                COALESCE(d.name, '') AS driver_name
         FROM autosaathi.message_templates t
         LEFT JOIN autosaathi.drivers d ON d.id = t.driver_id
         WHERE t.deleted_at IS NULL
         ORDER BY t.updated_at DESC
         LIMIT 200`
      ),
    ]);
    return NextResponse.json({ logs, templates });
  } catch (err) {
    return apiError(err, "Failed to load messages");
  }
}

export async function POST(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    if (!isValidUuid(body.driver_id || "") || !body.type || !body.body) {
      return NextResponse.json(
        { error: "driver_id, type, and body are required" },
        { status: 400 }
      );
    }
    const id = crypto.randomUUID();
    const now = Date.now();
    const template = await queryOne(
      `INSERT INTO autosaathi.message_templates (id, driver_id, type, language, body, created_at, updated_at, version)
       VALUES ($1,$2,$3,$4,$5,$6,$6,1) RETURNING *`,
      [
        id,
        body.driver_id,
        String(body.type).trim(),
        String(body.language || "or").trim(),
        String(body.body),
        now,
      ]
    );
    return NextResponse.json({ template }, { status: 201 });
  } catch (err) {
    return apiError(err, "Failed to create template");
  }
}

export async function PATCH(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    if (!isValidUuid(body.id || "")) {
      return NextResponse.json({ error: "Invalid template id" }, { status: 400 });
    }
    const now = Date.now();
    const template = await queryOne(
      `UPDATE autosaathi.message_templates
       SET body = $2, updated_at = $3, version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1
       RETURNING *`,
      [body.id, String(body.body || ""), now]
    );
    return NextResponse.json({ template });
  } catch (err) {
    return apiError(err, "Failed to update template");
  }
}

export async function DELETE(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const id = req.nextUrl.searchParams.get("id") || "";
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid template id" }, { status: 400 });
  }
  try {
    const now = Date.now();
    await query(
      `UPDATE autosaathi.message_templates
       SET deleted_at = $2, updated_at = $2, version = version + 1,
           sync_cursor = nextval('autosaathi.sync_cursor_seq'::regclass)
       WHERE id = $1`,
      [id, now]
    );
    return NextResponse.json({ ok: true });
  } catch (err) {
    return apiError(err, "Failed to delete template");
  }
}
