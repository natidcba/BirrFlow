-- BirrFlow shared backend foundation (Supabase / PostgreSQL)
-- Apply with Supabase CLI or the Supabase SQL Editor.
create extension if not exists pgcrypto;

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text,
  phone text,
  account_status text not null default 'active' check (account_status in ('active','restricted','suspended')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create table if not exists public.admin_roles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  role text not null check (role in ('owner','admin','support','analyst')),
  created_at timestamptz not null default now()
);
create table if not exists public.announcements (
  id uuid primary key default gen_random_uuid(),
  title text not null check (length(title) between 1 and 140),
  body text not null check (length(body) between 1 and 5000),
  status text not null default 'draft' check (status in ('draft','published','archived')),
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  published_at timestamptz
);
create table if not exists public.audit_logs (
  id bigint generated always as identity primary key,
  actor_id uuid references auth.users(id),
  action text not null,
  target_type text,
  target_id text,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);
create table if not exists public.platform_events (
  id bigint generated always as identity primary key,
  actor_id uuid references auth.users(id),
  event_type text not null,
  category text not null check (category in ('security','accounts','system')),
  summary text not null,
  created_at timestamptz not null default now()
);

-- Automatically provision a profile when a new Supabase Auth identity is created.
create or replace function public.handle_new_user()
returns trigger language plpgsql security definer
set search_path = public
as $$
begin
  insert into public.profiles(id, display_name)
  values (new.id, coalesce(new.raw_user_meta_data->>'display_name', new.raw_user_meta_data->>'name'))
  on conflict (id) do nothing;
  return new;
end;
$$;
drop trigger if exists on_auth_user_created_birrflow on auth.users;
create trigger on_auth_user_created_birrflow
after insert on auth.users
for each row execute procedure public.handle_new_user();

create or replace function public.is_admin()
returns boolean language sql stable security definer
set search_path = public
as $$
  select exists (select 1 from public.admin_roles
    where user_id = auth.uid() and role in ('owner','admin','support','analyst'));
$$;
create or replace function public.is_admin_manager()
returns boolean language sql stable security definer
set search_path = public
as $$
  select exists (select 1 from public.admin_roles
    where user_id = auth.uid() and role in ('owner','admin'));
$$;

create or replace function public.admin_overview()
returns jsonb language plpgsql stable security definer
set search_path = public
as $$
begin
  if not public.is_admin() then raise exception 'not_authorized' using errcode = '42501'; end if;
  return jsonb_build_object(
    'registered_users', (select count(*) from public.profiles),
    'active_users', (select count(*) from public.profiles where account_status = 'active'),
    'restricted_users', (select count(*) from public.profiles where account_status = 'restricted'),
    'suspended_users', (select count(*) from public.profiles where account_status = 'suspended'),
    'published_announcements', (select count(*) from public.announcements where status = 'published')
  );
end;
$$;

create or replace function public.admin_list_users(p_search text default '', p_limit integer default 50, p_offset integer default 0)
returns table(id uuid, display_name text, account_status text, created_at timestamptz)
language plpgsql stable security definer set search_path = public
as $$
begin
  if not public.is_admin() then raise exception 'not_authorized' using errcode = '42501'; end if;
  return query
    select p.id, p.display_name, p.account_status, p.created_at
    from public.profiles p
    where coalesce(p.display_name,'') ilike '%' || coalesce(left(p_search,80),'') || '%'
    order by p.created_at desc
    limit greatest(1, least(p_limit,100)) offset greatest(p_offset,0);
end;
$$;

create or replace function public.admin_set_user_status(p_user_id uuid, p_status text)
returns void language plpgsql security definer set search_path = public
as $$
declare previous_status text;
begin
  if not public.is_admin_manager() then raise exception 'not_authorized' using errcode = '42501'; end if;
  if p_status not in ('active','restricted','suspended') then raise exception 'invalid_status'; end if;
  if p_user_id = auth.uid() and p_status = 'suspended' then raise exception 'cannot_suspend_self'; end if;
  select account_status into previous_status from public.profiles where id = p_user_id for update;
  if not found then raise exception 'user_not_found'; end if;
  update public.profiles set account_status = p_status, updated_at = now() where id = p_user_id;
  insert into public.audit_logs(actor_id,action,target_type,target_id,metadata)
  values(auth.uid(),'user_status_changed','profile',p_user_id::text,
    jsonb_build_object('from',previous_status,'to',p_status));
end;
$$;

create or replace function public.admin_save_announcement(p_title text, p_body text, p_publish boolean default false)
returns uuid language plpgsql security definer set search_path = public
as $$
declare new_id uuid;
begin
  if not public.is_admin_manager() then raise exception 'not_authorized' using errcode = '42501'; end if;
  if length(trim(coalesce(p_title,''))) not between 1 and 140 then raise exception 'invalid_title'; end if;
  if length(trim(coalesce(p_body,''))) not between 1 and 5000 then raise exception 'invalid_body'; end if;
  insert into public.announcements(title,body,status,created_by,published_at)
  values(trim(p_title),trim(p_body),case when p_publish then 'published' else 'draft' end,auth.uid(),
    case when p_publish then now() else null end)
  returning id into new_id;
  insert into public.audit_logs(actor_id,action,target_type,target_id)
  values(auth.uid(),case when p_publish then 'announcement_published' else 'announcement_drafted' end,'announcement',new_id::text);
  return new_id;
end;
$$;

alter table public.profiles enable row level security;
alter table public.admin_roles enable row level security;
alter table public.announcements enable row level security;
alter table public.audit_logs enable row level security;
alter table public.platform_events enable row level security;

drop policy if exists "Users read own profile" on public.profiles;
create policy "Users read own profile" on public.profiles for select to authenticated using (id = auth.uid() or public.is_admin());
drop policy if exists "Users update own profile" on public.profiles;
create policy "Users update own profile" on public.profiles for update to authenticated using (id = auth.uid()) with check (id = auth.uid());
drop policy if exists "Admins read roles" on public.admin_roles;
create policy "Admins read roles" on public.admin_roles for select to authenticated using (public.is_admin());
drop policy if exists "Admins read announcements" on public.announcements;
create policy "Admins read announcements" on public.announcements for select to authenticated using (public.is_admin());
drop policy if exists "Managers manage announcements" on public.announcements;
create policy "Managers manage announcements" on public.announcements for all to authenticated using (public.is_admin_manager()) with check (public.is_admin_manager());
drop policy if exists "Admins read audit logs" on public.audit_logs;
create policy "Admins read audit logs" on public.audit_logs for select to authenticated using (public.is_admin());
drop policy if exists "Admins read platform events" on public.platform_events;
create policy "Admins read platform events" on public.platform_events for select to authenticated using (public.is_admin());

revoke all on function public.is_admin() from public;
revoke all on function public.is_admin_manager() from public;
revoke all on function public.admin_overview() from public;
revoke all on function public.admin_list_users(text,integer,integer) from public;
revoke all on function public.admin_set_user_status(uuid,text) from public;
revoke all on function public.admin_save_announcement(text,text,boolean) from public;
grant execute on function public.is_admin(), public.is_admin_manager(),
  public.admin_overview(), public.admin_list_users(text,integer,integer),
  public.admin_set_user_status(uuid,text), public.admin_save_announcement(text,text,boolean)
to authenticated;

-- Bootstrap once, after creating the first Auth account:
-- insert into public.admin_roles(user_id, role) values ('AUTH_USER_UUID', 'owner');
-- Only owner/admin can change account status or publish announcements.
-- Never ship the Supabase service_role key in either Android app.
-- Financial ledger tables are intentionally not exposed by this admin API.
