# Native Android Port Plan — status at dev5

| Workstream | dev5 status | Remaining work |
|---|---|---|
| Domain and Room persistence | Partial | Room migration tests; verify named-template persistence |
| Onboarding/profile | Implemented basic flow | Polish role-specific profile UX and validation tests |
| Timetable editor | CRUD, subject catalogue, saved named templates, reorder controls and sequential generation | Drag-and-drop, bulk edits and stronger student-pair UX |
| Copy day | Implemented safely with arbitrary target-day selection | Multi-target copy workflow |
| Android widgets | Four layouts and providers; palette, opacity, font and padding controls | Density, corner radius, true RemoteViews preview, responsive sizing and device tests |
| Widget instance isolation | Day, room, opacity, padding and typography preferences keyed by appWidgetId | Density, corner radius and true RemoteViews preview |
| Notifications | Opt-in approximate AlarmManager reminders | Device/doze/reboot testing and preference persistence in DataStore |
| Backup | Versioned JSON, bounded read and transactional replacement | Migration compatibility tests and malformed-file fuzz tests |
| QA/release | CI workflow and unit tests present | Execute CI, fix build/lint findings, install APK and run runtime QA |

The Grok web workspace is reference material only. Web authentication, remote database services, server routes and deployment code are not Android runtime dependencies.
