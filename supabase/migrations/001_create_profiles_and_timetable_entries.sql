-- TABLE 1: profiles = sign-up / login information for every user.
-- Passwords are NOT stored here. Supabase Auth keeps them hashed in auth.users.
create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  email text not null unique check (email = lower(email)),
  full_name text,
  created_at timestamptz not null default now(),
  last_sign_in_at timestamptz
);

create function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  insert into public.profiles (id, email, full_name, created_at, last_sign_in_at)
  values (new.id, lower(new.email), new.raw_user_meta_data ->> 'full_name', coalesce(new.created_at, now()), new.last_sign_in_at);
  return new;
end;
$$;

create trigger on_auth_user_created
after insert on auth.users
for each row execute function public.handle_new_user();

create function public.handle_user_update()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  update public.profiles
  set email = lower(new.email), last_sign_in_at = new.last_sign_in_at
  where id = new.id;
  return new;
end;
$$;

create trigger on_auth_user_updated
after update of email, last_sign_in_at on auth.users
for each row execute function public.handle_user_update();

-- TABLE 2: timetable_entries = each user's personal class timetable.
create table public.timetable_entries (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null default auth.uid() references public.profiles(id) on delete cascade,
  user_email text not null references public.profiles(email) on update cascade on delete cascade,
  title text not null check (char_length(title) between 1 and 100),
  day_of_week smallint not null check (day_of_week between 0 and 6),  -- 0 = Monday ... 6 = Sunday
  start_hour numeric(4,2) not null check (start_hour >= 0 and start_hour < 24),  -- e.g. 14.5 = 2:30 PM
  end_hour numeric(4,2) not null check (end_hour > start_hour and end_hour <= 24),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index timetable_entries_user_day_idx on public.timetable_entries (user_id, day_of_week, start_hour);
create index timetable_entries_user_email_idx on public.timetable_entries (user_email);

create function public.timetable_set_user_email()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  new.user_email := (select email from public.profiles where id = new.user_id);
  return new;
end;
$$;

create trigger timetable_entries_set_email
before insert or update of user_id on public.timetable_entries
for each row execute function public.timetable_set_user_email();

create function public.set_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at := now();
  return new;
end;
$$;

create trigger timetable_entries_updated_at
before update on public.timetable_entries
for each row execute function public.set_updated_at();

revoke execute on function public.handle_new_user() from public, anon, authenticated;
revoke execute on function public.handle_user_update() from public, anon, authenticated;
revoke execute on function public.timetable_set_user_email() from public, anon, authenticated;
revoke execute on function public.set_updated_at() from public, anon, authenticated;

-- ROW LEVEL SECURITY: each user can only see and change their own rows.
alter table public.profiles enable row level security;
alter table public.timetable_entries enable row level security;

revoke all on public.profiles from anon;
revoke all on public.timetable_entries from anon;

revoke update on public.profiles from authenticated;
grant update (full_name) on public.profiles to authenticated;

create policy "Users can view their own profile"
on public.profiles for select to authenticated
using ((select auth.uid()) = id);

create policy "Users can update their own profile"
on public.profiles for update to authenticated
using ((select auth.uid()) = id)
with check ((select auth.uid()) = id);

create policy "Users can view their own timetable"
on public.timetable_entries for select to authenticated
using ((select auth.uid()) = user_id);

create policy "Users can add to their own timetable"
on public.timetable_entries for insert to authenticated
with check ((select auth.uid()) = user_id);

create policy "Users can edit their own timetable"
on public.timetable_entries for update to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);

create policy "Users can delete from their own timetable"
on public.timetable_entries for delete to authenticated
using ((select auth.uid()) = user_id);
