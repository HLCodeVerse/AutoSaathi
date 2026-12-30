-- ============================================================================
-- AutoSaathi — Isolated Supabase Schema (`autosaathi`)
-- ============================================================================
-- This script creates ALL tables, sequences, functions, triggers, indexes,
-- and Row Level Security policies inside a SEPARATE Postgres schema named
-- `autosaathi`, so it NEVER touches or collides with existing project data
-- in your `public` schema!
--
-- SETUP INSTRUCTIONS:
-- 1. Open your Supabase project dashboard -> SQL Editor -> New Query.
-- 2. Paste this entire file and click RUN.
-- 3. EXPOSE THE `autosaathi` SCHEMA IN SUPABASE API (REQUIRED!):
--      Project Settings -> Data API (or API) -> Exposed schemas ->
--      Add `autosaathi` (KEEP `public` so your existing projects stay intact!)
--      -> Click Save.
--    (Optional SQL equivalent if preferred:)
--      ALTER ROLE authenticator SET pgrst.db_schemas = 'public, storage, graphql_public, autosaathi';
--      NOTIFY pgrst, 'reload config';
-- 4. Make sure Email/Password Auth is enabled:
--      Authentication -> Providers -> Email -> Enable.
-- 5. Set your owner UPI ID and monthly price in `autosaathi.plan_config`
--    (copy-paste snippet in Section 7 below).
-- 6. Add your own auth user UUID to `autosaathi.admins` to call admin SQL functions:
--      INSERT INTO autosaathi.admins (user_id) VALUES ('YOUR-ADMIN-USER-UUID');
-- 7. In the Android app, ONLY Supabase URL + Publishable Key are used.
--    NEVER put the service_role key inside the Android APK.
-- ============================================================================

create extension if not exists "pgcrypto";

-- Dedicated isolated schema (keeps `public` completely untouched)
create schema if not exists autosaathi;

grant all privileges on schema autosaathi to postgres, service_role;
grant usage on schema autosaathi to anon, authenticated, service_role;

-- Global monotonic sequence used as a server-set sync cursor (never device clock).
create sequence if not exists autosaathi.sync_cursor_seq start 1 increment 1;
grant usage, select, update on sequence autosaathi.sync_cursor_seq to postgres, authenticated, service_role;

-- Helper: returns current UTC time in epoch milliseconds (for client clock guard).
create or replace function autosaathi.get_server_time_ms()
returns bigint
language sql
stable
security definer
set search_path = autosaathi, pg_temp
as $$
  select (extract(epoch from now()) * 1000)::bigint;
$$;

-- Helper trigger: auto-bump updated_at, version, and sync_cursor on every write.
-- SECURITY DEFINER ensures authenticated drivers never hit "permission denied for sequence sync_cursor_seq".
create or replace function autosaathi.bump_sync_metadata()
returns trigger
language plpgsql
security definer
set search_path = autosaathi, pg_temp
as $$
begin
  if (tg_op = 'INSERT') then
    new.updated_at := coalesce(new.updated_at, (extract(epoch from now()) * 1000)::bigint);
    new.created_at := coalesce(new.created_at, new.updated_at);
    new.version := coalesce(new.version, 1);
    new.sync_cursor := nextval('autosaathi.sync_cursor_seq');
  else
    new.updated_at := (extract(epoch from now()) * 1000)::bigint;
    new.version := old.version + 1;
    new.sync_cursor := nextval('autosaathi.sync_cursor_seq');
  end if;
  return new;
end;
$$;

-- ============================================================================
-- 1. CORE DRIVER & SCHOOL TABLES
-- ============================================================================

create table if not exists autosaathi.drivers (
  id uuid primary key references auth.users(id) on delete cascade,
  name text not null default '',
  phone text not null default '',
  vehicle_no text not null default '',
  upi_id text not null default '',
  language text not null default 'or',
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  deleted_at bigint,
  version integer not null default 1,
  sync_cursor bigint not null default nextval('autosaathi.sync_cursor_seq'),
  email text not null default '',
  is_approved boolean not null default true,
  phone_verified_at timestamptz,
  last_login_at timestamptz
);
alter table autosaathi.drivers add column if not exists email text not null default '';
alter table autosaathi.drivers add column if not exists is_approved boolean not null default true;
alter table autosaathi.drivers add column if not exists phone_verified_at timestamptz;
alter table autosaathi.drivers add column if not exists last_login_at timestamptz;
create index if not exists idx_autosaathi_drivers_phone
  on autosaathi.drivers (right(regexp_replace(phone, '\D', '', 'g'), 10))
  where deleted_at is null and length(regexp_replace(phone, '\D', '', 'g')) >= 10;

create table if not exists autosaathi.schools (
  id uuid primary key,
  driver_id uuid not null references auth.users(id) on delete cascade,
  name text not null,
  address text not null default '',
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  deleted_at bigint,
  version integer not null default 1,
  sync_cursor bigint not null default nextval('autosaathi.sync_cursor_seq')
);
create index if not exists idx_autosaathi_schools_driver_cursor on autosaathi.schools(driver_id, sync_cursor);

create table if not exists autosaathi.students (
  id uuid primary key,
  driver_id uuid not null references auth.users(id) on delete cascade,
  name text not null,
  student_class text not null default '',
  school_id uuid references autosaathi.schools(id) on delete set null,
  photo_path text,
  pickup_point text not null default '',
  drop_point text not null default '',
  route_order integer not null default 1,
  monthly_fee_paise bigint not null default 0 check (monthly_fee_paise >= 0),
  due_day integer not null default 5 check (due_day between 1 and 28),
  join_date text not null,
  leave_date text,
  active boolean not null default true,
  notes text not null default '',
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  deleted_at bigint,
  version integer not null default 1,
  sync_cursor bigint not null default nextval('autosaathi.sync_cursor_seq')
);
create index if not exists idx_autosaathi_students_driver_cursor on autosaathi.students(driver_id, sync_cursor);

-- Optional route & timing metadata (safe idempotent upgrade for existing databases)
alter table autosaathi.schools add column if not exists pickup_time text not null default '';
alter table autosaathi.schools add column if not exists drop_time text not null default '';
alter table autosaathi.students add column if not exists route_name text not null default '';
alter table autosaathi.students add column if not exists pickup_time text not null default '';
alter table autosaathi.students add column if not exists drop_time text not null default '';

create table if not exists autosaathi.guardians (
  id uuid primary key,
  driver_id uuid not null references auth.users(id) on delete cascade,
  student_id uuid not null references autosaathi.students(id) on delete cascade,
  name text not null,
  relation text not null default 'Parent',
  phone text not null,
  whatsapp_number text not null default '',
  is_primary boolean not null default true,
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  deleted_at bigint,
  version integer not null default 1,
  sync_cursor bigint not null default nextval('autosaathi.sync_cursor_seq')
);
create index if not exists idx_autosaathi_guardians_driver_cursor on autosaathi.guardians(driver_id, sync_cursor);

-- ============================================================================
-- 2. ATTENDANCE & HOLIDAYS
-- ============================================================================

