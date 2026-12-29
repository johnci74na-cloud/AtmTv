# Fresh Identity Browser

Standalone Android browser built with Mozilla GeckoView embedded in the app. It does not hand links to Chrome, Firefox, or the device's default browser.

## Included in this build
- Embedded GeckoView browser engine
- Address bar with Brave or DuckDuckGo search
- Back, forward, reload, loading progress
- Multiple tabs with tab switching and closing
- Named profiles using separate GeckoSession context IDs
- Private Gecko sessions
- GeckoView tracking protection enabled for every session
- Local bookmarks and a bounded recent-history list
- Privacy information and search-engine selection screen
- Local account-label manager (stores labels only; never stores passwords or verification codes)
- On-device privacy diagnostics for Android/device and browser configuration
- Local verification-event monitor that records only event categories and timestamps, not full URLs or query parameters
- No VPN integration

## Important privacy limits
Profiles partition browser storage; they do not change the network IP address. Private browsing does not make a user anonymous and does not hide activity from websites, account providers, employers, or network operators. This app does not implement CAPTCHA evasion, anti-abuse bypass, or deceptive device-identity spoofing.

The current build does not yet expose reliable per-profile Gecko data erasure, granular per-site permission management, download management, or a full tracker-inspection dashboard. The verification monitor is observational only: it detects a small set of URL-pattern signals and cannot determine Google's internal reason for requesting verification. Removing a profile from the profile list does not guarantee erasure of its underlying Gecko data; clearing the Android app's storage removes local app data.

## Build
`gradle -p fresh-identity-browser assembleDebug`

## Testing status
A successful CI compile confirms the Android project builds. It does not replace installation and runtime testing on physical Android devices.
