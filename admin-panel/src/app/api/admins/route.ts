import { NextRequest, NextResponse } from "next/server";
import { query, queryOne, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

const ALLOWED_ROLES = ["owner", "super_admin", "support", "finance"];

export async function GET() {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const admins = await query(
      `SELECT a.user_id,
              COALESCE(a.email, u.email) AS email,
              a.full_name,
              a.phone,
              a.role,
              a.is_active,
              a.notes,
              a.last_login_at,
              a.created_at,
              a.updated_at,
              COALESCE(NULLIF(a.full_name, ''), d.name, u.raw_user_meta_data->>'name', u.raw_user_meta_data->>'full_name', '') AS name
       FROM autosaathi.admins a
       LEFT JOIN auth.users u ON u.id = a.user_id
       LEFT JOIN autosaathi.drivers d ON d.id = a.user_id
       ORDER BY a.created_at DESC`
    );
    return NextResponse.json({ admins });
  } catch (err) {
    return apiError(err, "Failed to load admins");
  }
}

export async function POST(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    let userId = String(body.user_id || "").trim();
    const emailInput = String(body.email || "").trim().toLowerCase();

    if (!userId && emailInput) {
      const u = await queryOne<{ id: string }>(
        `SELECT id FROM auth.users WHERE LOWER(email) = $1 LIMIT 1`,
        [emailInput]
      );
      if (!u) {
        return NextResponse.json(
          { error: "No Supabase user found with that email. Create it in Authentication -> Users first." },
          { status: 404 }
        );
      }
      userId = u.id;
    }

    if (!isValidUuid(userId)) {
      return NextResponse.json(
        { error: "Provide a valid user UUID or existing Supabase user email." },
        { status: 400 }
      );
    }

    const role = ALLOWED_ROLES.includes(String(body.role || "owner").toLowerCase())
      ? String(body.role || "owner").toLowerCase()
      : "owner";

    const row = await queryOne(
      `INSERT INTO autosaathi.admins (user_id, email, full_name, phone, role, is_active, notes, updated_at)
       VALUES ($1, NULLIF($2, ''), $3, $4, $5, $6, $7, NOW())
       ON CONFLICT (user_id) DO UPDATE SET
         email = COALESCE(NULLIF(EXCLUDED.email, ''), autosaathi.admins.email),
         full_name = EXCLUDED.full_name,
         phone = EXCLUDED.phone,
         role = EXCLUDED.role,
         is_active = EXCLUDED.is_active,
         notes = EXCLUDED.notes,
         updated_at = NOW()
       RETURNING *`,
      [
        userId,
        emailInput,
        String(body.full_name || "Owner").trim(),
        String(body.phone || "").trim(),
        role,
        Boolean(body.is_active ?? true),
        String(body.notes || "").trim(),
      ]
    );
    return NextResponse.json({ admin: row }, { status: 201 });
  } catch (err) {
    return apiError(err, "Failed to save admin");
  }
}

export async function PATCH(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    const userId = String(body.user_id || "").trim();
    if (!isValidUuid(userId)) {
      return NextResponse.json({ error: "Invalid user_id" }, { status: 400 });
    }
    const role =
      body.role && ALLOWED_ROLES.includes(String(body.role).toLowerCase())
        ? String(body.role).toLowerCase()
        : null;

    const row = await queryOne(
      `UPDATE autosaathi.admins
       SET full_name = COALESCE($2, full_name),
           phone = COALESCE($3, phone),
           role = COALESCE($4, role),
           is_active = COALESCE($5, is_active),
           notes = COALESCE($6, notes),
           updated_at = NOW()
       WHERE user_id = $1
       RETURNING *`,
      [
        userId,
        body.full_name ?? null,
        body.phone ?? null,
        role,
        body.is_active !== undefined ? Boolean(body.is_active) : null,
        body.notes ?? null,
      ]
    );
    if (!row) {
      return NextResponse.json({ error: "Admin not found" }, { status: 404 });
    }
    return NextResponse.json({ admin: row });
  } catch (err) {
    return apiError(err, "Failed to update admin");
  }
}

export async function DELETE(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const userId = req.nextUrl.searchParams.get("user_id") || "";
  if (!isValidUuid(userId)) {
    return NextResponse.json({ error: "Invalid user_id" }, { status: 400 });
  }
  try {
    await query(`DELETE FROM autosaathi.admins WHERE user_id = $1`, [userId]);
    return NextResponse.json({ ok: true });
  } catch (err) {
    return apiError(err, "Failed to remove admin");
  }
}