create table if not exists autosaathi.attendance (
  id uuid primary key,
  driver_id uuid not null references auth.users(id) on delete cascade,
  student_id uuid not null references autosaathi.students(id) on delete cascade,
  date text not null,
  trip text not null check (trip in ('morning', 'return')),
  status text not null check (status in ('present', 'absent', 'leave')),
  marked_at bigint not null,
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  deleted_at bigint,
  version integer not null default 1,
  sync_cursor bigint not null default nextval('autosaathi.sync_cursor_seq'),
  unique (student_id, date, trip)
);
create index if not exists idx_autosaathi_attendance_driver_cursor on autosaathi.attendance(driver_id, sync_cursor);
create index if not exists idx_autosaathi_attendance_driver_date on autosaathi.attendance(driver_id, date);

create table if not exists autosaathi.holidays (
  id uuid primary key,
  driver_id uuid not null references auth.users(id) on delete cascade,
  date text not null,
  reason text not null default '',
  school_id uuid references autosaathi.schools(id) on delete set null,
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  deleted_at bigint,
  version integer not null default 1,
  sync_cursor bigint not null default nextval('autosaathi.sync_cursor_seq')
);
create index if not exists idx_autosaathi_holidays_driver_cursor on autosaathi.holidays(driver_id, sync_cursor);

-- ============================================================================
-- 3. FEES, PAYMENTS, EXPENSES, MESSAGES & TEMPLATES
-- ============================================================================

create table if not exists autosaathi.fee_invoices (
  id uuid primary key,
  driver_id uuid not null references auth.users(id) on delete cascade,
  student_id uuid not null references autosaathi.students(id) on delete cascade,
  month text not null,
  amount_paise bigint not null default 0 check (amount_paise >= 0),
  discount_paise bigint not null default 0 check (discount_paise >= 0),
  note text not null default '',
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  deleted_at bigint,
  version integer not null default 1,
  sync_cursor bigint not null default nextval('autosaathi.sync_cursor_seq'),
  unique (student_id, month)
);
create index if not exists idx_autosaathi_invoices_driver_cursor on autosaathi.fee_invoices(driver_id, sync_cursor);

create table if not exists autosaathi.payments (
  id uuid primary key,
  driver_id uuid not null references auth.users(id) on delete cascade,
  invoice_id uuid not null references autosaathi.fee_invoices(id) on delete cascade,
  amount_paise bigint not null check (amount_paise > 0),
  mode text not null check (mode in ('cash', 'UPI')),
  paid_on text not null,
  receipt_no text not null unique,
  note text not null default '',
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  deleted_at bigint,
  version integer not null default 1,
  sync_cursor bigint not null default nextval('autosaathi.sync_cursor_seq')
);
create index if not exists idx_autosaathi_payments_driver_cursor on autosaathi.payments(driver_id, sync_cursor);

create table if not exists autosaathi.expenses (
  id uuid primary key,
  driver_id uuid not null references auth.users(id) on delete cascade,
  date text not null,
  category text not null check (category in ('fuel', 'repair', 'insurance', 'permit', 'other')),
  amount_paise bigint not null check (amount_paise >= 0),
  note text not null default '',
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  deleted_at bigint,
  version integer not null default 1,
  sync_cursor bigint not null default nextval('autosaathi.sync_cursor_seq')
);
create index if not exists idx_autosaathi_expenses_driver_cursor on autosaathi.expenses(driver_id, sync_cursor);

create table if not exists autosaathi.message_log (
  id uuid primary key,
  driver_id uuid not null references auth.users(id) on delete cascade,
  student_id uuid not null references autosaathi.students(id) on delete cascade,
  type text not null,
  channel text not null check (channel in ('whatsapp', 'sms')),
  text text not null,
  opened_at bigint not null,
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  deleted_at bigint,
  version integer not null default 1,
  sync_cursor bigint not null default nextval('autosaathi.sync_cursor_seq')
);
create index if not exists idx_autosaathi_msglog_driver_cursor on autosaathi.message_log(driver_id, sync_cursor);

create table if not exists autosaathi.message_templates (
  id uuid primary key,
  driver_id uuid not null references auth.users(id) on delete cascade,
  type text not null,
  language text not null,
  body text not null,
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  deleted_at bigint,
  version integer not null default 1,
  sync_cursor bigint not null default nextval('autosaathi.sync_cursor_seq'),
  unique (driver_id, type, language)
);
create index if not exists idx_autosaathi_templates_driver_cursor on autosaathi.message_templates(driver_id, sync_cursor);

-- Attach sync metadata triggers to all synced tables in `autosaathi`
do $$
declare
  tbl text;
begin
  foreach tbl in array array[
    'drivers', 'schools', 'students', 'guardians', 'attendance',
    'holidays', 'fee_invoices', 'payments', 'expenses', 'message_log', 'message_templates'
  ] loop
    execute format('drop trigger if exists trg_%I_sync on autosaathi.%I;', tbl, tbl);
    execute format(
      'create trigger trg_%I_sync before insert or update on autosaathi.%I for each row execute function autosaathi.bump_sync_metadata();',
      tbl, tbl
    );
  end loop;
end $$;

-- ============================================================================
-- 4. SUBSCRIPTION & ADMIN TABLES (Strictly Enforced by RLS)
-- ============================================================================

