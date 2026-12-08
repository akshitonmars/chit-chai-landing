-- Chit Chai Profile Media, Anonymous Persona, and 1-on-1 Stall Privacy Rules
-- Run this migration once in your Supabase Dashboard -> SQL Editor.

alter table public.profiles
  add column if not exists avatar_url text not null default '',
  add column if not exists banner_url text not null default '',
  add column if not exists anonymous_enabled boolean not null default false,
  add column if not exists anon_alias text not null default '',
  add column if not exists anon_bio text not null default '',
  add column if not exists anon_avatar_color text not null default '#0D0D0D',
  add column if not exists anon_avatar_url text not null default '',
  add column if not exists anon_banner_url text not null default '',
  add column if not exists reveal_public_to_friends_in_stalls boolean not null default true,
  add column if not exists joined_stall_ids jsonb not null default '[]'::jsonb;

-- Storage bucket for public & anonymous profile photos and banners
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'profile-media',
  'profile-media',
  true,
  5242880,
  array['image/jpeg', 'image/png', 'image/webp']
)
on conflict (id) do update
  set public = excluded.public,
      file_size_limit = excluded.file_size_limit,
      allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "Public can view profile media" on storage.objects;
create policy "Public can view profile media"
  on storage.objects
  for select
  to public
  using (bucket_id = 'profile-media');

