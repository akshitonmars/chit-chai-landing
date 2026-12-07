-- Chit Chai 1-on-1 Direct Messaging Schema & RPCs
-- Run this migration once in your Supabase Dashboard -> SQL Editor.

create extension if not exists pgcrypto;

create table if not exists public.direct_conversations (
  id uuid primary key default gen_random_uuid(),
  user_a uuid not null references public.profiles(id) on delete cascade,
  user_b uuid not null references public.profiles(id) on delete cascade,
  last_message_text text not null default '',
  last_message_sender_id uuid references public.profiles(id) on delete set null,
  last_message_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  constraint direct_conversations_distinct_users check (user_a <> user_b),
  constraint direct_conversations_canonical_order check (user_a < user_b),
  constraint direct_conversations_pair_unique unique (user_a, user_b)
);

create index if not exists idx_direct_conversations_user_a_last
  on public.direct_conversations (user_a, last_message_at desc);

create index if not exists idx_direct_conversations_user_b_last
  on public.direct_conversations (user_b, last_message_at desc);

create table if not exists public.direct_messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.direct_conversations(id) on delete cascade,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  recipient_id uuid not null references public.profiles(id) on delete cascade,
  body text not null check (char_length(btrim(body)) between 1 and 4000),
  client_msg_id text,
  created_at timestamptz not null default now(),
  read_at timestamptz
);

create index if not exists idx_direct_messages_conv_created
  on public.direct_messages (conversation_id, created_at desc);

create index if not exists idx_direct_messages_recipient_unread
  on public.direct_messages (recipient_id, conversation_id)
  where read_at is null;

create unique index if not exists idx_direct_messages_sender_client_msg
  on public.direct_messages (sender_id, client_msg_id)
  where client_msg_id is not null;

-- Keep conversation metadata in sync on every message insert.
create or replace function public.handle_new_direct_message()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.direct_conversations
     set last_message_text = new.body,
         last_message_sender_id = new.sender_id,
         last_message_at = new.created_at
   where id = new.conversation_id;
  return new;
end;
$$;

drop trigger if exists trg_direct_messages_after_insert on public.direct_messages;
create trigger trg_direct_messages_after_insert
  after insert on public.direct_messages
  for each row execute function public.handle_new_direct_message();

-- Recipients may only mark read_at; immutable content fields cannot be altered.
create or replace function public.prevent_direct_message_tamper()
returns trigger
language plpgsql
as $$
begin
  if new.id <> old.id
     or new.conversation_id <> old.conversation_id
     or new.sender_id <> old.sender_id
     or new.recipient_id <> old.recipient_id
     or new.body <> old.body
     or new.client_msg_id is distinct from old.client_msg_id
     or new.created_at <> old.created_at then
    raise exception 'Direct message contents are immutable.';
  end if;
  return new;
end;
$$;

drop trigger if exists trg_direct_messages_prevent_tamper on public.direct_messages;
create trigger trg_direct_messages_prevent_tamper
  before update on public.direct_messages
  for each row execute function public.prevent_direct_message_tamper();

alter table public.direct_conversations enable row level security;
alter table public.direct_messages enable row level security;

drop policy if exists "Participants can view direct conversations" on public.direct_conversations;
create policy "Participants can view direct conversations"
  on public.direct_conversations
  for select
  to authenticated
  using (auth.uid() = user_a or auth.uid() = user_b);

drop policy if exists "Participants can create direct conversations" on public.direct_conversations;
create policy "Participants can create direct conversations"
  on public.direct_conversations
  for insert
  to authenticated
  with check (auth.uid() = user_a or auth.uid() = user_b);

drop policy if exists "Participants can view direct messages" on public.direct_messages;
create policy "Participants can view direct messages"
  on public.direct_messages
  for select
  to authenticated
  using (auth.uid() = sender_id or auth.uid() = recipient_id);

drop policy if exists "Senders can insert direct messages" on public.direct_messages;
create policy "Senders can insert direct messages"
  on public.direct_messages
  for insert
  to authenticated
  with check (
    auth.uid() = sender_id
    and sender_id <> recipient_id
    and exists (
      select 1
      from public.direct_conversations c
      where c.id = conversation_id
        and (
          (c.user_a = sender_id and c.user_b = recipient_id)
          or (c.user_b = sender_id and c.user_a = recipient_id)
        )
    )
  );

drop policy if exists "Recipients can mark direct messages read" on public.direct_messages;
create policy "Recipients can mark direct messages read"
  on public.direct_messages
  for update
  to authenticated
  using (auth.uid() = recipient_id)
  with check (auth.uid() = recipient_id);

-- Safe user directory search (never exposes private email or passkey flags).
create or replace function public.search_chat_users(
  search_query text default '',
  max_results int default 20
)
returns table (
  id uuid,
  username text,
  full_name text,
  avatar_color text,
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

-- Atomically open or resume the single canonical 1-on-1 conversation with a peer.
create or replace function public.get_or_create_direct_conversation(
  peer_user_id uuid
)
returns table (
  conversation_id uuid,
  peer_id uuid,
  peer_username text,
  peer_full_name text,
  peer_avatar_color text,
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

-- List active conversations with peer profile details and unread counts.
create or replace function public.list_direct_conversations()
returns table (
  conversation_id uuid,
  peer_id uuid,
  peer_username text,
  peer_full_name text,
  peer_avatar_color text,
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

revoke all on function public.search_chat_users(text, int) from public;
grant execute on function public.search_chat_users(text, int) to authenticated;

revoke all on function public.get_or_create_direct_conversation(uuid) from public;
grant execute on function public.get_or_create_direct_conversation(uuid) to authenticated;

revoke all on function public.list_direct_conversations() from public;
grant execute on function public.list_direct_conversations() to authenticated;

-- Enable Postgres Changes replication for instant message delivery & read receipts.
alter table public.direct_messages replica identity full;
alter table public.direct_conversations replica identity full;

do $$
begin
  if exists (select 1 from pg_publication where pubname = 'supabase_realtime') then
    if not exists (
      select 1 from pg_publication_tables
      where pubname = 'supabase_realtime' and schemaname = 'public' and tablename = 'direct_messages'
    ) then
      alter publication supabase_realtime add table public.direct_messages;
    end if;

    if not exists (
      select 1 from pg_publication_tables
      where pubname = 'supabase_realtime' and schemaname = 'public' and tablename = 'direct_conversations'
    ) then
      alter publication supabase_realtime add table public.direct_conversations;
    end if;
  end if;
end $$;
