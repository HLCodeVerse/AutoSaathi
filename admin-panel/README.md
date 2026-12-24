# AutoSaathi Admin Panel

Modern, stylish, and fully responsive web admin console for **AutoSaathi**, connected directly to your **Supabase PostgreSQL (`autosaathi` schema)** via the transaction pooler.

## Features

- **Executive Dashboard (`/`)** — Live KPI cards, Fees vs Expenses 6-month area chart, Subscription Status distribution chart, Attendance 7-day bar chart, Pending UTR approval queue, and Recent Drivers.
- **Drivers (`/drivers`)** — Full directory with search, status filtering (`active`, `trial`, `expired`, `blocked`), profile editor, block/unblock toggle, and detailed view modal showing schools & students.
- **Subscriptions & Plans (`/subscriptions`)** — One-click Approve/Reject for `subscription_payments` (transactional extension of `subscriptions.paid_until`), manual subscription editing, and full CRUD for `subscription_plans`.
- **Students & Guardians (`/students`)** — Full CRUD for students + nested guardians management modal.
- **Schools & Classes (`/schools`)** — Manage `schools` and global `school_classes` dropdown items.
- **Attendance & Holidays (`/attendance`)** — Filterable morning/return attendance logs with quick status edits + holidays CRUD.
- **Finance & Ledger (`/finance`)** — Track `fee_invoices`, `payments` receipts, and vehicle `expenses`.
- **Pickup Locations & AI Models (`/catalog`)** — Manage GPS `pickup_locations` and `ai_models` (with default model toggle).
- **Messages & Templates (`/messages`)** — Audit `message_log` and edit `message_templates`.
- **Settings & Admins (`/settings`)** — Configure singleton `plan_config` (UPI ID, monthly price, trial/grace days) and manage `autosaathi.admins`.

## Local Development

```bash
npm install
npm run dev
```

Open [http://localhost:3000](http://localhost:3000).

## Environment Variables (`.env.local`)

Database credentials are stored in `.env.local` (which is git-ignored by `.gitignore`).

- `DATABASE_URL` — Supabase Postgres pooler URI
- `SESSION_SECRET` — Secret used to sign HMAC-SHA256 HTTP-only session cookies
- `ADMIN_LOGIN_EMAIL` / `ADMIN_LOGIN_PASSWORD` — Fallback local admin credentials (in addition to `auth.users` + `autosaathi.admins` verification)

> **Security Note**: Before deploying to production, rotate your `SESSION_SECRET`, set `ADMIN_FALLBACK_ENABLED=false` (once your admin user is set up in `auth.users` + `autosaathi.admins`), and consider rotating your database password since it was shared in chat.
