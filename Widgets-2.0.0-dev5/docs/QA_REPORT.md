# Widgets 2.0.0-dev5 — QA status

Date: 2026-12-07

## Static checks performed
- All 22 Android XML files parsed with Python ElementTree; duplicate resource-name scan completed.
- Gradle version catalog parsed as TOML.
- Kotlin sources were scanned with `kotlinc`; Android/Jetpack unresolved references are expected without the Android classpath. No parser-style syntax diagnostics were found. This is not an Android compile.
- RU/EN parity verified across 135 string keys; all formatted placeholders match.
- Manifest checked for four AppWidgetProvider receivers, reminder receivers, configuration activity and declared runtime permissions.
- INTERNET permission is absent.
- ZIP integrity check is run during the final archive packaging.
- All 129 referenced `R.string` keys and both referenced `R.array` keys resolve.

## Not verified
- Gradle dependency resolution and Android compilation: not run; this environment has no Gradle installation, Android SDK or network access.
- JUnit suite: authored but not run through Gradle. A standalone Kotlin runtime smoke check for sequential school lessons, student pairs and midnight-boundary rejection passed.
- APK installation, widget pinning/resizing, notifications and reboot behavior: not tested on a physical Android device or emulator.
- GitHub Actions: not run. The target GitHub repository `retusr43-oss/V4` is accessible and contains an earlier starter/source snapshot; this dev5 archive has not been pushed or merged into it.

## Known risks
- Room schema export is enabled through the KAPT `room.schemaLocation` argument; generated schema output still needs confirmation from a real Gradle build.
- Reminder delivery is intentionally inexact and subject to Android power-management delays.
- Widget configuration includes per-instance opacity, font size, padding and a live appearance sample. Corner radius, density and a preview of the exact RemoteViews layout still need implementation/testing.
