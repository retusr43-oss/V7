# Widgets 2.0.0 — Baseline Package Audit

## Inputs inspected

- `Widgets_2.0.0_flat.zip`: 34 entries, Android Gradle project foundation.
- `grok-workspace.zip`: web/PWA prototype and its source, UI screenshots, tests and project guidance. This is a reference implementation, not an Android source tree.
- `legacy/Widget_biology_101.kt`: prior Kotlin widget prototype, including independently configured break durations.
- Notion pages: `Widgets — Master Context & Handoff` and `Widgets 2.0.0 — Полный handoff для Claude`.

## Android foundation contents

- Root Gradle Kotlin DSL and version catalog.
- App module, AndroidManifest, Compose MainActivity and WidgetsApp.
- Settings model/repository/ViewModel using Preferences DataStore.
- Light/dark theme and palette system.
- Russian and English string resources.
- Splash/brand screen and launcher vector resources.
- Unit tests for settings models, localization resource parity and palette contrast.
- GitHub Actions workflow for checks, unit tests, lint and debug APK artifact.

## Confirmed implementation boundary

The supplied Android foundation is an early development slice. Its README explicitly says that schedule CRUD, profile/onboarding and Android widgets are not yet implemented. It is not a complete Widgets 2.0.0 application and must not be described as one.

The Grok workspace contains the richer schedule/profile/widget UX and business rules. Those are to be ported into native Android components; the web runtime, browser authentication and web deployment infrastructure are not Android app dependencies.

## Validation in this packaging environment

- ZIP archive integrity and file inventory can be checked locally.
- XML resources and manifest can be parsed statically.
- A Gradle/Android build cannot be claimed unless Gradle and Android SDK are available and the build is actually run. The current packaging environment has Java 21 but no `gradle` executable and no verified Android SDK installation.
- GitHub Actions is configured to install Gradle 8.14.3 and run `testDebugUnitTest`, `lintDebug` and `assembleDebug`; remote CI has not been run as part of this package operation.

## Historical note

This file records the dev2 foundation audit. It is not a current feature-status statement. For the dev4 implementation boundary and outstanding work, see `README.md`, `docs/PORTING_PLAN.md` and `docs/QA_REPORT.md`.
