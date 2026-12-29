# BanglaWorld TV

Premium dark-themed Android live-TV discovery app built with Kotlin, Jetpack Compose and AndroidX Media3.

## Current build
- Android min SDK 24, target SDK 35
- Kotlin 2.0.21, AGP 8.7.3, Gradle 8.9
- Compose-based responsive mobile home screen
- Search, country filters and favorites (session state)
- Media3 ExoPlayer dependencies for HLS/MP4 playback integration
- No fabricated stream URLs; channels remain unavailable until an authorized public stream is verified and configured

## Build
Open this repository in Android Studio or run:
`gradle --no-daemon assembleDebug`

APK output:
`app/build/outputs/apk/debug/app-debug.apk`

## Legal / availability
Channel names are a discovery catalogue only. Availability and streaming rights vary by broadcaster and region. Add only official, publicly accessible streams whose use is authorized by the broadcaster.
