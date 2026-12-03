-- BirrFlow platform-control foundation and privilege hardening.
drop policy if exists "Users update own profile" on public.profiles;
create policy "Users update own profile" on public.profiles for update to authenticated
using (id = (select auth.uid())) with check (id = (select auth.uid()));
revoke update on public.profiles from authenticated;
grant update (display_name, phone) on public.profiles to authenticated;

drop policy if exists "Managers manage announcements" on public.announcements;
drop policy if exists "Admins read announcements" on public.announcements;
create policy "Admins read announcements" on public.announcements for select to authenticated using (public.is_admin());
create policy "Users read published announcements" on public.announcements for select to anon, authenticated using (status = 'published');
alter table public.announcements
 add column if not exists platform_target text not null default 'both' check (platform_target in ('android','ios','both')),
 add column if not exists starts_at timestamptz, add column if not exists ends_at timestamptz, add column if not exists language_code text;

create table if not exists public.device_installations (
 id uuid primary key default gen_random_uuid(), user_id uuid not null references public.profiles(id) on delete cascade,
 installation_id uuid not null, platform text not null check (platform in ('android','ios')),
 app_version text not null, build_number integer, language_code text, last_seen_at timestamptz not null default now(),
 created_at timestamptz not null default now(), unique(user_id,installation_id)
);
create table if not exists public.app_releases (
 id uuid primary key default gen_random_uuid(), platform text not null check(platform in ('android','ios')),
 version text not null, build_number integer not null check(build_number>0),
 channel text not null default 'production' check(channel in ('internal','beta','production')),
 status text not null default 'draft' check(status in ('draft','scheduled','active','paused','retired')),
 minimum_supported_version text, recommended_version text,
 rollout_percentage integer not null default 0 check(rollout_percentage between 0 and 100),
 release_notes text not null default '', store_url text, scheduled_at timestamptz, published_at timestamptz,
 created_by uuid references auth.users(id), created_at timestamptz not null default now(),
 unique(platform,channel,build_number)
);
create table if not exists public.remote_config (
 config_key text primary key check(config_key ~ '^[a-z][a-z0-9_.-]{1,79}$'),
 platform_target text not null default 'both' check(platform_target in ('android','ios','both')),
 config_value jsonb not null, enabled boolean not null default true,
 updated_by uuid references auth.users(id), updated_at timestamptz not null default now()
);
create table if not exists public.ad_campaigns (
 id uuid primary key default gen_random_uuid(), title text not null check(length(title) between 1 and 140),
 creative_url text not null, destination_url text not null,
 platform_target text not null default 'both' check(platform_target in ('android','ios','both')),
 target_language text, minimum_app_version text, frequency_cap integer not null default 3 check(frequency_cap between 1 and 20),
 status text not null default 'draft' check(status in ('draft','scheduled','active','paused','archived')),
 starts_at timestamptz, ends_at timestamptz, sponsored_label text not null default 'Sponsored',
 created_by uuid references auth.users(id), created_at timestamptz not null default now()
);
create table if not exists public.announcement_events (
 id bigint generated always as identity primary key, announcement_id uuid not null references public.announcements(id) on delete cascade,
 user_id uuid not null references public.profiles(id) on delete cascade,
 platform text not null check(platform in ('android','ios')),
 event_type text not null check(event_type in ('received','opened','dismissed')), created_at timestamptz not null default now()
);
create table if not exists public.campaign_events (
 id bigint generated always as identity primary key, campaign_id uuid not null references public.ad_campaigns(id) on delete cascade,
 user_id uuid references public.profiles(id) on delete set null,
 platform text not null check(platform in ('android','ios')),
 event_type text not null check(event_type in ('impression','click','conversion')), created_at timestamptz not null default now()
);
create index if not exists idx_device_installations_user on public.device_installations(user_id);
create index if not exists idx_device_installations_platform_seen on public.device_installations(platform,last_seen_at desc);
create index if not exists idx_app_releases_lookup on public.app_releases(platform,channel,status,build_number desc);
create index if not exists idx_announcement_events_announcement on public.announcement_events(announcement_id,created_at desc);
create index if not exists idx_campaign_events_campaign on public.campaign_events(campaign_id,created_at desc);

