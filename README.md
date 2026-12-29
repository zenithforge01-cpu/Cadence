# Cadence

A calm weekly planner for students. Enter your class timetable once, create projects and tasks, assign your own time slots, and Cadence warns you when things collide or run past a deadline.

## Features

- Landing page with log in and sign up
- Email and password accounts (Supabase Auth)
- Personal class timetable saved to your account and available on any device
- Projects and tasks with progress, and project deadlines that update from their tasks
- Courses as labels: tasks are grouped and filtered by course, with a type such as assignment, lab manual or presentation, and need no project
- Calendar that shows your working hours, with overlapping events grouped into one block
- Deadline list for overdue work, clashes and milestones, most urgent first
- Works on phone, tablet and desktop

## Project layout

```
index.html                         The whole app (HTML, CSS and JavaScript in one file)
supabase/migrations/               SQL that creates the database tables and security rules
```

## What is stored where

| Data | Where |
| --- | --- |
| Login and sign-up (email, password) | Supabase Auth, with a `profiles` table |
| Class timetable | Supabase table `timetable_entries` |
| Projects, tasks, time slots, settings | Supabase table `user_state` (one JSON row per user), with a local copy in the browser |

Passwords are never stored in the app's own tables. Supabase keeps them hashed.

## Run it

Open `index.html` in a browser, or host it on any static host. It talks to the Supabase project set at the top of the script (`SB_URL` and `SB_KEY`).

### Use your own Supabase project

1. Create a project at https://supabase.com.
2. Open the SQL editor and run the files in `supabase/migrations/` in order.
3. In `index.html`, replace `SB_URL` and `SB_KEY` with your project URL and publishable key (Project Settings, API Keys).
4. Under Authentication, Sign In / Providers, Email: turn **Confirm email** off. Cadence logs new users straight in after sign-up.
5. Under Authentication, URL Configuration: set Site URL to your hosted address and add it to Redirect URLs.

The publishable key is designed to be public. Never put a `service_role` or secret key in this repo.

## Share it with other people

Host the repo on GitHub Pages:

1. Repository Settings, Pages.
2. Source: Deploy from a branch. Branch: `main`, folder: `/ (root)`. Save.
3. After a minute your app is live at `https://YOUR-USERNAME.github.io/Cadence/`.
4. Add that address to Supabase Site URL and Redirect URLs (step 5 above) so password-reset emails come back to the app.

## Security notes

- Row level security is on for every table. Each signed-in user can only read and change their own rows.
- Signed-out visitors cannot read any data.
- "Forgot password?" on the login screen emails a reset link; the link opens Cadence on a "Set a new password" screen.

## Roadmap

- Sign-in with Google
- Optional admin view for counts and user support
