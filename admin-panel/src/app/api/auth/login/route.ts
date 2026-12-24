import { NextRequest, NextResponse } from "next/server";
import { queryOne } from "@/lib/db";
import { setSessionCookie } from "@/lib/auth";

export async function POST(req: NextRequest) {
  try {
    const body = await req.json();
    const email = String(body?.email || "").trim().toLowerCase();
    const password = String(body?.password || "");

    if (!email || !password) {
      return NextResponse.json(
        { error: "Email and password are required." },
        { status: 400 }
      );
    }

    // 1. Try verifying against Supabase auth.users + autosaathi.admins (is_active = true)
    try {
      const adminRow = await queryOne<{
        id: string;
        email: string;
        full_name: string | null;
        raw_user_meta_data: { name?: string; full_name?: string } | null;
      }>(
        `SELECT u.id, u.email, a.full_name, u.raw_user_meta_data
         FROM auth.users u
         INNER JOIN autosaathi.admins a ON a.user_id = u.id
         WHERE LOWER(u.email) = $1
           AND a.is_active = true
           AND u.encrypted_password IS NOT NULL
           AND u.encrypted_password = extensions.crypt($2, u.encrypted_password)
         LIMIT 1`,
        [email, password]
      );

      if (adminRow) {
        await queryOne(
          `UPDATE autosaathi.admins SET last_login_at = NOW() WHERE user_id = $1`,
          [adminRow.id]
        ).catch(() => {});
        const name =
          adminRow.full_name ||
          adminRow.raw_user_meta_data?.full_name ||
          adminRow.raw_user_meta_data?.name ||
          adminRow.email.split("@")[0];
        await setSessionCookie({
          userId: adminRow.id,
          email: adminRow.email,
          name,
          source: "supabase",
        });
        return NextResponse.json({
          user: { id: adminRow.id, email: adminRow.email, name, source: "supabase" },
        });
      }
    } catch {
      // Fallback gracefully if extensions.crypt is unavailable
    }

    // 2. Fallback admin login configured via .env.local
    const fallbackEnabled = process.env.ADMIN_FALLBACK_ENABLED !== "false";
    const envEmail = (process.env.ADMIN_LOGIN_EMAIL || "admin@autosaathi.app")
      .trim()
      .toLowerCase();
    const envPassword = process.env.ADMIN_LOGIN_PASSWORD || "admin123";

    if (fallbackEnabled && email === envEmail && password === envPassword) {
      const user = {
        userId: "00000000-0000-0000-0000-000000000001",
        email: envEmail,
        name: "AutoSaathi Admin",
        source: "env" as const,
      };
      await setSessionCookie(user);
      return NextResponse.json({ user });
    }

    return NextResponse.json(
      { error: "Invalid email or password (or user is not in autosaathi.admins)." },
      { status: 401 }
    );
  } catch (err) {
    console.error("Login error:", err);
    return NextResponse.json({ error: "Login failed." }, { status: 500 });
  }
}
