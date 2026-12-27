-- TABLE 3: user_state = everything else a user changes in the app
-- (projects, tasks, time slots, settings), saved as one JSON document per user.
-- The class timetable keeps its own table (timetable_entries).
create table public.user_state (
  user_id uuid primary key default auth.uid() references auth.users(id) on delete cascade,
  data jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now()
);

create trigger user_state_updated_at
before update on public.user_state
for each row execute function public.set_updated_at();

alter table public.user_state enable row level security;
revoke all on public.user_state from anon;
grant select, insert, update on public.user_state to authenticated;

create policy "Users can view their own state"
on public.user_state for select to authenticated
using ((select auth.uid()) = user_id);

create policy "Users can create their own state"
on public.user_state for insert to authenticated
with check ((select auth.uid()) = user_id);

create policy "Users can update their own state"
on public.user_state for update to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);