drop policy if exists "Users can upload own profile media" on storage.objects;
create policy "Users can upload own profile media"
  on storage.objects
  for insert
  to authenticated
  with check (
    bucket_id = 'profile-media'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "Users can update own profile media" on storage.objects;
create policy "Users can update own profile media"
  on storage.objects
  for update
  to authenticated
  using (
    bucket_id = 'profile-media'
    and (storage.foldername(name))[1] = auth.uid()::text
  )
  with check (
    bucket_id = 'profile-media'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "Users can delete own profile media" on storage.objects;
create policy "Users can delete own profile media"
  on storage.objects
  for delete
  to authenticated
  using (
    bucket_id = 'profile-media'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

-- Refresh direct chat directory RPCs to also return profile avatar & banner URLs
drop function if exists public.search_chat_users(text, int);
create function public.search_chat_users(
  search_query text default '',
  max_results int default 20
)
returns table (
  id uuid,
  username text,
  full_name text,
  avatar_color text,
  avatar_url text,
  banner_url text,
  bio text,
  city text
)
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
  cleaned text;
  escaped text;
  lim int := greatest(1, least(coalesce(max_results, 20), 50));
begin
  if me is null then
    raise exception 'Authentication required';
  end if;

  cleaned := ltrim(btrim(coalesce(search_query, '')), '@');
  escaped := replace(replace(replace(cleaned, '\', '\\'), '%', '\%'), '_', '\_');

  return query
  select
    p.id,
    p.username,
    coalesce(nullif(btrim(p.full_name), ''), '@' || p.username) as full_name,
    coalesce(nullif(btrim(p.avatar_color), ''), '#FFCC00') as avatar_color,
    coalesce(p.avatar_url, '') as avatar_url,
    coalesce(p.banner_url, '') as banner_url,
    coalesce(p.bio, '') as bio,
    coalesce(p.city, '') as city
  from public.profiles p
  where p.id <> me
    and coalesce(p.profile_completed, false) = true
    and nullif(btrim(coalesce(p.username, '')), '') is not null
    and (
      cleaned = ''
      or p.username ilike '%' || escaped || '%' escape '\'
      or coalesce(p.full_name, '') ilike '%' || escaped || '%' escape '\'
    )
  order by
    case
      when cleaned <> '' and lower(p.username) = lower(cleaned) then 0
      when cleaned <> '' and lower(p.username) like lower(escaped) || '%' escape '\' then 1
      when cleaned <> '' and lower(coalesce(p.full_name, '')) like lower(escaped) || '%' escape '\' then 2
      else 3
    end,
    lower(coalesce(nullif(btrim(p.full_name), ''), p.username)) asc
  limit lim;
end;
$$;

drop function if exists public.get_or_create_direct_conversation(uuid);
create function public.get_or_create_direct_conversation(
  peer_user_id uuid
)
returns table (
  conversation_id uuid,
  peer_id uuid,
  peer_username text,
  peer_full_name text,
  peer_avatar_color text,
  peer_avatar_url text,
  peer_banner_url text,
  peer_bio text,
  peer_city text,
  last_message_text text,
  last_message_sender_id uuid,
  last_message_at timestamptz,
  unread_count bigint
)
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
  a uuid;
  b uuid;
  conv_id uuid;
begin
  if me is null then
    raise exception 'Authentication required';
  end if;
  if peer_user_id is null or peer_user_id = me then
    raise exception 'Select another user to start a conversation.';
  end if;
  if not exists (select 1 from public.profiles p where p.id = peer_user_id) then
    raise exception 'User profile not found.';
  end if;

  a := least(me, peer_user_id);
  b := greatest(me, peer_user_id);

  insert into public.direct_conversations (user_a, user_b)
  values (a, b)
  on conflict (user_a, user_b) do nothing;

  select c.id into conv_id
  from public.direct_conversations c
  where c.user_a = a and c.user_b = b;

  return query
  select
    c.id as conversation_id,
    p.id as peer_id,
    coalesce(p.username, '') as peer_username,
    coalesce(nullif(btrim(p.full_name), ''), '@' || coalesce(p.username, 'member')) as peer_full_name,
    coalesce(nullif(btrim(p.avatar_color), ''), '#FFCC00') as peer_avatar_color,
    coalesce(p.avatar_url, '') as peer_avatar_url,
    coalesce(p.banner_url, '') as peer_banner_url,
    coalesce(p.bio, '') as peer_bio,
    coalesce(p.city, '') as peer_city,
    c.last_message_text,
    c.last_message_sender_id,
    c.last_message_at,
    (
      select count(*)
      from public.direct_messages m
      where m.conversation_id = c.id
        and m.recipient_id = me
        and m.read_at is null
    ) as unread_count
  from public.direct_conversations c
  join public.profiles p on p.id = peer_user_id
  where c.id = conv_id;
end;
$$;

drop function if exists public.list_direct_conversations();
create function public.list_direct_conversations()
returns table (
  conversation_id uuid,
  peer_id uuid,
  peer_username text,
  peer_full_name text,
  peer_avatar_color text,
  peer_avatar_url text,
  peer_banner_url text,
  peer_bio text,
  peer_city text,
  last_message_text text,
  last_message_sender_id uuid,
  last_message_at timestamptz,
  unread_count bigint
)
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
begin
  if me is null then
    raise exception 'Authentication required';
  end if;

  return query
  select
    c.id as conversation_id,
    p.id as peer_id,
    coalesce(p.username, '') as peer_username,
    coalesce(nullif(btrim(p.full_name), ''), '@' || coalesce(p.username, 'member')) as peer_full_name,
    coalesce(nullif(btrim(p.avatar_color), ''), '#FFCC00') as peer_avatar_color,
    coalesce(p.avatar_url, '') as peer_avatar_url,
    coalesce(p.banner_url, '') as peer_banner_url,
    coalesce(p.bio, '') as peer_bio,
    coalesce(p.city, '') as peer_city,
    c.last_message_text,
    c.last_message_sender_id,
    c.last_message_at,
    (
      select count(*)
      from public.direct_messages m
      where m.conversation_id = c.id
        and m.recipient_id = me
        and m.read_at is null
    ) as unread_count
  from public.direct_conversations c
  join public.profiles p
    on p.id = case when c.user_a = me then c.user_b else c.user_a end
  where (c.user_a = me or c.user_b = me)
    and c.last_message_sender_id is not null
  order by c.last_message_at desc;
end;
$$;

-- Resolve how Stall & Sub-Stall participants appear to the signed-in viewer:
-- 1. If anonymous_enabled = false -> everyone sees the Public profile.
-- 2. If anonymous_enabled = true AND reveal_public_to_friends_in_stalls = true
--    AND the viewer shares a 1-on-1 direct_conversation -> viewer sees Public profile.
-- 3. Otherwise -> viewer sees only the Anonymous persona (never leaks user_id, public handle, name, or city).
create or replace function public.resolve_stall_member_profiles(
  target_user_ids uuid[]
)
returns table (
  user_key text,
  is_anonymous boolean,
  display_name text,
  handle text,
  bio text,
  city text,
  avatar_color text,
  avatar_url text,
  banner_url text
)
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
begin
  if me is null then
    raise exception 'Authentication required';
  end if;

  return query
  select
    case
      when not show_public then 'anon_' || left(encode(digest(p.id::text || ':chitchai_stall', 'sha256'), 'hex'), 12)
      else p.id::text
    end as user_key,
    not show_public as is_anonymous,
    case
      when show_public then coalesce(nullif(btrim(p.full_name), ''), '@' || coalesce(p.username, 'member'))
      else coalesce(nullif(btrim(p.anon_alias), ''), 'Anon#' || upper(left(encode(digest(p.id::text, 'sha256'), 'hex'), 4)))
    end as display_name,
    case
      when show_public then '@' || coalesce(p.username, 'member')
      else '@anon-' || left(encode(digest(p.id::text, 'sha256'), 'hex'), 5)
    end as handle,
    case
      when show_public then coalesce(p.bio, '')
      else ''
    end as bio,
    case
      when show_public then coalesce(p.city, '')
      else ''
    end as city,
    case
      when show_public then coalesce(nullif(btrim(p.avatar_color), ''), '#FFCC00')
      else '#0D0D0D'
    end as avatar_color,
    case
      when show_public then coalesce(p.avatar_url, '')
      else ''
    end as avatar_url,
    case
      when show_public then coalesce(p.banner_url, '')
      else ''
    end as banner_url
  from public.profiles p
  cross join lateral (
    select (
      not coalesce(p.anonymous_enabled, false)
      or (
        coalesce(p.reveal_public_to_friends_in_stalls, true)
        and (
          p.id = me
          or exists (
            select 1
            from public.direct_conversations c
            where c.user_a = least(me, p.id)
              and c.user_b = greatest(me, p.id)
          )
        )
      )
    ) as show_public
  ) vis
  where p.id = any(target_user_ids);
end;
$$;

-- Full public profile lookup for viewing another user from 1-on-1 conversations, search, or friends list.
drop function if exists public.get_user_full_profile(uuid);
create function public.get_user_full_profile(
  target_user_id uuid
)
returns table (
  id uuid,
  username text,
  full_name text,
  bio text,
  city text,
  avatar_color text,
  avatar_url text,
  banner_url text,
  interests jsonb,
  joined_stall_ids jsonb,
  joined_stalls_count int,
  friends_count int,
  is_direct_friend boolean
)
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
begin
  if me is null then
    raise exception 'Authentication required';
  end if;

  return query
  select
    p.id,
    coalesce(p.username, '') as username,
    coalesce(nullif(btrim(p.full_name), ''), '@' || coalesce(p.username, 'member')) as full_name,
    coalesce(p.bio, '') as bio,
    coalesce(p.city, '') as city,
    coalesce(nullif(btrim(p.avatar_color), ''), '#FFCC00') as avatar_color,
    coalesce(p.avatar_url, '') as avatar_url,
    coalesce(p.banner_url, '') as banner_url,
    coalesce(p.interests, '[]'::jsonb) as interests,
    coalesce(p.joined_stall_ids, '[]'::jsonb) as joined_stall_ids,
    coalesce(jsonb_array_length(coalesce(p.joined_stall_ids, '[]'::jsonb)), 0)::int as joined_stalls_count,
    (
      select count(*)::int
      from public.direct_conversations c
      where (c.user_a = p.id or c.user_b = p.id)
        and c.last_message_sender_id is not null
    ) as friends_count,
    exists (
      select 1
      from public.direct_conversations dc
      where dc.user_a = least(me, p.id)
        and dc.user_b = greatest(me, p.id)
    ) as is_direct_friend
  from public.profiles p
  where p.id = target_user_id
  limit 1;
end;
$$;

revoke all on function public.search_chat_users(text, int) from public;
grant execute on function public.search_chat_users(text, int) to authenticated;

revoke all on function public.get_or_create_direct_conversation(uuid) from public;
grant execute on function public.get_or_create_direct_conversation(uuid) to authenticated;

revoke all on function public.list_direct_conversations() from public;
grant execute on function public.list_direct_conversations() to authenticated;

revoke all on function public.resolve_stall_member_profiles(uuid[]) from public;
grant execute on function public.resolve_stall_member_profiles(uuid[]) to authenticated;

revoke all on function public.get_user_full_profile(uuid) from public;
grant execute on function public.get_user_full_profile(uuid) to authenticated;
