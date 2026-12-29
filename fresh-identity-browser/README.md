# Fresh Identity Browser
Standalone Android browser using Mozilla GeckoView embedded in the APK. It does not launch or depend on Chrome, Firefox, or the system default browser.

Initial features:
- Embedded GeckoView engine and native browser UI
- Address/search bar, back, forward, reload
- Multiple tabs
- Named storage profiles using GeckoSession context IDs to partition cookies and local storage
- Private sessions
- GeckoView tracking protection enabled per session
- No VPN integration or external browser handoff

Privacy note: storage profiles isolate browser storage; they do not change network IP or guarantee anonymity. Private mode does not hide activity from websites or network providers. Anti-abuse/security bypass and device-identity spoofing are not implemented.

Build: `gradle -p fresh-identity-browser assembleDebug`
