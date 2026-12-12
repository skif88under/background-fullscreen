# Screen Editor DEMO

Android overlay tool for creating clearly labelled demonstration screenshots.

## Features (MVP)
- Floating editor panel above other apps.
- Manually entered test text.
- Movable panel (drag its title).
- Visible **DEMO** label on every displayed replacement value.
- No root and no Shizuku required.

This app does not read or alter Yandex Pro data. It draws a clearly marked demo overlay for mockups and testing only.

## Build
GitHub Actions builds a debug APK on every push to `main`.
Open **Actions → Android CI → latest successful run → Artifacts** to download `screen-editor-debug-apk`.

## Install
Install the downloaded APK on Android 8.0 or newer. Grant “Display over other apps”, then start the floating editor.
