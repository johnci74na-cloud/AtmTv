# iOS X Launcher

An Android launcher with an iOS 26 / Liquid Glass-inspired visual direction.

## Target device
- Primary test target: Xiaomi Redmi Note 13 5G
- OS target: Android 15
- Also designed to remain compatible with Android 11 and newer
- Minimum Android version: Android 6.0 (API 23)
- Compile / target SDK: 35

## Current implementation
- Android HOME launcher activity and regular app icon entry point
- Reads launchable apps visible to the launcher and opens them
- Home screen app grid
- Search / App Library view
- Translucent glass-inspired dock and gradient wallpaper

## Build
Open this folder in Android Studio (JDK 17, Android SDK 35), or run:

```bash
gradle :app:assembleDebug
```

GitHub Actions builds a debug APK on pushes to the `ios-x-launcher` branch.

## Set as default launcher
Install the APK, press Home, then choose **iOS X Launcher**. On Xiaomi devices, the Home app selection may be under Settings > Apps > Manage apps > Default apps > Launcher (menu wording varies by HyperOS version).

## Platform limitations
This is an Android launcher, not iOS. It can reproduce home-screen visuals and app navigation, but cannot replace Android's system notification shade, lock screen, system settings, or Apple-only services without privileged/system-level access. The current version is a first functional foundation; widgets, folders, gesture editor, icon themes, and a real control-center panel remain planned.