create table if not exists autosaathi.admins (
  user_id uuid primary key references auth.users(id) on delete cascade,
  email text unique,
  full_name text not null default 'Owner',
  phone text not null default '',
  role text not null default 'owner' check (role in ('owner', 'super_admin', 'support', 'finance')),
  is_active boolean not null default true,
  notes text not null default '',
  last_login_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- Safe idempotent upgrades for existing databases
alter table autosaathi.admins add column if not exists email text;
alter table autosaathi.admins add column if not exists full_name text not null default 'Owner';
alter table autosaathi.admins add column if not exists phone text not null default '';
alter table autosaathi.admins add column if not exists role text not null default 'owner';
alter table autosaathi.admins add column if not exists is_active boolean not null default true;
alter table autosaathi.admins add column if not exists notes text not null default '';
alter table autosaathi.admins add column if not exists last_login_at timestamptz;
alter table autosaathi.admins add column if not exists updated_at timestamptz not null default now();
create unique index if not exists idx_autosaathi_admins_email_unique
  on autosaathi.admins (lower(email))
  where email is not null;

-- NOTE ON ADMIN PASSWORD:
-- Passwords are NEVER stored in autosaathi.admins or autosaathi.plan_config.
-- Admin credentials live exclusively hashed (bcrypt) inside Supabase Auth (auth.users).

create or replace function autosaathi.is_admin()
returns boolean
language sql
stable
security definer
set search_path = autosaathi, auth, pg_temp
as $$
  select exists (
    select 1 from autosaathi.admins
     where user_id = auth.uid()
       and is_active = true
  );
$$;

create table if not exists autosaathi.plan_config (
  id integer primary key default 1 check (id = 1),
  monthly_price_paise bigint not null default 9900 check (monthly_price_paise >= 0),
  trial_days integer not null default 3 check (trial_days >= 0),
  grace_days integer not null default 3 check (grace_days >= 0),
  owner_upi_id text not null default '',
  owner_name text not null default 'AutoSaathi',
  owner_email text not null default '',
  owner_phone text not null default '',
  support_whatsapp text not null default '',
  support_hours text not null default '',
  payment_instructions text not null default '',
  upi_qr_note text not null default 'AutoSaathi Subscription',
  gst_percent numeric(5,2) not null default 0,
  bank_account_name text not null default '',
  bank_account_no text not null default '',
  bank_ifsc text not null default '',
  announcement_text text not null default '',
  announcement_active boolean not null default false,
  min_app_version_code integer not null default 1,
  maintenance_mode boolean not null default false,
  maintenance_message text not null default 'AutoSaathi is under brief maintenance. Please try again shortly.',
  privacy_policy_url text not null default '',
  terms_url text not null default '',
  referral_bonus_days integer not null default 0,
  updated_at timestamptz not null default now()
);

-- Ensure default & new columns exist on existing databases as well
alter table autosaathi.plan_config alter column trial_days set default 3;
alter table autosaathi.plan_config add column if not exists owner_email text not null default '';
alter table autosaathi.plan_config add column if not exists owner_phone text not null default '';
alter table autosaathi.plan_config add column if not exists support_whatsapp text not null default '';
alter table autosaathi.plan_config add column if not exists support_hours text not null default '';
alter table autosaathi.plan_config add column if not exists payment_instructions text not null default '';
alter table autosaathi.plan_config add column if not exists upi_qr_note text not null default 'AutoSaathi Subscription';
alter table autosaathi.plan_config add column if not exists gst_percent numeric(5,2) not null default 0;
alter table autosaathi.plan_config add column if not exists bank_account_name text not null default '';
alter table autosaathi.plan_config add column if not exists bank_account_no text not null default '';
alter table autosaathi.plan_config add column if not exists bank_ifsc text not null default '';
alter table autosaathi.plan_config add column if not exists announcement_text text not null default '';
alter table autosaathi.plan_config add column if not exists announcement_active boolean not null default false;
alter table autosaathi.plan_config add column if not exists min_app_version_code integer not null default 1;
alter table autosaathi.plan_config add column if not exists maintenance_mode boolean not null default false;
alter table autosaathi.plan_config add column if not exists maintenance_message text not null default 'AutoSaathi is under brief maintenance. Please try again shortly.';
alter table autosaathi.plan_config add column if not exists privacy_policy_url text not null default '';
alter table autosaathi.plan_config add column if not exists terms_url text not null default '';
alter table autosaathi.plan_config add column if not exists referral_bonus_days integer not null default 0;

insert into autosaathi.plan_config (id, monthly_price_paise, trial_days, grace_days, owner_upi_id, owner_name)
values (1, 9900, 3, 3, '', 'AutoSaathi')
on conflict (id) do nothing;

create table if not exists autosaathi.subscriptions (
  driver_id uuid primary key references auth.users(id) on delete cascade,
  trial_ends_at timestamptz not null,
  paid_until timestamptz,
  is_blocked boolean not null default false,
  updated_at timestamptz not null default now()
);

create table if not exists autosaathi.subscription_payments (
  id uuid primary key default gen_random_uuid(),
  driver_id uuid not null references auth.users(id) on delete cascade,
  amount_paise bigint not null check (amount_paise > 0),
  plan_months integer not null default 1 check (plan_months >= 1),
  utr text not null unique,
  status text not null default 'pending' check (status in ('pending', 'approved', 'rejected')),
  submitted_at timestamptz not null default now(),
  reviewed_at timestamptz
);
alter table autosaathi.subscription_payments
  add column if not exists plan_months integer not null default 1;
alter table autosaathi.subscription_payments
  add column if not exists receipt_url text;
do $$
begin
  alter table autosaathi.subscription_payments
    drop constraint if exists subscription_payments_plan_months_check;
  alter table autosaathi.subscription_payments
    add constraint subscription_payments_plan_months_check check (plan_months >= 1);
exception when others then null;
end $$;
create index if not exists idx_autosaathi_sub_payments_driver on autosaathi.subscription_payments(driver_id);

-- Auto-confirm synthetic phone-driver auth emails (10digits@autosaathi.in) so Confirm Email never blocks OTP login
create or replace function autosaathi.auto_confirm_phone_driver_email()
returns trigger
language plpgsql
security definer
set search_path = auth, pg_temp
as $$
begin
  if new.email is not null and lower(trim(new.email)) ~ '^[0-9]{10}@autosaathi\.in$' then
    new.email_confirmed_at := coalesce(new.email_confirmed_at, now());
  end if;
  return new;
exception
  when others then
    return new;
end;
$$;

do $$
begin
  drop trigger if exists on_auth_user_before_insert_autosaathi on auth.users;
  create trigger on_auth_user_before_insert_autosaathi
    before insert on auth.users
    for each row execute function autosaathi.auto_confirm_phone_driver_email();
exception
  when others then
    raise notice 'Could not attach auto_confirm_phone_driver_email trigger on auth.users (%).', sqlerrm;
end $$;

-- Auto-create driver profile + start admin-managed trial (default 3 days) inside `autosaathi` on signup
-- (Does not interfere with any existing project triggers on auth.users)
create or replace function autosaathi.handle_new_driver_signup()
returns trigger
language plpgsql
security definer
set search_path = autosaathi, public, auth, pg_temp
as $$
declare
  cfg_trial_days integer := 3;
  v_name text := '';
  v_phone text := '';
  v_vehicle text := '';
  v_upi text := '';
  v_lang text := 'or';
  v_email text := '';
begin
  select coalesce(trial_days, 3) into cfg_trial_days from autosaathi.plan_config where id = 1;

  v_email := lower(trim(coalesce(new.email, '')));
  v_name := coalesce(
    nullif(trim(new.raw_user_meta_data->>'name'), ''),
    nullif(trim(new.raw_user_meta_data->>'full_name'), ''),
    ''
  );
  v_phone := right(regexp_replace(coalesce(new.raw_user_meta_data->>'phone', ''), '\D', '', 'g'), 10);
  if length(v_phone) < 10 and v_email ~ '^[0-9]{10}@autosaathi\.in$' then
    v_phone := substring(v_email from '^([0-9]{10})@autosaathi\.in$');
  end if;
  v_vehicle := upper(trim(coalesce(new.raw_user_meta_data->>'vehicle_no', '')));
  v_upi := trim(coalesce(new.raw_user_meta_data->>'upi_id', ''));
  v_lang := coalesce(nullif(lower(trim(new.raw_user_meta_data->>'language')), ''), 'or');

  insert into autosaathi.drivers (id, name, phone, vehicle_no, upi_id, language, email, is_approved)
  values (new.id, v_name, v_phone, v_vehicle, v_upi, v_lang, v_email, true)
  on conflict (id) do update set
    name = case when coalesce(trim(autosaathi.drivers.name), '') = '' then excluded.name else autosaathi.drivers.name end,
    phone = case when coalesce(trim(autosaathi.drivers.phone), '') = '' then excluded.phone else autosaathi.drivers.phone end,
    vehicle_no = case when coalesce(trim(autosaathi.drivers.vehicle_no), '') = '' then excluded.vehicle_no else autosaathi.drivers.vehicle_no end,
    upi_id = case when coalesce(trim(autosaathi.drivers.upi_id), '') = '' then excluded.upi_id else autosaathi.drivers.upi_id end,
    language = case when coalesce(trim(autosaathi.drivers.language), '') = '' then excluded.language else autosaathi.drivers.language end,
    email = case when coalesce(trim(autosaathi.drivers.email), '') = '' then excluded.email else autosaathi.drivers.email end;

  insert into autosaathi.subscriptions (driver_id, trial_ends_at, paid_until, is_blocked)
  values (new.id, now() + make_interval(days => greatest(cfg_trial_days, 0)), null, false)
  on conflict (driver_id) do nothing;

  return new;
exception
  when others then
    -- Guard against blocking unrelated project signups sharing auth.users
    return new;
end;
$$;

drop trigger if exists on_auth_user_created_autosaathi on auth.users;
create trigger on_auth_user_created_autosaathi
  after insert on auth.users
  for each row execute function autosaathi.handle_new_driver_signup();

-- Privacy-safe pre-OTP driver eligibility check (returns ONLY booleans, no PII)
create or replace function autosaathi.check_driver_eligibility_by_phone(p_phone text)
returns jsonb
language plpgsql
stable
security definer
set search_path = autosaathi, auth, pg_temp
as $$
declare
  v_digits text;
  v_driver_id uuid;
  v_approved boolean := true;
  v_deleted_at bigint := null;
  v_blocked boolean := false;
begin
  v_digits := right(regexp_replace(coalesce(p_phone, ''), '\D', '', 'g'), 10);
  if length(v_digits) <> 10 then
    return jsonb_build_object(
      'exists', false,
      'is_approved', false,
      'is_blocked', false,
      'is_deleted', false
    );
  end if;

  select d.id, coalesce(d.is_approved, true), d.deleted_at
    into v_driver_id, v_approved, v_deleted_at
    from autosaathi.drivers d
   where right(regexp_replace(d.phone, '\D', '', 'g'), 10) = v_digits
   order by (d.deleted_at is null) desc, d.updated_at desc
   limit 1;

  if v_driver_id is null then
    select u.id into v_driver_id
      from auth.users u
     where lower(trim(u.email)) = v_digits || '@autosaathi.in'
     limit 1;

    if v_driver_id is not null then
      select coalesce(d.is_approved, true), d.deleted_at
        into v_approved, v_deleted_at
        from autosaathi.drivers d
       where d.id = v_driver_id;
    end if;
  end if;

  if v_driver_id is null then
    return jsonb_build_object(
      'exists', false,
      'is_approved', false,
      'is_blocked', false,
      'is_deleted', false
    );
  end if;

  select coalesce(s.is_blocked, false) into v_blocked
    from autosaathi.subscriptions s
   where s.driver_id = v_driver_id;

  return jsonb_build_object(
    'exists', true,
    'is_approved', coalesce(v_approved, true),
    'is_blocked', coalesce(v_blocked, false),
    'is_deleted', (v_deleted_at is not null)
  );
end;
$$;

create or replace function autosaathi.record_driver_login()
returns void
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if auth.uid() is null then
    return;
  end if;
  update autosaathi.drivers
     set phone_verified_at = coalesce(phone_verified_at, now()),
         last_login_at = now()
   where id = auth.uid();
end;
$$;

create or replace function autosaathi.admin_set_driver_approved(p_driver_id uuid, p_approved boolean)
returns void
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if coalesce(current_setting('role', true), '') <> 'service_role' and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  update autosaathi.drivers
     set is_approved = coalesce(p_approved, true)
   where id = p_driver_id;
end;
$$;

revoke all on function autosaathi.record_driver_login() from public, anon;
revoke all on function autosaathi.admin_set_driver_approved(uuid, boolean) from public, anon;
revoke all on function autosaathi.check_driver_eligibility_by_phone(text) from public;

create table if not exists autosaathi.ai_models (
  id uuid primary key default gen_random_uuid(),
  model_id text not null unique,
  display_name text not null,
  is_default boolean not null default false,
  is_active boolean not null default true,
  sort_order integer not null default 10,
  updated_at timestamptz not null default now()
);

insert into autosaathi.ai_models (model_id, display_name, is_default, is_active, sort_order)
values
  ('gemini-3.8-flash', 'Gemini 3.8 Flash (Default)', true, true, 1),
  ('gemini-2.5-flash', 'Gemini 2.5 Flash', false, true, 2),
  ('gemini-2.5-flash-lite', 'Gemini 2.5 Flash-Lite', false, true, 3)
on conflict (model_id) do update
  set display_name = excluded.display_name,
      is_active = excluded.is_active;

-- Ensure at least gemini-3.8-flash is default if no default exists
do $$
begin
  if not exists (select 1 from autosaathi.ai_models where is_default = true and is_active = true) then
    update autosaathi.ai_models set is_default = true where model_id = 'gemini-3.8-flash';
  end if;
end $$;

create table if not exists autosaathi.school_classes (
  id uuid primary key default gen_random_uuid(),
  name text not null unique,
  sort_order integer not null default 10,
  is_active boolean not null default true,
  updated_at timestamptz not null default now()
);

insert into autosaathi.school_classes (name, sort_order, is_active)
values
  ('Nursery', 1, true), ('LKG', 2, true), ('UKG', 3, true),
  ('Class 1', 4, true), ('Class 2', 5, true), ('Class 3', 6, true),
  ('Class 4', 7, true), ('Class 5', 8, true), ('Class 6', 9, true),
  ('Class 7', 10, true), ('Class 8', 11, true), ('Class 9', 12, true),
  ('Class 10', 13, true), ('Class 11', 14, true), ('Class 12', 15, true)
on conflict (name) do nothing;

create table if not exists autosaathi.pickup_locations (
  id uuid primary key default gen_random_uuid(),
  name text not null unique,
  area text not null default '',
  latitude double precision,
  longitude double precision,
  is_active boolean not null default true,
  updated_at timestamptz not null default now()
);

-- ============================================================================
-- 5. GRANTS & ROW LEVEL SECURITY (Every Table Locked Down, Zero 42501 Errors)
-- ============================================================================

grant all privileges on schema autosaathi to postgres, service_role;
grant usage on schema autosaathi to anon, authenticated, service_role;

grant select, insert, update, delete on all tables in schema autosaathi to postgres, authenticated, service_role;
grant select on table autosaathi.plan_config to anon, authenticated, service_role;
grant select on table autosaathi.ai_models to anon, authenticated, service_role;
grant select on table autosaathi.school_classes to anon, authenticated, service_role;
grant select on table autosaathi.pickup_locations to anon, authenticated, service_role;

grant usage, select, update on all sequences in schema autosaathi to postgres, anon, authenticated, service_role;
grant usage, select, update on sequence autosaathi.sync_cursor_seq to postgres, anon, authenticated, service_role;

grant execute on all routines in schema autosaathi to postgres, authenticated, service_role;
grant execute on function autosaathi.get_server_time_ms() to anon, authenticated, service_role;
grant execute on function autosaathi.check_driver_eligibility_by_phone(text) to anon, authenticated, service_role;

-- Explicit per-table grants (defensive for PostgREST schema cache)
grant select, insert, update, delete on table
  autosaathi.drivers,
  autosaathi.schools,
  autosaathi.students,
  autosaathi.guardians,
  autosaathi.attendance,
  autosaathi.holidays,
  autosaathi.fee_invoices,
  autosaathi.payments,
  autosaathi.expenses,
  autosaathi.message_log,
  autosaathi.message_templates,
  autosaathi.subscriptions,
  autosaathi.subscription_payments,
  autosaathi.plan_config,
  autosaathi.admins,
  autosaathi.ai_models,
  autosaathi.school_classes,
  autosaathi.pickup_locations
to authenticated, service_role;

-- Ensure postgres owns schema objects (avoids ownership mismatch 42501 errors)
alter default privileges in schema autosaathi
  grant select, insert, update, delete on tables to authenticated, service_role;
alter default privileges in schema autosaathi
  grant usage, select, update on sequences to authenticated, service_role;
alter default privileges in schema autosaathi
  grant execute on routines to authenticated, service_role;

alter default privileges for role postgres in schema autosaathi
  grant select, insert, update, delete on tables to authenticated, service_role;
alter default privileges for role postgres in schema autosaathi
  grant usage, select, update on sequences to authenticated, service_role;
alter default privileges for role postgres in schema autosaathi
  grant execute on routines to authenticated, service_role;

-- Auto-expose `autosaathi` in PostgREST WITHOUT removing `public` or other project schemas!
do $$
declare
  current_schemas text;
  updated_schemas text;
begin
  select setting into current_schemas
  from pg_db_role_setting s
  join pg_roles r on r.oid = s.setrole
  cross join unnest(s.setconfig) as setting
  where r.rolname = 'authenticator'
    and setting like 'pgrst.db_schemas=%'
  limit 1;

  if current_schemas is null then
    -- No custom override yet; keep standard Supabase schemas + autosaathi
    updated_schemas := 'public, storage, graphql_public, autosaathi';
  else
    current_schemas := split_part(current_schemas, '=', 2);
    if current_schemas ~ '(^|,\s*)autosaathi(\s*,|$)' then
      updated_schemas := current_schemas;
    else
      updated_schemas := trim(both ',' from current_schemas) || ', autosaathi';
    end if;
  end if;

  execute format('alter role authenticator set pgrst.db_schemas = %L', updated_schemas);
  perform pg_notify('pgrst', 'reload config');
  perform pg_notify('pgrst', 'reload schema');
exception
  when others then
    raise notice 'Could not auto-update pgrst.db_schemas (%). Please add autosaathi manually under Project Settings -> Data API -> Exposed schemas.', sqlerrm;
end $$;

alter table autosaathi.drivers enable row level security;
drop policy if exists "drivers_own" on autosaathi.drivers;
create policy "drivers_own" on autosaathi.drivers
  for all using (id = auth.uid()) with check (id = auth.uid());

do $$
declare
  tbl text;
begin
  foreach tbl in array array[
    'schools', 'students', 'guardians', 'attendance',
    'holidays', 'fee_invoices', 'payments', 'expenses', 'message_log', 'message_templates'
  ] loop
    execute format('alter table autosaathi.%I enable row level security;', tbl);
    execute format('drop policy if exists "%s_driver_isolation" on autosaathi.%I;', tbl, tbl);
    execute format(
      'create policy "%s_driver_isolation" on autosaathi.%I for all using (driver_id = auth.uid()) with check (driver_id = auth.uid());',
      tbl, tbl
    );
  end loop;
end $$;

alter table autosaathi.admins enable row level security;
drop policy if exists "admins_self_read" on autosaathi.admins;
create policy "admins_self_read" on autosaathi.admins
  for select using (user_id = auth.uid());

alter table autosaathi.plan_config enable row level security;
drop policy if exists "plan_config_read_all_auth" on autosaathi.plan_config;
drop policy if exists "plan_config_read_all" on autosaathi.plan_config;
create policy "plan_config_read_all" on autosaathi.plan_config
  for select using (auth.uid() is not null or auth.role() = 'anon');
drop policy if exists "plan_config_admin_update" on autosaathi.plan_config;
create policy "plan_config_admin_update" on autosaathi.plan_config
  for update using (autosaathi.is_admin()) with check (autosaathi.is_admin());

alter table autosaathi.subscriptions enable row level security;
drop policy if exists "subs_driver_read_own" on autosaathi.subscriptions;
create policy "subs_driver_read_own" on autosaathi.subscriptions
  for select using (driver_id = auth.uid() or autosaathi.is_admin());
-- NOTE: No INSERT/UPDATE/DELETE policy for drivers! Only SECURITY DEFINER admin SQL can modify paid_until or is_blocked.

alter table autosaathi.ai_models enable row level security;
drop policy if exists "ai_models_read_all" on autosaathi.ai_models;
create policy "ai_models_read_all" on autosaathi.ai_models
  for select using (true);
drop policy if exists "ai_models_admin_write" on autosaathi.ai_models;
create policy "ai_models_admin_write" on autosaathi.ai_models
  for all using (autosaathi.is_admin()) with check (autosaathi.is_admin());

alter table autosaathi.school_classes enable row level security;
drop policy if exists "school_classes_read_all" on autosaathi.school_classes;
create policy "school_classes_read_all" on autosaathi.school_classes
  for select using (true);
drop policy if exists "school_classes_admin_write" on autosaathi.school_classes;
create policy "school_classes_admin_write" on autosaathi.school_classes
  for all using (autosaathi.is_admin()) with check (autosaathi.is_admin());

alter table autosaathi.pickup_locations enable row level security;
drop policy if exists "pickup_locations_read_all" on autosaathi.pickup_locations;
create policy "pickup_locations_read_all" on autosaathi.pickup_locations
  for select using (true);
drop policy if exists "pickup_locations_admin_write" on autosaathi.pickup_locations;
create policy "pickup_locations_admin_write" on autosaathi.pickup_locations
  for all using (autosaathi.is_admin()) with check (autosaathi.is_admin());

alter table autosaathi.subscription_payments enable row level security;
drop policy if exists "subpay_driver_read_own" on autosaathi.subscription_payments;
create policy "subpay_driver_read_own" on autosaathi.subscription_payments
  for select using (driver_id = auth.uid() or autosaathi.is_admin());
drop policy if exists "subpay_driver_insert_pending" on autosaathi.subscription_payments;
create policy "subpay_driver_insert_pending" on autosaathi.subscription_payments
  for insert with check (
    driver_id = auth.uid()
    and status = 'pending'
    and reviewed_at is null
  );
-- NOTE: Drivers cannot UPDATE status or reviewed_at!

-- ============================================================================
-- 6. ADMIN SQL FUNCTIONS (Run via Supabase SQL Editor or authenticated admin)
-- ============================================================================

create or replace function autosaathi.admin_approve_payment(p_payment_id uuid)
returns text
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
declare
  v_pay autosaathi.subscription_payments%rowtype;
  v_sub autosaathi.subscriptions%rowtype;
  v_plan_days integer;
  v_base timestamptz;
  v_new_paid_until timestamptz;
begin
  -- Allow running from Supabase SQL Editor (postgres/service_role) or an account in autosaathi.admins
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;

  select * into v_pay from autosaathi.subscription_payments where id = p_payment_id for update;
  if not found then
    raise exception 'Payment not found';
  end if;
  if v_pay.status = 'approved' then
    return 'Already approved';
  end if;

  select * into v_sub from autosaathi.subscriptions where driver_id = v_pay.driver_id for update;
  select duration_days into v_plan_days
    from autosaathi.subscription_plans
   where code = lower(trim(coalesce(v_pay.plan_code, '')));

  v_base := greatest(
    now(),
    coalesce(v_sub.paid_until, '-infinity'::timestamptz),
    coalesce(v_sub.trial_ends_at, '-infinity'::timestamptz)
  );
  if v_plan_days is not null and v_plan_days > 0 then
    v_new_paid_until := v_base + make_interval(days => v_plan_days);
  else
    v_new_paid_until := v_base + make_interval(months => greatest(coalesce(v_pay.plan_months, 1), 1));
  end if;

  update autosaathi.subscriptions
     set paid_until = v_new_paid_until,
         plan_code = coalesce(nullif(lower(trim(v_pay.plan_code)), ''), plan_code),
         updated_at = now()
   where driver_id = v_pay.driver_id;

  update autosaathi.subscription_payments
     set status = 'approved',
         reviewed_at = now()
   where id = p_payment_id;

  return 'Approved (' || coalesce(v_pay.plan_code, 'premium') || ') until ' || v_new_paid_until::text;
end;
$$;

create or replace function autosaathi.admin_reject_payment(p_payment_id uuid)
returns text
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;

  update autosaathi.subscription_payments
     set status = 'rejected',
         reviewed_at = now()
   where id = p_payment_id and status = 'pending';

  return 'Rejected';
end;
$$;

create or replace function autosaathi.admin_set_driver_blocked(p_driver_id uuid, p_blocked boolean)
returns void
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  update autosaathi.subscriptions set is_blocked = p_blocked, updated_at = now() where driver_id = p_driver_id;
end;
$$;

create or replace function autosaathi.admin_set_trial_days(p_days integer)
returns void
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  update autosaathi.plan_config
     set trial_days = greatest(p_days, 0),
         updated_at = now()
   where id = 1;
end;
$$;

create or replace function autosaathi.admin_update_settings(
  p_owner_upi_id text default null,
  p_owner_name text default null,
  p_owner_email text default null,
  p_owner_phone text default null,
  p_support_whatsapp text default null,
  p_support_hours text default null,
  p_payment_instructions text default null,
  p_upi_qr_note text default null,
  p_bank_account_name text default null,
  p_bank_account_no text default null,
  p_bank_ifsc text default null,
  p_monthly_price_paise bigint default null,
  p_trial_days integer default null,
  p_grace_days integer default null,
  p_gst_percent numeric default null,
  p_announcement_text text default null,
  p_announcement_active boolean default null,
  p_maintenance_mode boolean default null,
  p_maintenance_message text default null,
  p_min_app_version_code integer default null,
  p_privacy_policy_url text default null,
  p_terms_url text default null,
  p_referral_bonus_days integer default null
)
returns void
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  update autosaathi.plan_config set
    owner_upi_id = coalesce(trim(p_owner_upi_id), owner_upi_id),
    owner_name = coalesce(nullif(trim(p_owner_name), ''), owner_name),
    owner_email = coalesce(trim(p_owner_email), owner_email),
    owner_phone = coalesce(trim(p_owner_phone), owner_phone),
    support_whatsapp = coalesce(trim(p_support_whatsapp), support_whatsapp),
    support_hours = coalesce(trim(p_support_hours), support_hours),
    payment_instructions = coalesce(trim(p_payment_instructions), payment_instructions),
    upi_qr_note = coalesce(nullif(trim(p_upi_qr_note), ''), upi_qr_note),
    bank_account_name = coalesce(trim(p_bank_account_name), bank_account_name),
    bank_account_no = coalesce(trim(p_bank_account_no), bank_account_no),
    bank_ifsc = coalesce(upper(trim(p_bank_ifsc)), bank_ifsc),
    monthly_price_paise = coalesce(greatest(p_monthly_price_paise, 0), monthly_price_paise),
    trial_days = coalesce(greatest(p_trial_days, 0), trial_days),
    grace_days = coalesce(greatest(p_grace_days, 0), grace_days),
    gst_percent = coalesce(greatest(p_gst_percent, 0), gst_percent),
    announcement_text = coalesce(trim(p_announcement_text), announcement_text),
    announcement_active = coalesce(p_announcement_active, announcement_active),
    maintenance_mode = coalesce(p_maintenance_mode, maintenance_mode),
    maintenance_message = coalesce(trim(p_maintenance_message), maintenance_message),
    min_app_version_code = coalesce(greatest(p_min_app_version_code, 1), min_app_version_code),
    privacy_policy_url = coalesce(trim(p_privacy_policy_url), privacy_policy_url),
    terms_url = coalesce(trim(p_terms_url), terms_url),
    referral_bonus_days = coalesce(greatest(p_referral_bonus_days, 0), referral_bonus_days),
    updated_at = now()
  where id = 1;
end;
$$;

create or replace function autosaathi.admin_upsert_admin(
  p_email text,
  p_full_name text default 'Owner',
  p_phone text default '',
  p_role text default 'owner',
  p_is_active boolean default true,
  p_notes text default ''
)
returns text
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
declare
  v_uid uuid;
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  select id into v_uid from auth.users where lower(email) = lower(trim(p_email)) limit 1;
  if v_uid is null then
    raise exception 'No Supabase Auth user found for email: %. Create the user in Authentication -> Users first.', p_email;
  end if;
  insert into autosaathi.admins (user_id, email, full_name, phone, role, is_active, notes, updated_at)
  values (v_uid, lower(trim(p_email)), trim(p_full_name), trim(p_phone), lower(trim(p_role)), p_is_active, coalesce(p_notes, ''), now())
  on conflict (user_id) do update set
    email = excluded.email,
    full_name = excluded.full_name,
    phone = excluded.phone,
    role = excluded.role,
    is_active = excluded.is_active,
    notes = excluded.notes,
    updated_at = now();
  return 'Admin updated: ' || lower(trim(p_email)) || ' (' || v_uid::text || ')';
end;
$$;

create or replace function autosaathi.admin_extend_driver_trial(p_driver_id uuid, p_days integer)
returns timestamptz
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
declare
  v_new_end timestamptz;
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  update autosaathi.subscriptions
     set trial_ends_at = greatest(now(), trial_ends_at) + make_interval(days => greatest(p_days, 1)),
         updated_at = now()
   where driver_id = p_driver_id
   returning trial_ends_at into v_new_end;
  return v_new_end;
end;
$$;

create or replace function autosaathi.admin_add_ai_model(
  p_model_id text,
  p_display_name text,
  p_make_default boolean default false
)
returns void
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  if p_make_default then
    update autosaathi.ai_models set is_default = false, updated_at = now();
  end if;
  insert into autosaathi.ai_models (model_id, display_name, is_default, is_active, updated_at)
  values (trim(p_model_id), trim(p_display_name), p_make_default, true, now())
  on conflict (model_id) do update
    set display_name = excluded.display_name,
        is_default = case when p_make_default then true else autosaathi.ai_models.is_default end,
        is_active = true,
        updated_at = now();
end;
$$;

create or replace function autosaathi.admin_set_default_ai_model(p_model_id text)
returns void
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  update autosaathi.ai_models set is_default = false, updated_at = now();
  update autosaathi.ai_models
     set is_default = true, is_active = true, updated_at = now()
   where model_id = trim(p_model_id);
end;
$$;

create or replace function autosaathi.admin_add_class(p_name text, p_sort_order integer default 50)
returns void
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  insert into autosaathi.school_classes (name, sort_order, is_active, updated_at)
  values (trim(p_name), p_sort_order, true, now())
  on conflict (name) do update set is_active = true, updated_at = now();
end;
$$;

create or replace function autosaathi.admin_add_location(
  p_name text,
  p_area text default '',
  p_lat double precision default null,
  p_lng double precision default null
)
returns void
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  insert into autosaathi.pickup_locations (name, area, latitude, longitude, is_active, updated_at)
  values (trim(p_name), coalesce(trim(p_area), ''), p_lat, p_lng, true, now())
  on conflict (name) do update
    set area = excluded.area,
        latitude = coalesce(excluded.latitude, autosaathi.pickup_locations.latitude),
        longitude = coalesce(excluded.longitude, autosaathi.pickup_locations.longitude),
        is_active = true,
        updated_at = now();
end;
$$;

-- ============================================================================
-- 6B. ADMIN-MANAGED SUBSCRIPTION PLANS (BASIC / PREMIUM / CUSTOM)
-- ============================================================================
create table if not exists autosaathi.subscription_plans (
  code text primary key,
  name text not null,
  description text not null default '',
  price_paise bigint not null default 9900,
  duration_days integer not null default 30,
  badge text not null default '',
  max_students integer not null default 0, -- 0 = unlimited
  allow_ai boolean not null default true,
  allow_route_map boolean not null default true,
  allow_reports boolean not null default true,
  allow_qr_share boolean not null default true,
  allow_cloud_sync boolean not null default true,
  allow_backup boolean not null default true,
  features jsonb not null default '[]'::jsonb,
  is_active boolean not null default true,
  sort_order integer not null default 10,
  updated_at timestamptz not null default now()
);

alter table autosaathi.subscriptions
  add column if not exists plan_code text not null default 'premium';

alter table autosaathi.subscription_payments
  add column if not exists plan_code text not null default 'premium';

-- Seed default Basic, Premium Monthly, and Premium Yearly plans (safe idempotent upsert)
insert into autosaathi.subscription_plans (
  code, name, description, price_paise, duration_days, badge, max_students,
  allow_ai, allow_route_map, allow_reports, allow_qr_share, allow_cloud_sync, allow_backup,
  features, is_active, sort_order
) values
(
  'basic', 'Basic Plan', 'Essential attendance & fee tracking for small autos',
  4900, 30, 'Starter', 25,
  false, false, true, true, true, false,
  '["Up to 25 students", "Daily attendance & fee ledger", "WhatsApp reminders & QR share", "Auto cloud sync"]'::jsonb,
  true, 1
),
(
  'premium', 'Premium Monthly', 'All features unlocked — AI, Live Map, Unlimited students',
  9900, 30, 'Popular', 0,
  true, true, true, true, true, true,
  '["Unlimited students & schools", "Live Route Map & GPS pins", "Gemini AI Assistant & voice help", "Full reports, backup & QR cards"]'::jsonb,
  true, 2
),
(
  'premium_yearly', 'Premium Yearly', 'Best value annual plan — save over 2 months!',
  99900, 365, 'Best Value', 0,
  true, true, true, true, true, true,
  '["Everything in Premium for 365 days", "Unlimited students, AI & Live Map", "Priority updates & cloud backup"]'::jsonb,
  true, 3
)
on conflict (code) do nothing;

alter table autosaathi.subscription_plans enable row level security;
drop policy if exists "Authenticated read active plans" on autosaathi.subscription_plans;
create policy "Authenticated read active plans" on autosaathi.subscription_plans
  for select using (true);
drop policy if exists "Admin manage plans" on autosaathi.subscription_plans;
create policy "Admin manage plans" on autosaathi.subscription_plans
  for all to authenticated using (autosaathi.is_admin()) with check (autosaathi.is_admin());

grant select on autosaathi.subscription_plans to authenticated, anon;
grant all on autosaathi.subscription_plans to service_role;

create or replace function autosaathi.admin_add_plan(
  p_code text,
  p_name text,
  p_description text default '',
  p_price_paise bigint default 9900,
  p_duration_days integer default 30,
  p_badge text default '',
  p_max_students integer default 0,
  p_allow_ai boolean default true,
  p_allow_route_map boolean default true,
  p_allow_reports boolean default true,
  p_allow_qr_share boolean default true,
  p_allow_cloud_sync boolean default true,
  p_allow_backup boolean default true,
  p_features jsonb default '[]'::jsonb,
  p_sort_order integer default 10
)
returns void
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  insert into autosaathi.subscription_plans (
    code, name, description, price_paise, duration_days, badge, max_students,
    allow_ai, allow_route_map, allow_reports, allow_qr_share, allow_cloud_sync, allow_backup,
    features, is_active, sort_order, updated_at
  ) values (
    lower(trim(p_code)), trim(p_name), coalesce(p_description, ''), greatest(p_price_paise, 0),
    greatest(p_duration_days, 1), coalesce(p_badge, ''), greatest(p_max_students, 0),
    p_allow_ai, p_allow_route_map, p_allow_reports, p_allow_qr_share, p_allow_cloud_sync, p_allow_backup,
    coalesce(p_features, '[]'::jsonb), true, p_sort_order, now()
  )
  on conflict (code) do update set
    name = excluded.name,
    description = excluded.description,
    price_paise = excluded.price_paise,
    duration_days = excluded.duration_days,
    badge = excluded.badge,
    max_students = excluded.max_students,
    allow_ai = excluded.allow_ai,
    allow_route_map = excluded.allow_route_map,
    allow_reports = excluded.allow_reports,
    allow_qr_share = excluded.allow_qr_share,
    allow_cloud_sync = excluded.allow_cloud_sync,
    allow_backup = excluded.allow_backup,
    features = excluded.features,
    is_active = true,
    sort_order = excluded.sort_order,
    updated_at = now();
end;
$$;

create or replace function autosaathi.admin_set_driver_plan(p_driver_id uuid, p_plan_code text)
returns void
language plpgsql
security definer
set search_path = autosaathi, auth, pg_temp
as $$
begin
  if auth.uid() is not null and not autosaathi.is_admin() then
    raise exception 'Unauthorized: admin only';
  end if;
  update autosaathi.subscriptions
     set plan_code = lower(trim(p_plan_code)),
         updated_at = now()
   where driver_id = p_driver_id;
end;
$$;

-- Private storage bucket for driver subscription payment receipts (idempotent)
insert into storage.buckets (id, name, public)
values ('payment-receipts', 'payment-receipts', false)
on conflict (id) do nothing;

drop policy if exists "Drivers upload own payment receipts" on storage.objects;
create policy "Drivers upload own payment receipts" on storage.objects
  for insert to authenticated
  with check (
    bucket_id = 'payment-receipts'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "Drivers read own payment receipts" on storage.objects;
create policy "Drivers read own payment receipts" on storage.objects
  for select to authenticated
  using (
    bucket_id = 'payment-receipts'
    and (
      (storage.foldername(name))[1] = auth.uid()::text
      or autosaathi.is_admin()
    )
  );

-- Re-grant schema privileges across all tables, sequences & functions so drivers never see missing permission errors
grant usage on schema autosaathi to authenticated, anon, service_role;
grant select, insert, update, delete on all tables in schema autosaathi to authenticated, service_role;
grant usage, select, update on all sequences in schema autosaathi to authenticated, service_role;
grant execute on all routines in schema autosaathi to authenticated, service_role;

-- Force immediate PostgREST schema & permission cache refresh
notify pgrst, 'reload config';
notify pgrst, 'reload schema';

-- ============================================================================
-- 7. COPY-PASTE ADMIN WORKFLOW CHEATSHEET (SQL EDITOR ONLY)
-- ============================================================================
-- Update Owner UPI ID, payee name, support email, phone, WhatsApp, bank details,
-- payment instructions, announcement banner & policies (drivers see updates live!):
--   SELECT autosaathi.admin_update_settings(
--     p_owner_upi_id         => 'yourupi@bank',
--     p_owner_name           => 'AutoSaathi Owner',
--     p_owner_email          => 'support@yourdomain.com',
--     p_owner_phone          => '+919876543210',
--     p_support_whatsapp     => '919876543210',
--     p_support_hours        => '9 AM – 8 PM IST',
--     p_payment_instructions => 'Pay exact plan amount and upload a clear UTR screenshot.',
--     p_upi_qr_note          => 'AutoSaathi Subscription',
--     p_bank_account_name    => 'Your Name',
--     p_bank_account_no      => '',
--     p_bank_ifsc            => '',
--     p_monthly_price_paise  => 9900,
--     p_trial_days           => 3,
--     p_grace_days           => 3,
--     p_announcement_text    => '',
--     p_announcement_active  => false
--   );
--
-- Register / update an Admin profile (private table; password stays in Supabase Auth):
--   SELECT autosaathi.admin_upsert_admin(
--     'owner@yourdomain.com', 'Owner Name', '+919876543210', 'owner', true, 'Primary owner'
--   );
--
-- To change an admin's password securely (bcrypt-hashed in Supabase Auth — NEVER store plaintext!):
--   Preferred: Supabase Dashboard -> Authentication -> Users -> select email -> Update Password.
--   SQL Editor equivalent:
--   UPDATE auth.users
--      SET encrypted_password = crypt('CHANGE_TO_STRONG_PASSWORD', gen_salt('bf')),
--          updated_at = now()
--    WHERE lower(email) = lower('owner@yourdomain.com');
--
-- Add or update a Basic / Premium / Custom plan (drivers see it automatically on next sync!):
--   SELECT autosaathi.admin_add_plan(
--     'pro_plus', 'Pro Plus', 'For fleet auto drivers', 14900, 30, 'Best', 0,
--     true, true, true, true, true, true,
--     '["Unlimited students", "Gemini AI + Voice", "Live GPS Map", "Cloud Backup"]'::jsonb, 4
--   );
--
-- Assign a specific driver to Basic or Premium plan:
--   SELECT autosaathi.admin_set_driver_plan('DRIVER-UUID-HERE', 'basic');
--   SELECT autosaathi.admin_set_driver_plan('DRIVER-UUID-HERE', 'premium');
--
-- Add a new Gemini AI model & set it as default for ALL drivers automatically:
--   SELECT autosaathi.admin_add_ai_model('gemini-3.8-flash', 'Gemini 3.8 Flash', true);
--   SELECT autosaathi.admin_set_default_ai_model('gemini-3.8-flash');
--
-- Add a new class option for drivers:
--   SELECT autosaathi.admin_add_class('Playgroup', 0);
--
-- Add a nearby pickup location (with optional GPS latitude/longitude):
--   SELECT autosaathi.admin_add_location('Bapuji Nagar Chowk', 'Bhubaneswar', 20.2586, 85.8390);
--
-- Change default trial days for new drivers:
--   SELECT autosaathi.admin_set_trial_days(3);
--
-- Extend a specific driver's trial by N days:
--   SELECT autosaathi.admin_extend_driver_trial('DRIVER-UUID-HERE', 3);
--
-- View pending UTR submissions (with plan code & uploaded receipt path):
--   SELECT sp.id, d.name, d.phone, sp.utr, sp.plan_code, sp.plan_months,
--          sp.amount_paise / 100.0 AS amount_rs, sp.receipt_url, sp.submitted_at
--   FROM autosaathi.subscription_payments sp
--   LEFT JOIN autosaathi.drivers d ON d.id = sp.driver_id
--   WHERE sp.status = 'pending'
--   ORDER BY sp.submitted_at ASC;
--
-- Approve a payment (extends max(now, paid_until, trial_ends_at) by matched plan duration_days & updates plan_code):
--   SELECT autosaathi.admin_approve_payment('PAYMENT-UUID-HERE');
--
-- Reject a payment:
--   SELECT autosaathi.admin_reject_payment('PAYMENT-UUID-HERE');
--
-- List all drivers with expiry status & plan:
--   SELECT d.id, d.name, d.phone, s.plan_code, s.trial_ends_at, s.paid_until, s.is_blocked
--   FROM autosaathi.subscriptions s
--   LEFT JOIN autosaathi.drivers d ON d.id = s.driver_id
--   ORDER BY coalesce(s.paid_until, s.trial_ends_at) ASC;
--
-- Block or unblock a driver:
--   SELECT autosaathi.admin_set_driver_blocked('DRIVER-UUID-HERE', true);
--   SELECT autosaathi.admin_set_driver_blocked('DRIVER-UUID-HERE', false);
