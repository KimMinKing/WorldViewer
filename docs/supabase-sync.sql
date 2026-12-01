-- Run once in the SQL editor of the configured Supabase project.
-- The Android app uses only its publishable key and a signed-in user's JWT.
create table if not exists public.worldviewer_positions (
    user_id uuid not null references auth.users(id) on delete cascade,
    document_sha256 text not null check (document_sha256 ~ '^[0-9a-f]{64}$'),
    block_index integer not null check (block_index >= 0),
    utf16_offset integer not null check (utf16_offset >= 0),
    quote_before text not null check (char_length(quote_before) <= 32),
    quote_after text not null check (char_length(quote_after) <= 32),
    updated_at timestamptz not null default now(),
    primary key (user_id, document_sha256)
);

create table if not exists public.worldviewer_translations (
    user_id uuid not null references auth.users(id) on delete cascade,
    document_sha256 text not null check (document_sha256 ~ '^[0-9a-f]{64}$'),
    start_utf16 integer not null check (start_utf16 >= 0),
    end_utf16 integer not null,
    title text not null,
    created_at_ms bigint not null check (created_at_ms >= 0),
    input_tokens integer not null check (input_tokens >= 0),
    output_tokens integer not null check (output_tokens >= 0),
    sections jsonb not null check (jsonb_typeof(sections) = 'array'),
    updated_at timestamptz not null default now(),
    primary key (user_id, document_sha256, start_utf16, end_utf16),
    constraint worldviewer_translation_range check (end_utf16 > start_utf16 and end_utf16 - start_utf16 <= 15000)
);

alter table public.worldviewer_positions enable row level security;
alter table public.worldviewer_translations enable row level security;

grant usage on schema public to authenticated;
grant select, insert, update on public.worldviewer_positions to authenticated;
grant select, insert, update on public.worldviewer_translations to authenticated;

drop policy if exists "read own positions" on public.worldviewer_positions;
drop policy if exists "insert own positions" on public.worldviewer_positions;
drop policy if exists "update own positions" on public.worldviewer_positions;
drop policy if exists "read own translations" on public.worldviewer_translations;
drop policy if exists "insert own translations" on public.worldviewer_translations;
drop policy if exists "update own translations" on public.worldviewer_translations;

create policy "read own positions" on public.worldviewer_positions
    for select to authenticated using ((select auth.uid()) = user_id);
create policy "insert own positions" on public.worldviewer_positions
    for insert to authenticated with check ((select auth.uid()) = user_id);
create policy "update own positions" on public.worldviewer_positions
    for update to authenticated using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

create policy "read own translations" on public.worldviewer_translations
    for select to authenticated using ((select auth.uid()) = user_id);
create policy "insert own translations" on public.worldviewer_translations
    for insert to authenticated with check ((select auth.uid()) = user_id);
create policy "update own translations" on public.worldviewer_translations
    for update to authenticated using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);
