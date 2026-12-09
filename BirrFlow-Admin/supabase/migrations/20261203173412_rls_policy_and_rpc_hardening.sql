-- Tighten function grants and consolidate RLS policies.
revoke execute on function public.handle_new_user() from public, anon, authenticated;
revoke execute on function public.is_admin() from public, anon;
revoke execute on function public.is_admin_manager() from public, anon;
grant execute on function public.is_admin(), public.is_admin_manager() to authenticated;
revoke execute on function public.admin_overview() from public, anon;
revoke execute on function public.admin_list_users(text,integer,integer) from public, anon;
revoke execute on function public.admin_set_user_status(uuid,text) from public, anon;
revoke execute on function public.admin_save_announcement(text,text,boolean) from public, anon;
revoke execute on function public.admin_publish_announcement(text,text,text,timestamptz,timestamptz,text) from public, anon;
revoke execute on function public.admin_save_release(text,text,integer,text,text,text,text,integer,text,text) from public, anon;
revoke execute on function public.admin_upsert_remote_config(text,text,jsonb,boolean) from public, anon;
revoke execute on function public.admin_save_campaign(text,text,text,text,text,text,integer,text,timestamptz,timestamptz) from public, anon;
revoke execute on function public.admin_platform_overview() from public, anon;

drop policy if exists "Users read own profile" on public.profiles;
create policy "Users and admins read profiles" on public.profiles for select to authenticated using(id=(select auth.uid()) or (select public.is_admin()));

drop policy if exists "Admins read announcements" on public.announcements;
drop policy if exists "Users read published announcements" on public.announcements;
create policy "Authenticated read announcements" on public.announcements for select to authenticated using(status='published' or (select public.is_admin()));
create policy "Anonymous read published announcements" on public.announcements for select to anon using(status='published');

drop policy if exists "Admins read releases" on public.app_releases;
drop policy if exists "Clients read active releases" on public.app_releases;
create policy "Authenticated read releases" on public.app_releases for select to authenticated using(status='active' or (select public.is_admin()));
create policy "Anonymous read active releases" on public.app_releases for select to anon using(status='active');

drop policy if exists "Admins read remote config" on public.remote_config;
drop policy if exists "Clients read enabled remote config" on public.remote_config;
create policy "Authenticated read remote config" on public.remote_config for select to authenticated using(enabled or (select public.is_admin()));
create policy "Anonymous read enabled remote config" on public.remote_config for select to anon using(enabled);

drop policy if exists "Admins read campaigns" on public.ad_campaigns;
drop policy if exists "Clients read active campaigns" on public.ad_campaigns;
create policy "Authenticated read campaigns" on public.ad_campaigns for select to authenticated using(
 (status='active' and (starts_at is null or starts_at<=now()) and (ends_at is null or ends_at>now())) or (select public.is_admin()));
create policy "Anonymous read active campaigns" on public.ad_campaigns for select to anon using(
 status='active' and (starts_at is null or starts_at<=now()) and (ends_at is null or ends_at>now()));

drop policy if exists "Users manage their own device installations" on public.device_installations;
drop policy if exists "Admins read device installations" on public.device_installations;
create policy "Users and admins read device installations" on public.device_installations for select to authenticated using(user_id=(select auth.uid()) or (select public.is_admin()));
create policy "Users register own installations" on public.device_installations for insert to authenticated with check(user_id=(select auth.uid()));
create policy "Users update own installations" on public.device_installations for update to authenticated using(user_id=(select auth.uid())) with check(user_id=(select auth.uid()));

drop policy if exists "Users read own announcement events" on public.announcement_events;
drop policy if exists "Admins read announcement events" on public.announcement_events;
create policy "Users and admins read announcement events" on public.announcement_events for select to authenticated using(user_id=(select auth.uid()) or (select public.is_admin()));
drop policy if exists "Users read own campaign events" on public.campaign_events;
drop policy if exists "Admins read campaign events" on public.campaign_events;
create policy "Users and admins read campaign events" on public.campaign_events for select to authenticated using(user_id=(select auth.uid()) or (select public.is_admin()));

drop policy if exists "Users record own announcement events" on public.announcement_events;
create policy "Users record eligible announcement events" on public.announcement_events for insert to authenticated with check(
 user_id=(select auth.uid()) and exists(select 1 from public.announcements a where a.id=announcement_id and a.status='published'
 and (a.platform_target='both' or a.platform_target=platform) and (a.starts_at is null or a.starts_at<=now()) and (a.ends_at is null or a.ends_at>now())));
drop policy if exists "Users record campaign events" on public.campaign_events;
create policy "Users record eligible campaign events" on public.campaign_events for insert to authenticated with check(
 user_id=(select auth.uid()) and exists(select 1 from public.ad_campaigns c where c.id=campaign_id and c.status='active'
 and (c.platform_target='both' or c.platform_target=platform) and (c.starts_at is null or c.starts_at<=now()) and (c.ends_at is null or c.ends_at>now())));
