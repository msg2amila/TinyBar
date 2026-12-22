# TinyBar (Android)

A lightweight, iOS TinyBar–inspired top-screen scrolling notification ticker built in Kotlin for the **Samsung Galaxy S25 Ultra** (and any Android 8.0+ / API 26–35 device).

## Features

- **`TinyBarListenerService`**: Intercepts incoming non-ongoing, non-summary notifications, extracting the app icon, `EXTRA_TITLE`, `EXTRA_BIG_TEXT` / `EXTRA_TEXT`, and `contentIntent`.
- **`BannerOverlayManager`**: Uses `TYPE_APPLICATION_OVERLAY` + `FLAG_NOT_FOCUSABLE` to draw a slim edge-to-edge top ticker that never steals keyboard focus.
  - Respects `DisplayCutout` insets (sits neatly below the S25 Ultra centered punch-hole in portrait and clears side cutouts in landscape).
  - Smooth horizontal marquee scrolling for long messages (brief pause at start, smooth linear scroll at your chosen speed).
  - **Tap** to open the notification's app (`contentIntent`) and dismiss. **Swipe up** to dismiss immediately.
- **`MainActivity`**: Clean Material 3 settings screen with live permission status indicators, toggles, sliders, proportional height mockup, **Test Banner** live scrolling preview, and `SharedPreferences` persistence.

## Building with GitHub Actions

Push this repository to GitHub and the included workflow (`.github/workflows/build-apk.yml`) automatically runs `./gradlew assembleDebug` on Ubuntu with Java 17 and Gradle 8.9, uploading `app/build/outputs/apk/debug/app-debug.apk` as an artifact.

## Local Build

```bash
./gradlew assembleDebug
```

## Setup on Galaxy S25 Ultra (One UI 7 / Android 15)

1. Install `app-debug.apk`.
2. Open **TinyBar**.
3. Tap **Grant** next to **Notification Access** and enable **TinyBar**.
   - If the toggle is greyed out because the APK was sideloaded, tap **App Info → ⋮ (top right) → Allow restricted settings**, then try again.
4. Tap **Grant** next to **Appear on top** and enable **TinyBar**.
5. Tap **Test Banner** to preview your ticker settings live.
