-- =====================================================================
--  Story Shelf  -  Supabase database setup
--  Paste this whole file into Supabase > SQL Editor > New query > Run.
--  Safe to run again: it only creates what is missing.
--  Uses the same login (Supabase Auth user) as My Money & Trips.
-- =====================================================================

-- ---------- tables ----------
create table if not exists public.stories (
  id          text primary key,
  user_id     uuid not null default auth.uid() references auth.users(id) on delete cascade,
  title       text not null default '',
  pages       int  not null default 1,
  size        bigint not null default 0,          -- PDF size in bytes
  added_at    timestamptz not null default now(),
  last_page   int  not null default 1,            -- where the reader stopped
  last_opened timestamptz,
  updated_at  timestamptz not null default now()
);

create table if not exists public.story_bookmarks (
  id         text primary key,
  user_id    uuid not null default auth.uid() references auth.users(id) on delete cascade,
  story_id   text not null references public.stories(id) on delete cascade,
  page       int  not null,
  note       text not null default '',
  created_at timestamptz not null default now()
);
create index if not exists story_bookmarks_story_idx on public.story_bookmarks(story_id);

-- The log keeps the title so entries still make sense after a story is deleted (no foreign key on purpose).
create table if not exists public.story_log (
  id           text primary key,
  user_id      uuid not null default auth.uid() references auth.users(id) on delete cascade,
  story_id     text not null,
  title        text not null default '',
  started_at   timestamptz not null,
  ended_at     timestamptz not null,
  from_page    int not null default 1,
  to_page      int not null default 1,
  pages_viewed int not null default 1
);
create index if not exists story_log_user_idx on public.story_log(user_id, started_at desc);
create index if not exists stories_user_idx on public.stories(user_id);
create index if not exists story_bookmarks_user_idx on public.story_bookmarks(user_id);

-- ---------- who may use the tables: logged-in users only ----------
grant usage on schema public to authenticated;
revoke all on public.stories, public.story_bookmarks, public.story_log from anon;
grant select, insert, update, delete on public.stories, public.story_bookmarks, public.story_log to authenticated;

-- ---------- row level security: each user sees only their own rows ----------
alter table public.stories         enable row level security;
alter table public.story_bookmarks enable row level security;
alter table public.story_log       enable row level security;

drop policy if exists "own stories" on public.stories;
create policy "own stories" on public.stories for all to authenticated
  using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

drop policy if exists "own bookmarks" on public.story_bookmarks;
create policy "own bookmarks" on public.story_bookmarks for all to authenticated
  using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

drop policy if exists "own log" on public.story_log;
create policy "own log" on public.story_log for all to authenticated
  using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- ---------- file storage: private bucket, files kept under <user id>/ ----------
insert into storage.buckets (id, name, public, allowed_mime_types)
values ('stories', 'stories', false, array['application/pdf', 'image/jpeg'])
on conflict (id) do nothing;

drop policy if exists "stories files read" on storage.objects;
create policy "stories files read" on storage.objects for select to authenticated
  using (bucket_id = 'stories' and (storage.foldername(name))[1] = (select auth.uid())::text);
drop policy if exists "stories files add" on storage.objects;
create policy "stories files add" on storage.objects for insert to authenticated
  with check (bucket_id = 'stories' and (storage.foldername(name))[1] = (select auth.uid())::text);
drop policy if exists "stories files change" on storage.objects;
create policy "stories files change" on storage.objects for update to authenticated
  using (bucket_id = 'stories' and (storage.foldername(name))[1] = (select auth.uid())::text);
drop policy if exists "stories files delete" on storage.objects;
create policy "stories files delete" on storage.objects for delete to authenticated
  using (bucket_id = 'stories' and (storage.foldername(name))[1] = (select auth.uid())::text);
