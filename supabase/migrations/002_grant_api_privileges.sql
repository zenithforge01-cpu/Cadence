-- Signed-in users need table privileges; row level security still limits them to their own rows.
grant select on public.profiles to authenticated;
grant update (full_name) on public.profiles to authenticated;
grant select, insert, update, delete on public.timetable_entries to authenticated;
