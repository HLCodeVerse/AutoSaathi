import crypto from "crypto";
import { cookies } from "next/headers";

export const SESSION_COOKIE_NAME = "autosaathi_admin_session";

export interface AdminSession {
  userId: string;
  email: string;
  name: string;
  source: "supabase" | "env";
  exp: number;
}

function getSecret(): string {
  return (
    process.env.SESSION_SECRET ||
    "autosaathi-dev-session-secret-replace-in-prod"
  );
}

function base64UrlEncode(input: string | Buffer): string {
  return Buffer.from(input)
    .toString("base64")
    .replace(/=/g, "")
    .replace(/\+/g, "-")
    .replace(/\//g, "_");
}

function base64UrlDecode(input: string): string {
  const padLen = (4 - (input.length % 4)) % 4;
  const padded = input.replace(/-/g, "+").replace(/_/g, "/") + "=".repeat(padLen);
  return Buffer.from(padded, "base64").toString("utf8");
}

export function signSession(payload: Omit<AdminSession, "exp">): string {
  const full: AdminSession = {
    ...payload,
    exp: Date.now() + 1000 * 60 * 60 * 24 * 7, // 7 days
  };
  const body = base64UrlEncode(JSON.stringify(full));
  const sig = base64UrlEncode(
    crypto.createHmac("sha256", getSecret()).update(body).digest()
  );
  return `${body}.${sig}`;
}

export function verifySession(token: string | undefined): AdminSession | null {
  if (!token) return null;
  const parts = token.split(".");
  if (parts.length !== 2) return null;
  const [body, sig] = parts;
  const expectedSig = base64UrlEncode(
    crypto.createHmac("sha256", getSecret()).update(body).digest()
  );
  if (sig.length !== expectedSig.length) return null;
  const match = crypto.timingSafeEqual(
    Buffer.from(sig),
    Buffer.from(expectedSig)
  );
  if (!match) return null;
  try {
    const parsed = JSON.parse(base64UrlDecode(body)) as AdminSession;
    if (!parsed.exp || parsed.exp < Date.now()) return null;
    return parsed;
  } catch {
    return null;
  }
}

export async function getSession(): Promise<AdminSession | null> {
  const store = await cookies();
  return verifySession(store.get(SESSION_COOKIE_NAME)?.value);
}

export async function setSessionCookie(session: Omit<AdminSession, "exp">) {
  const token = signSession(session);
  const store = await cookies();
  store.set(SESSION_COOKIE_NAME, token, {
    httpOnly: true,
    sameSite: "lax",
    secure: process.env.NODE_ENV === "production",
    path: "/",
    maxAge: 60 * 60 * 24 * 7,
  });
}

export async function clearSessionCookie() {
  const store = await cookies();
  store.set(SESSION_COOKIE_NAME, "", {
    httpOnly: true,
    sameSite: "lax",
    secure: process.env.NODE_ENV === "production",
    path: "/",
    maxAge: 0,
  });
}