alter table public.device_installations enable row level security;
alter table public.app_releases enable row level security;
alter table public.remote_config enable row level security;
alter table public.ad_campaigns enable row level security;
alter table public.announcement_events enable row level security;
alter table public.campaign_events enable row level security;
create policy "Users manage their own device installations" on public.device_installations for all to authenticated using(user_id=(select auth.uid())) with check(user_id=(select auth.uid()));
create policy "Admins read device installations" on public.device_installations for select to authenticated using(public.is_admin());
create policy "Clients read active releases" on public.app_releases for select to anon,authenticated using(status='active');
create policy "Admins read releases" on public.app_releases for select to authenticated using(public.is_admin());
create policy "Clients read enabled remote config" on public.remote_config for select to anon,authenticated using(enabled=true);
create policy "Admins read remote config" on public.remote_config for select to authenticated using(public.is_admin());
create policy "Clients read active campaigns" on public.ad_campaigns for select to anon,authenticated using(status='active' and (starts_at is null or starts_at<=now()) and (ends_at is null or ends_at>now()));
create policy "Admins read campaigns" on public.ad_campaigns for select to authenticated using(public.is_admin());
create policy "Users record own announcement events" on public.announcement_events for insert to authenticated with check(user_id=(select auth.uid()));
create policy "Users read own announcement events" on public.announcement_events for select to authenticated using(user_id=(select auth.uid()));
create policy "Admins read announcement events" on public.announcement_events for select to authenticated using(public.is_admin());
create policy "Users record campaign events" on public.campaign_events for insert to authenticated with check(user_id=(select auth.uid()));
create policy "Users read own campaign events" on public.campaign_events for select to authenticated using(user_id=(select auth.uid()));
create policy "Admins read campaign events" on public.campaign_events for select to authenticated using(public.is_admin());
grant select on public.announcements,public.app_releases,public.remote_config,public.ad_campaigns to anon,authenticated;
grant select,insert,update on public.device_installations to authenticated;
grant select,insert on public.announcement_events,public.campaign_events to authenticated;

create or replace function public.admin_publish_announcement(p_title text,p_body text,p_platform text default 'both',p_starts_at timestamptz default now(),p_ends_at timestamptz default null,p_language_code text default null)
returns uuid language plpgsql security definer set search_path=public as $$
declare new_id uuid;
begin
 if not public.is_admin_manager() then raise exception 'not_authorized' using errcode='42501'; end if;
 if length(trim(coalesce(p_title,''))) not between 1 and 140 then raise exception 'invalid_title'; end if;
 if length(trim(coalesce(p_body,''))) not between 1 and 5000 then raise exception 'invalid_body'; end if;
 if p_platform not in ('android','ios','both') then raise exception 'invalid_platform'; end if;
 if p_ends_at is not null and p_starts_at is not null and p_ends_at<=p_starts_at then raise exception 'invalid_schedule'; end if;
 insert into public.announcements(title,body,status,created_by,published_at,platform_target,starts_at,ends_at,language_code)
 values(trim(p_title),trim(p_body),'published',auth.uid(),now(),p_platform,p_starts_at,p_ends_at,p_language_code) returning id into new_id;
 insert into public.audit_logs(actor_id,action,target_type,target_id,metadata)
 values(auth.uid(),'announcement_published','announcement',new_id::text,jsonb_build_object('platform',p_platform,'starts_at',p_starts_at,'ends_at',p_ends_at));
 return new_id;
end; $$;

create or replace function public.admin_save_release(p_platform text,p_version text,p_build_number integer,p_channel text,p_status text,p_minimum_version text,p_recommended_version text,p_rollout_percentage integer,p_release_notes text,p_store_url text)
returns uuid language plpgsql security definer set search_path=public as $$
declare new_id uuid;
begin
 if not public.is_admin_manager() then raise exception 'not_authorized' using errcode='42501'; end if;
 if p_platform not in ('android','ios') or p_channel not in ('internal','beta','production') or p_status not in ('draft','scheduled','active','paused','retired') or p_build_number<=0 or p_rollout_percentage not between 0 and 100 then raise exception 'invalid_release'; end if;
 insert into public.app_releases(platform,version,build_number,channel,status,minimum_supported_version,recommended_version,rollout_percentage,release_notes,store_url,created_by,published_at)
 values(p_platform,p_version,p_build_number,p_channel,p_status,p_minimum_version,p_recommended_version,p_rollout_percentage,coalesce(p_release_notes,''),p_store_url,auth.uid(),case when p_status='active' then now() else null end) returning id into new_id;
 insert into public.audit_logs(actor_id,action,target_type,target_id,metadata) values(auth.uid(),'release_created','app_release',new_id::text,jsonb_build_object('platform',p_platform,'version',p_version,'build',p_build_number,'status',p_status));
 return new_id;
