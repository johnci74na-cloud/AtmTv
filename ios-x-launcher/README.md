# iOS X Launcher

An Android 11-compatible launcher project with an iOS 26 / Liquid Glass-inspired visual direction.

## Current implementation
- Android HOME launcher activity and regular app icon entry point
- Reads launchable apps visible to the launcher and opens them
- Home screen app grid
- Search / App Library view
- Translucent glass-inspired dock and gradient wallpaper
- Android 6.0+ minimum; designed to run on Android 11

## Build
Open this folder in Android Studio (JDK 17, Android SDK 35), or run:

```bash
gradle :app:assembleDebug
```

GitHub Actions builds a debug APK on pushes to the `ios-x-launcher` branch.

## Set as default launcher
Install the APK, press Home, then choose **iOS X Launcher**. It can also be selected under Android Settings > Apps > Default apps > Home app (wording varies by device).

## Platform limitations
This is an Android launcher, not iOS. It can reproduce home-screen visuals and app navigation, but cannot replace Android's system notification shade, lock screen, system settings, or Apple-only services without privileged/system-level access. The current version is a first functional foundation; widgets, folders, gesture editor, icon themes, and a real control-center panel remain planned.
