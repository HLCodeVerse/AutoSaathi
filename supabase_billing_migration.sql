-- =====================================================================
-- AutoSaathi Billing Cycle & Receipt Uniqueness Migration (Supabase)
-- Run in Supabase SQL Editor against your project database.
-- =====================================================================

-- 1. Add billing_cycle column on students ('calendar' | 'joining')
alter table autosaathi.students
  add column if not exists billing_cycle text not null default 'calendar';

do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conname = 'students_billing_cycle_check'
  ) then
    alter table autosaathi.students
      add constraint students_billing_cycle_check
      check (billing_cycle in ('calendar', 'joining'));
  end if;
end $$;

-- 2. Add period dates and due date on fee_invoices
alter table autosaathi.fee_invoices
  add column if not exists period_start text,
  add column if not exists period_end text,
  add column if not exists due_date text;

-- 3. Backfill existing calendar invoices with period_start, period_end, and due_date
update autosaathi.fee_invoices fi
set
  period_start = to_char(to_date(fi.month || '-01', 'YYYY-MM-DD'), 'YYYY-MM-DD'),
  period_end = to_char((date_trunc('month', to_date(fi.month || '-01', 'YYYY-MM-DD')) + interval '1 month - 1 day')::date, 'YYYY-MM-DD'),
  due_date = to_char(
    to_date(fi.month || '-01', 'YYYY-MM-DD')
    + (
      least(
        coalesce(s.due_day, 5),
        extract(day from (date_trunc('month', to_date(fi.month || '-01', 'YYYY-MM-DD')) + interval '1 month - 1 day'))::int
      ) - 1
    ),
    'YYYY-MM-DD'
  )
from autosaathi.students s
where s.id = fi.student_id
  and fi.period_start is null;

-- Fallback for any orphaned invoice rows without a matching student row
update autosaathi.fee_invoices fi
set
  period_start = fi.month || '-01',
  period_end = to_char((date_trunc('month', to_date(fi.month || '-01', 'YYYY-MM-DD')) + interval '1 month - 1 day')::date, 'YYYY-MM-DD'),
  due_date = fi.month || '-05'
where fi.period_start is null;

-- 4. Replace global receipt_no unique constraint with per-driver (driver_id, receipt_no)
alter table autosaathi.payments
  drop constraint if exists payments_receipt_no_key;

do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conname = 'payments_driver_receipt_key'
  ) then
    alter table autosaathi.payments
      add constraint payments_driver_receipt_key unique (driver_id, receipt_no);
  end if;
end $$;