end; $$;

create or replace function public.admin_upsert_remote_config(p_key text,p_platform text,p_value jsonb,p_enabled boolean default true)
returns void language plpgsql security definer set search_path=public as $$
begin
 if not public.is_admin_manager() then raise exception 'not_authorized' using errcode='42501'; end if;
 if p_platform not in ('android','ios','both') or p_key !~ '^[a-z][a-z0-9_.-]{1,79}$' then raise exception 'invalid_config'; end if;
 insert into public.remote_config(config_key,platform_target,config_value,enabled,updated_by,updated_at)
 values(p_key,p_platform,coalesce(p_value,'{}'::jsonb),coalesce(p_enabled,true),auth.uid(),now())
 on conflict(config_key) do update set platform_target=excluded.platform_target,config_value=excluded.config_value,enabled=excluded.enabled,updated_by=excluded.updated_by,updated_at=now();
 insert into public.audit_logs(actor_id,action,target_type,target_id,metadata) values(auth.uid(),'remote_config_updated','remote_config',p_key,jsonb_build_object('platform',p_platform,'enabled',p_enabled));
end; $$;

create or replace function public.admin_save_campaign(p_title text,p_creative_url text,p_destination_url text,p_platform text,p_target_language text,p_minimum_app_version text,p_frequency_cap integer,p_status text,p_starts_at timestamptz,p_ends_at timestamptz)
returns uuid language plpgsql security definer set search_path=public as $$
declare new_id uuid;
begin
 if not public.is_admin_manager() then raise exception 'not_authorized' using errcode='42501'; end if;
 if length(trim(coalesce(p_title,''))) not between 1 and 140 or p_platform not in ('android','ios','both') or p_status not in ('draft','scheduled','active','paused','archived') or p_frequency_cap not between 1 and 20 or (p_ends_at is not null and p_starts_at is not null and p_ends_at<=p_starts_at) then raise exception 'invalid_campaign'; end if;
 insert into public.ad_campaigns(title,creative_url,destination_url,platform_target,target_language,minimum_app_version,frequency_cap,status,starts_at,ends_at,created_by)
 values(trim(p_title),p_creative_url,p_destination_url,p_platform,p_target_language,p_minimum_app_version,p_frequency_cap,p_status,p_starts_at,p_ends_at,auth.uid()) returning id into new_id;
 insert into public.audit_logs(actor_id,action,target_type,target_id,metadata) values(auth.uid(),'campaign_created','ad_campaign',new_id::text,jsonb_build_object('platform',p_platform,'status',p_status));
 return new_id;
end; $$;

create or replace function public.admin_platform_overview()
returns jsonb language plpgsql stable security definer set search_path=public as $$
begin
 if not public.is_admin() then raise exception 'not_authorized' using errcode='42501'; end if;
 return jsonb_build_object(
 'registered_users',(select count(*) from public.profiles),
 'android_installations',(select count(*) from public.device_installations where platform='android'),
 'ios_installations',(select count(*) from public.device_installations where platform='ios'),
 'active_installations_30d',(select count(*) from public.device_installations where last_seen_at>=now()-interval '30 days'),
 'active_releases',(select count(*) from public.app_releases where status='active'),
 'published_announcements',(select count(*) from public.announcements where status='published'),
 'active_campaigns',(select count(*) from public.ad_campaigns where status='active'),
 'announcement_opens',(select count(*) from public.announcement_events where event_type='opened'),
 'campaign_impressions',(select count(*) from public.campaign_events where event_type='impression'),
 'campaign_clicks',(select count(*) from public.campaign_events where event_type='click'));
end; $$;

revoke all on function public.admin_publish_announcement(text,text,text,timestamptz,timestamptz,text) from public;
revoke all on function public.admin_save_release(text,text,integer,text,text,text,text,integer,text,text) from public;
revoke all on function public.admin_upsert_remote_config(text,text,jsonb,boolean) from public;
revoke all on function public.admin_save_campaign(text,text,text,text,text,text,integer,text,timestamptz,timestamptz) from public;
revoke all on function public.admin_platform_overview() from public;
grant execute on function public.admin_publish_announcement(text,text,text,timestamptz,timestamptz,text),public.admin_save_release(text,text,integer,text,text,text,text,integer,text,text),public.admin_upsert_remote_config(text,text,jsonb,boolean),public.admin_save_campaign(text,text,text,text,text,text,integer,text,timestamptz,timestamptz),public.admin_platform_overview() to authenticated;
