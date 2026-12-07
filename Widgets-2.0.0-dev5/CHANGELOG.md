# Changelog

## 2.0.0-dev5
- Added full seven-day lesson editor with create, edit and delete operations.
- Added a manageable Room-backed subject catalogue: add, rename and delete, plus editor suggestions.
- Added Room migration from database schema v1 to v2 for the subject catalogue.
- Added local student/school profile onboarding and editing.
- Added per-lesson 5/10/15-minute break values and overlap checks.
- Added non-destructive copy to any selected weekday; populated target days are never overwritten.
- Added up/down lesson reordering.
- Added sequential day templates with configurable start time, session count, 40/45/50/80-minute duration and per-session 5/10/15-minute breaks; named templates persist locally and can be reused.
- Added four RemoteViews widget layouts and per-appWidgetId day, room-visibility, five-palette, opacity, font-size and padding preferences; widgets open the app and refresh near lesson boundaries.
- Added versioned JSON backup import/export with bounded file reads and validation before transactional replacement.
- Added opt-in approximate lesson reminders with notification permission request and reboot rescheduling.
- Added backup, schedule-template and schedule-engine tests.

## 2.0.0-dev3
- Added Room entities/DAO/database and repository.
- Added first RemoteViews home-screen widget backed by Room.

## 2.0.0-dev2
- Added schedule domain models and basic schedule engine tests.
