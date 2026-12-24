import { NextResponse } from "next/server";
import { getSession, type AdminSession } from "@/lib/auth";

export async function requireAdmin(): Promise<
  { session: AdminSession; error: null } | { session: null; error: NextResponse }
> {
  const session = await getSession();
  if (!session) {
    return {
      session: null,
      error: NextResponse.json({ error: "Unauthorized" }, { status: 401 }),
    };
  }
  return { session, error: null };
}

export function apiError(err: unknown, fallback = "Database operation failed") {
  console.error("[AutoSaathi API Error]:", err);
  const pgErr = err as { code?: string; detail?: string; message?: string };
  if (pgErr?.code === "23505") {
    return NextResponse.json(
      { error: "A record with that unique value already exists.", detail: pgErr.detail },
      { status: 409 }
    );
  }
  if (pgErr?.code === "23503") {
    return NextResponse.json(
      { error: "Referenced record does not exist or is still in use.", detail: pgErr.detail },
      { status: 400 }
    );
  }
  if (pgErr?.code === "22P02") {
    return NextResponse.json(
      { error: "Invalid input format (e.g. UUID or number).", detail: pgErr.message },
      { status: 400 }
    );
  }
  return NextResponse.json(
    { error: pgErr?.message || fallback },
    { status: 500 }
  );
}
