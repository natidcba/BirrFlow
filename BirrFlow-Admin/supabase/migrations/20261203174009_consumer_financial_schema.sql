-- BirrFlow consumer financial schema, mapped from the existing Android Room entities.
-- Raw SMS bodies and local PIN hashes are intentionally not stored in cloud tables.
alter table public.profiles add column if not exists account_type text not null default 'Personal User'
check (account_type in ('Business Owner','Student','Employee','Personal User'));

create table if not exists public.categories (
 id uuid primary key default gen_random_uuid(), user_id uuid references public.profiles(id) on delete cascade,
 system_key text, name text not null check(length(name) between 1 and 40), name_am text not null default '',
 emoji text not null default '🏷️', color_hex bigint not null default 0,
 type text not null check(type in ('INCOME','EXPENSE')), sort_order integer not null default 0,
 created_at timestamptz not null default now(),
 check((user_id is null and system_key is not null) or (user_id is not null and system_key is null))
);
create unique index if not exists categories_system_key_unique on public.categories(system_key) where user_id is null;
create unique index if not exists categories_user_name_unique on public.categories(user_id,lower(name),type) where user_id is not null;

create table if not exists public.transactions (
 id uuid primary key default gen_random_uuid(), user_id uuid not null references public.profiles(id) on delete cascade,
 client_record_id uuid not null, legacy_local_id bigint, legacy_database_name text,
 type text not null check(type in ('INCOME','EXPENSE')), amount_minor bigint not null check(amount_minor>0),
 fee_minor bigint not null default 0 check(fee_minor>=0), balance_minor bigint check(balance_minor is null or balance_minor>=0),
 currency_code text not null default 'ETB' check(currency_code ~ '^[A-Z]{3}$'),
 bank text not null default 'OTHER', counterparty text, merchant_key text, reference text,
 occurred_at timestamptz not null, category_id uuid references public.categories(id) on delete set null,
 note text check(note is null or length(note)<=200),
 ledger text not null default 'PERSONAL' check(ledger in ('PERSONAL','BUSINESS')),
 state text not null default 'PENDING' check(state in ('PENDING','DONE','SKIPPED')),
 source text not null default 'MANUAL' check(source in ('SMS','SHARED','MANUAL')),
 body_hash text, client_updated_at timestamptz not null default now(),
 created_at timestamptz not null default now(), updated_at timestamptz not null default now(),
 deleted_at timestamptz, sync_version bigint not null default 1,
 unique(user_id,client_record_id)
);
create unique index if not exists transactions_legacy_import_unique on public.transactions(user_id,legacy_database_name,legacy_local_id)
where legacy_database_name is not null and legacy_local_id is not null;
create unique index if not exists transactions_body_hash_unique on public.transactions(user_id,body_hash) where body_hash is not null;
create index if not exists transactions_user_occurred_idx on public.transactions(user_id,occurred_at desc) where deleted_at is null;
create index if not exists transactions_user_ledger_idx on public.transactions(user_id,ledger,occurred_at desc) where deleted_at is null;
create index if not exists transactions_user_category_idx on public.transactions(user_id,category_id,occurred_at desc) where deleted_at is null;

create table if not exists public.budgets (
 id uuid primary key default gen_random_uuid(), user_id uuid not null references public.profiles(id) on delete cascade,
 category_id uuid references public.categories(id) on delete cascade, limit_minor bigint not null check(limit_minor>0),
 currency_code text not null default 'ETB' check(currency_code ~ '^[A-Z]{3}$'),
 created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);
create unique index if not exists budgets_user_category_unique on public.budgets(user_id,category_id) where category_id is not null;
create unique index if not exists budgets_user_overall_unique on public.budgets(user_id) where category_id is null;

create table if not exists public.merchant_rules (
 user_id uuid not null references public.profiles(id) on delete cascade,
 merchant_key text not null check(length(merchant_key) between 1 and 120),
 category_id uuid references public.categories(id) on delete set null,
 ledger text not null default 'PERSONAL' check(ledger in ('PERSONAL','BUSINESS')),
 updated_at timestamptz not null default now(), primary key(user_id,merchant_key)
);
create table if not exists public.goals (
 id uuid primary key default gen_random_uuid(), user_id uuid not null references public.profiles(id) on delete cascade,
 client_record_id uuid not null, name text not null check(length(name) between 1 and 80),
 emoji text not null default '🎯', target_minor bigint not null check(target_minor>0),
 saved_minor bigint not null default 0 check(saved_minor>=0),
 currency_code text not null default 'ETB' check(currency_code ~ '^[A-Z]{3}$'),
 deadline timestamptz, created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(), deleted_at timestamptz, unique(user_id,client_record_id)
);
create table if not exists public.user_preferences (
 user_id uuid primary key references public.profiles(id) on delete cascade,
 language text not null default 'EN' check(language in ('EN','AM','OM')),
 ethiopian_calendar boolean not null default false,
 theme text not null default 'DARK' check(theme in ('SYSTEM','DARK','LIGHT')),
 hide_amounts boolean not null default false, notify_expense boolean not null default true,
 notify_income boolean not null default false, reminders boolean not null default true,
 default_ledger text not null default 'PERSONAL' check(default_ledger in ('PERSONAL','BUSINESS')),
 updated_at timestamptz not null default now()
);

