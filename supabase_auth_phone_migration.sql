-- ============================================================================
-- AutoSaathi — Phone Registration, OTP & Driver Approval Migration (Supabase)
-- ============================================================================
-- Safe, idempotent migration. Paste and run in Supabase SQL Editor.
-- Fixes:
--   1. Adds missing driver columns (email, is_approved, phone_verified_at, last_login_at)
--   2. Fixes handle_new_driver_signup() so phone, vehicle_no, upi_id, language, email
--      are ALWAYS persisted (previously phone & vehicle_no were saved as '')
--   3. Backfills phone & email for previously registered drivers whose trigger saved ''
--   4. Auto-confirms synthetic phone-driver auth emails (10digits@autosaathi.in)
--      so Supabase "Confirm email" never blocks phone signup/OTP login
--   5. Adds privacy-safe autosaathi.check_driver_eligibility_by_phone(p_phone) RPC
--      (returns only booleans — no driver name, email, or UUID leaked)
--   6. Adds autosaathi.record_driver_login() and autosaathi.admin_set_driver_approved()
-- ============================================================================

create extension if not exists "pgcrypto";
create schema if not exists autosaathi;

-- 1. Ensure all driver profile & approval columns exist
alter table autosaathi.drivers
  add column if not exists email text not null default '',
  add column if not exists is_approved boolean not null default true,
  add column if not exists phone_verified_at timestamptz,
  add column if not exists last_login_at timestamptz;

-- Ensure phone lookup index exists (fast eligibility check & admin search)
create index if not exists idx_autosaathi_drivers_phone
  on autosaathi.drivers (right(regexp_replace(phone, '\D', '', 'g'), 10))
  where deleted_at is null and length(regexp_replace(phone, '\D', '', 'g')) >= 10;

-- Safe partial unique index on normalized 10-digit phone (skips gracefully if legacy duplicates exist)
do $$
begin
  if not exists (
    select 1 from pg_indexes
     where schemaname = 'autosaathi'
       and indexname = 'idx_autosaathi_drivers_phone_unique'
  ) then
    create unique index idx_autosaathi_drivers_phone_unique
      on autosaathi.drivers (right(regexp_replace(phone, '\D', '', 'g'), 10))
      where deleted_at is null and length(regexp_replace(phone, '\D', '', 'g')) = 10;
  end if;
exception
  when unique_violation then
    raise notice 'Skipped unique phone index because duplicate phone numbers already exist in autosaathi.drivers. Clean duplicates and re-run.';
  when others then
    raise notice 'Could not create unique phone index: %', sqlerrm;
end $$;

-- 2. Backfill phone & email for any previously registered phone drivers whose phone was left blank
update autosaathi.drivers d
   set phone = substring(lower(trim(u.email)) from '^([0-9]{10})@autosaathi\.in$'),
       email = case when coalesce(trim(d.email), '') = '' then lower(trim(u.email)) else d.email end,
       name  = case when coalesce(trim(d.name), '') = '' then coalesce(nullif(trim(u.raw_user_meta_data->>'name'), ''), '') else d.name end,
       vehicle_no = case when coalesce(trim(d.vehicle_no), '') = '' then upper(trim(coalesce(u.raw_user_meta_data->>'vehicle_no', ''))) else d.vehicle_no end,
       upi_id = case when coalesce(trim(d.upi_id), '') = '' then trim(coalesce(u.raw_user_meta_data->>'upi_id', '')) else d.upi_id end,
       language = case when coalesce(trim(d.language), '') = '' then coalesce(nullif(trim(u.raw_user_meta_data->>'language'), ''), 'or') else d.language end
  from auth.users u
 where d.id = u.id
   and (
     (coalesce(trim(d.phone), '') = '' and lower(trim(u.email)) ~ '^[0-9]{10}@autosaathi\.in$')
     or (coalesce(trim(d.email), '') = '' and u.email is not null)
   );

-- Confirm any previously stuck synthetic phone-driver auth accounts
update auth.users
   set email_confirmed_at = now()
 where email_confirmed_at is null
   and lower(trim(email)) ~ '^[0-9]{10}@autosaathi\.in$';

-- 3. Auto-confirm synthetic phone-driver emails on insert so OTP login works even if "Confirm email" is enabled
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
    raise notice 'Could not attach auto_confirm_phone_driver_email trigger on auth.users (%). Disable Confirm Email in Auth -> Providers -> Email if phone signup fails.', sqlerrm;
end $$;

-- 4. Fix handle_new_driver_signup() to persist ALL driver fields (name, phone, vehicle_no, upi_id, language, email)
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
    return new;
end;
$$;

drop trigger if exists on_auth_user_created_autosaathi on auth.users;
create trigger on_auth_user_created_autosaathi
  after insert on auth.users
  for each row execute function autosaathi.handle_new_driver_signup();

-- 5. Privacy-safe pre-OTP driver eligibility check (returns ONLY booleans, no PII)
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

  -- Fallback match by synthetic auth email if a legacy row has a blank phone column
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

grant usage on schema autosaathi to anon, authenticated, service_role;
revoke all on function autosaathi.check_driver_eligibility_by_phone(text) from public;
grant execute on function autosaathi.check_driver_eligibility_by_phone(text) to anon, authenticated, service_role;

-- 6. Authenticated helper to stamp phone verification & last login timestamp on self row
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

revoke all on function autosaathi.record_driver_login() from public, anon;
grant execute on function autosaathi.record_driver_login() to authenticated, service_role;

-- 7. Admin approval control RPC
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

revoke all on function autosaathi.admin_set_driver_approved(uuid, boolean) from public, anon;
grant execute on function autosaathi.admin_set_driver_approved(uuid, boolean) to authenticated, service_role;

-- Ensure PostgREST picks up new columns & RPCs immediately
notify pgrst, 'reload config';
notify pgrst, 'reload schema';
