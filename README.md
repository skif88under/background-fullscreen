# Background Fullscreen

Android utility that attempts to apply Android's legacy immersive-mode policy to selected apps through Shizuku (ADB shell privileges; no root required).

## Important compatibility note

The app uses the legacy `settings put global policy_control immersive.full=...` mechanism. Android 10+ and vendor firmware may ignore or remove this policy; Android 16 compatibility is **not guaranteed**. Shizuku grants shell-level access, but it cannot keep another app's Activity in the foreground after that app is minimized. This app therefore does not promise fullscreen while an app is in the background.

## Build

Pushes to `main` trigger GitHub Actions. Open **Actions → Android CI → latest run → Artifacts** to download the debug APK.

Requirements: Android 8.0+, Shizuku installed and running, and Shizuku permission granted to this app. On non-rooted devices Shizuku is started using Wireless debugging on Android 11+.

## Shizuku

Uses the official Shizuku API and provider, version 13.1.5:
https://github.com/RikkaApps/Shizuku-API