create or replace function public.set_updated_at()
returns trigger language plpgsql set search_path=public as $$
begin new.updated_at=now(); new.sync_version=coalesce(old.sync_version,0)+1; return new; end; $$;
drop trigger if exists transactions_set_updated_at on public.transactions;
create trigger transactions_set_updated_at before update on public.transactions for each row execute function public.set_updated_at();
drop trigger if exists budgets_set_updated_at on public.budgets;
create trigger budgets_set_updated_at before update on public.budgets for each row execute function public.set_updated_at();
drop trigger if exists goals_set_updated_at on public.goals;
create trigger goals_set_updated_at before update on public.goals for each row execute function public.set_updated_at();
drop trigger if exists preferences_set_updated_at on public.user_preferences;
create trigger preferences_set_updated_at before update on public.user_preferences for each row execute function public.set_updated_at();

create or replace function public.handle_new_user()
returns trigger language plpgsql security definer set search_path=public as $$
declare chosen_type text;
begin
 chosen_type := case when new.raw_user_meta_data->>'account_type' in ('Business Owner','Student','Employee','Personal User')
 then new.raw_user_meta_data->>'account_type' else 'Personal User' end;
 insert into public.profiles(id,display_name,account_type)
 values(new.id,coalesce(new.raw_user_meta_data->>'display_name',new.raw_user_meta_data->>'name'),chosen_type)
 on conflict(id) do nothing;
 insert into public.user_preferences(user_id) values(new.id) on conflict(user_id) do nothing;
 return new;
end; $$;
revoke execute on function public.handle_new_user() from public,anon,authenticated;

alter table public.categories enable row level security;
alter table public.transactions enable row level security;
alter table public.budgets enable row level security;
alter table public.merchant_rules enable row level security;
alter table public.goals enable row level security;
alter table public.user_preferences enable row level security;

create policy "Users read system and own categories" on public.categories for select to authenticated using(user_id is null or user_id=(select auth.uid()));
create policy "Users create custom categories" on public.categories for insert to authenticated with check(user_id=(select auth.uid()) and system_key is null);
create policy "Users update custom categories" on public.categories for update to authenticated using(user_id=(select auth.uid()) and system_key is null) with check(user_id=(select auth.uid()) and system_key is null);
create policy "Users delete custom categories" on public.categories for delete to authenticated using(user_id=(select auth.uid()) and system_key is null);

create policy "Users read own transactions" on public.transactions for select to authenticated using(user_id=(select auth.uid()));
create policy "Users create own transactions" on public.transactions for insert to authenticated with check(user_id=(select auth.uid()) and (category_id is null or exists(select 1 from public.categories c where c.id=category_id and (c.user_id is null or c.user_id=(select auth.uid())))));
create policy "Users update own transactions" on public.transactions for update to authenticated using(user_id=(select auth.uid())) with check(user_id=(select auth.uid()) and (category_id is null or exists(select 1 from public.categories c where c.id=category_id and (c.user_id is null or c.user_id=(select auth.uid())))));
create policy "Users delete own transactions" on public.transactions for delete to authenticated using(user_id=(select auth.uid()));

create policy "Users manage own budgets" on public.budgets for all to authenticated using(user_id=(select auth.uid())) with check(user_id=(select auth.uid()) and (category_id is null or exists(select 1 from public.categories c where c.id=category_id and (c.user_id is null or c.user_id=(select auth.uid())))));
create policy "Users manage own merchant rules" on public.merchant_rules for all to authenticated using(user_id=(select auth.uid())) with check(user_id=(select auth.uid()) and (category_id is null or exists(select 1 from public.categories c where c.id=category_id and (c.user_id is null or c.user_id=(select auth.uid())))));
create policy "Users manage own goals" on public.goals for all to authenticated using(user_id=(select auth.uid())) with check(user_id=(select auth.uid()));
create policy "Users read own preferences" on public.user_preferences for select to authenticated using(user_id=(select auth.uid()));
create policy "Users create own preferences" on public.user_preferences for insert to authenticated with check(user_id=(select auth.uid()));
create policy "Users update own preferences" on public.user_preferences for update to authenticated using(user_id=(select auth.uid())) with check(user_id=(select auth.uid()));

grant select,insert,update,delete on public.categories,public.transactions,public.budgets,public.merchant_rules,public.goals,public.user_preferences to authenticated;

create or replace function public.admin_platform_overview()
returns jsonb language plpgsql security definer set search_path=public as $$
begin
 if not public.is_admin() then raise exception 'not_authorized' using errcode='42501'; end if;
 return jsonb_build_object(
 'registered_users',(select count(*) from public.profiles),
 'active_users',(select count(*) from public.profiles where account_status='active'),
 'android_installations',(select count(*) from public.device_installations where platform='android'),
 'ios_installations',(select count(*) from public.device_installations where platform='ios'),
 'active_installations_30d',(select count(*) from public.device_installations where last_seen_at>=now()-interval '30 days'),
 'active_releases',(select count(*) from public.app_releases where status='active'),
 'published_announcements',(select count(*) from public.announcements where status='published'),
 'active_campaigns',(select count(*) from public.ad_campaigns where status='active'),
 'transactions_total',(select count(*) from public.transactions where deleted_at is null and state<>'SKIPPED'),
 'income_transactions',(select count(*) from public.transactions where deleted_at is null and state<>'SKIPPED' and type='INCOME'),
 'expense_transactions',(select count(*) from public.transactions where deleted_at is null and state<>'SKIPPED' and type='EXPENSE'),
 'announcement_opens',(select count(*) from public.announcement_events where event_type='opened'),
 'campaign_impressions',(select count(*) from public.campaign_events where event_type='impression'),
 'campaign_clicks',(select count(*) from public.campaign_events where event_type='click'));
end; $$;
revoke execute on function public.admin_platform_overview() from public,anon;
grant execute on function public.admin_platform_overview() to authenticated;
