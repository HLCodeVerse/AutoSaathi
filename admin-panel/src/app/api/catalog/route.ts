import { NextRequest, NextResponse } from "next/server";
import { query, queryOne, isValidUuid } from "@/lib/db";
import { requireAdmin, apiError } from "@/lib/api";

export async function GET() {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const [locations, models] = await Promise.all([
      query(`SELECT * FROM autosaathi.pickup_locations ORDER BY name ASC`),
      query(`SELECT * FROM autosaathi.ai_models ORDER BY sort_order ASC, display_name ASC`),
    ]);
    return NextResponse.json({ locations, models });
  } catch (err) {
    return apiError(err, "Failed to load catalog");
  }
}

export async function POST(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    if (body.resource === "model") {
      if (!body.model_id || !body.display_name) {
        return NextResponse.json(
          { error: "model_id and display_name are required" },
          { status: 400 }
        );
      }
      if (body.is_default) {
        await query(`UPDATE autosaathi.ai_models SET is_default = false`);
      }
      const model = await queryOne(
        `INSERT INTO autosaathi.ai_models (model_id, display_name, is_default, is_active, sort_order, updated_at)
         VALUES ($1,$2,$3,$4,$5,NOW())
         RETURNING *`,
        [
          String(body.model_id).trim(),
          String(body.display_name).trim(),
          Boolean(body.is_default ?? false),
          Boolean(body.is_active ?? true),
          Number(body.sort_order ?? 10),
        ]
      );
      return NextResponse.json({ model }, { status: 201 });
    }

    if (!body.name) {
      return NextResponse.json({ error: "Location name is required" }, { status: 400 });
    }
    const location = await queryOne(
      `INSERT INTO autosaathi.pickup_locations (name, area, latitude, longitude, is_active, updated_at)
       VALUES ($1,$2,$3,$4,$5,NOW())
       RETURNING *`,
      [
        String(body.name).trim(),
        String(body.area || "").trim(),
        body.latitude !== "" && body.latitude != null ? Number(body.latitude) : null,
        body.longitude !== "" && body.longitude != null ? Number(body.longitude) : null,
        Boolean(body.is_active ?? true),
      ]
    );
    return NextResponse.json({ location }, { status: 201 });
  } catch (err) {
    return apiError(err, "Failed to create catalog item");
  }
}

export async function PATCH(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  try {
    const body = await req.json();
    if (!isValidUuid(body.id || "")) {
      return NextResponse.json({ error: "Invalid id" }, { status: 400 });
    }

    if (body.resource === "model") {
      if (body.is_default === true) {
        await query(`UPDATE autosaathi.ai_models SET is_default = false`);
      }
      const model = await queryOne(
        `UPDATE autosaathi.ai_models
         SET model_id = COALESCE($2, model_id),
             display_name = COALESCE($3, display_name),
             is_default = COALESCE($4, is_default),
             is_active = COALESCE($5, is_active),
             sort_order = COALESCE($6, sort_order),
             updated_at = NOW()
         WHERE id = $1
         RETURNING *`,
        [
          body.id,
          body.model_id ?? null,
          body.display_name ?? null,
          body.is_default !== undefined ? Boolean(body.is_default) : null,
          body.is_active !== undefined ? Boolean(body.is_active) : null,
          body.sort_order !== undefined ? Number(body.sort_order) : null,
        ]
      );
      return NextResponse.json({ model });
    }

    const location = await queryOne(
      `UPDATE autosaathi.pickup_locations
       SET name = COALESCE($2, name),
           area = COALESCE($3, area),
           latitude = $4,
           longitude = $5,
           is_active = COALESCE($6, is_active),
           updated_at = NOW()
       WHERE id = $1
       RETURNING *`,
      [
        body.id,
        body.name ?? null,
        body.area ?? null,
        body.latitude !== "" && body.latitude != null ? Number(body.latitude) : null,
        body.longitude !== "" && body.longitude != null ? Number(body.longitude) : null,
        body.is_active !== undefined ? Boolean(body.is_active) : null,
      ]
    );
    return NextResponse.json({ location });
  } catch (err) {
    return apiError(err, "Failed to update catalog item");
  }
}

export async function DELETE(req: NextRequest) {
  const auth = await requireAdmin();
  if (auth.error) return auth.error;

  const id = req.nextUrl.searchParams.get("id") || "";
  const resource = req.nextUrl.searchParams.get("resource") || "location";
  if (!isValidUuid(id)) {
    return NextResponse.json({ error: "Invalid id" }, { status: 400 });
  }
  try {
    const table = resource === "model" ? "ai_models" : "pickup_locations";
    await query(`DELETE FROM autosaathi.${table} WHERE id = $1`, [id]);
    return NextResponse.json({ ok: true });
  } catch (err) {
    return apiError(err, "Failed to delete item");
  }
}
