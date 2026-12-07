# Widgets 2.0.0 — Product Scope

Status: target specification; not a declaration of feature completion.

## Product

Widgets is an offline-first Android application for building and viewing school or student timetables. The product is limited to schedules; grades, homework, notes, chat, social features and general-purpose organizer features are out of scope unless explicitly requested later.

## Roles and profile

- Student/school mode: name, grade (1–11), user-entered class letter; school is optional; at most 10 lessons per day.
- College/university mode: name and flexible course; group and institution are optional; course is stored as flexible text; use class sessions/pairs terminology.
- The profile is editable after onboarding.

## Schedule

- Seven selectable weekdays.
- One regular week as the baseline; no odd/even week cycle by default.
- User-created subjects/disciplines, reusable across timetable entries.
- Each lesson/pair has its own start/end time and optional room/auditorium.
- User-configurable break durations. Each break is independently associated with a weekday and the preceding lesson/session; different breaks may have different lengths.
- Save and reuse time templates.
- Manual editing, sequential quick entry, and copying one day's schedule to another.

## Home and navigation

The home screen should show profile context, the next/current session, today's schedule and direct access to schedule editing. Navigation should remain focused on Home, Schedule, Widgets, Profile and Settings unless later UX work demonstrates a better structure.

## Android widgets

Four widget types are required:

1. Compact — next/current lesson, time and optional room.
2. Full day — current and all remaining sessions for the selected day; do not hard-limit to three entries.
3. Minimal — key information only.
4. Week — a compact overview of the week.

Multiple widget instances must coexist. Each instance's type, style and displayed data must be keyed to its own appWidgetId. Respect RemoteViews/AppWidget platform constraints.

## Appearance and localization

- Russian and English; default to device language with Russian fallback.
- System/light/dark theme.
- Multiple harmonious palettes including graphite/gold, monochrome, red/black and red/white.
- Per-widget background/text colors, opacity, radius, padding, density, font scale and room visibility.
- All user-facing strings must be localized.

## Notifications and data portability

- Optional schedule reminders; user controls enablement and lead time.
- Local storage; core functions work without internet.
- Export/import timetable files with schema versioning, strict validation and safe all-or-nothing import.
- No cloud synchronization requirement.

## Engineering and release

- Kotlin + Android SDK; Compose is used in the current 2.0.0 foundation, with RemoteViews for home-screen widgets.
- Room is the preferred candidate for timetable records; DataStore for settings. Validate SDK/dependency compatibility before adoption.
- GitHub Actions should run tests, lint and APK build; Actions Artifacts and GitHub Releases are distinct.
- Never commit signing keys, passwords, tokens or local machine configuration.

## dev5 implementation snapshot

Implemented in the current development archive: local school/student profile, seven-day schedule CRUD, per-entry 5/10/15-minute breaks, overlap validation, non-destructive arbitrary-day copy, subject catalogue management, named reusable time templates, sequential quick-fill, manual reorder controls, four RemoteViews widget types, per-instance day/room/palette/opacity/padding/font settings, a live appearance sample, JSON backup import/export, optional approximate reminders, and RU/EN resources. The snapshot is not yet release-complete: drag-and-drop, corner radius, density controls, exact RemoteViews preview, comprehensive accessibility/device QA and a verified APK build remain open.
