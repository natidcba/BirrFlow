-- Guard campaign and release activation until delivery and signed-store pipelines are ready.
alter table public.ad_campaigns
 add constraint ad_campaigns_https_urls
 check (creative_url like 'https://%' and destination_url like 'https://%');

create or replace function public.admin_save_release(
 p_platform text,p_version text,p_build_number integer,p_channel text,p_status text,
 p_minimum_version text,p_recommended_version text,p_rollout_percentage integer,p_release_notes text,p_store_url text
) returns uuid language plpgsql security definer set search_path=public as $$
declare new_id uuid;
begin
 if not public.is_admin_manager() then raise exception 'not_authorized' using errcode='42501'; end if;
 if p_platform not in ('android','ios') or p_channel not in ('internal','beta','production')
 or p_status<>'draft' or p_build_number<=0 or p_rollout_percentage not between 0 and 100 then
 raise exception 'invalid_release_or_release_activation_not_enabled'; end if;
 insert into public.app_releases(platform,version,build_number,channel,status,minimum_supported_version,
 recommended_version,rollout_percentage,release_notes,store_url,created_by)
 values(p_platform,p_version,p_build_number,p_channel,'draft',p_minimum_version,p_recommended_version,
 0,coalesce(p_release_notes,''),p_store_url,auth.uid()) returning id into new_id;
 insert into public.audit_logs(actor_id,action,target_type,target_id,metadata)
 values(auth.uid(),'release_draft_created','app_release',new_id::text,
 jsonb_build_object('platform',p_platform,'version',p_version,'build',p_build_number));
 return new_id;
end; $$;

create or replace function public.admin_save_campaign(
 p_title text,p_creative_url text,p_destination_url text,p_platform text,p_target_language text,
 p_minimum_app_version text,p_frequency_cap integer,p_status text,p_starts_at timestamptz,p_ends_at timestamptz
) returns uuid language plpgsql security definer set search_path=public as $$
declare new_id uuid;
begin
 if not public.is_admin_manager() then raise exception 'not_authorized' using errcode='42501'; end if;
 if length(trim(coalesce(p_title,''))) not between 1 and 140 or p_platform not in ('android','ios','both')
 or p_status<>'draft' or p_frequency_cap not between 1 and 20 or p_creative_url not like 'https://%'
 or p_destination_url not like 'https://%'
 or (p_ends_at is not null and p_starts_at is not null and p_ends_at<=p_starts_at) then
 raise exception 'invalid_campaign_or_campaign_activation_not_enabled'; end if;
 insert into public.ad_campaigns(title,creative_url,destination_url,platform_target,target_language,
 minimum_app_version,frequency_cap,status,starts_at,ends_at,created_by)
 values(trim(p_title),p_creative_url,p_destination_url,p_platform,p_target_language,
 p_minimum_app_version,p_frequency_cap,'draft',p_starts_at,p_ends_at,auth.uid())
 returning id into new_id;
 insert into public.audit_logs(actor_id,action,target_type,target_id,metadata)
 values(auth.uid(),'campaign_draft_created','ad_campaign',new_id::text,jsonb_build_object('platform',p_platform,'status','draft'));
 return new_id;
end; $$;

revoke execute on function public.admin_save_release(text,text,integer,text,text,text,text,integer,text,text) from public,anon;
revoke execute on function public.admin_save_campaign(text,text,text,text,text,text,integer,text,timestamptz,timestamptz) from public,anon;
grant execute on function public.admin_save_release(text,text,integer,text,text,text,text,integer,text,text),
 public.admin_save_campaign(text,text,text,text,text,text,integer,text,timestamptz,timestamptz) to authenticated;
