# VPhone – Virtual Android

A separate Android project in the AtmTv repository. It is not part of Fresh Identity Browser, MultiCam Studio, or BanglaWorld TV.

## Target host
- User device: 8 GB RAM, Android 11
- Minimum Android version: 11 (API 30)
- Initial ABI detection is automatic.

## Important engineering constraint
Android's public Android Virtualization Framework APIs are not available to ordinary third-party apps on Android 11. AVF APIs were introduced at API 34 and are restricted system APIs. Therefore VPhone must use a separately packaged userspace virtualization/emulation backend for Android 11, subject to open-source license and Android guest-image compatibility review.

## Current status
Version 0.1.0 is the initial native app shell:
- Premium dark dashboard
- Host RAM, Android version and CPU ABI detection
- Separate Resources and Settings screens
- Explicit status that the VM engine is not integrated

The Start Virtual Phone control is intentionally disabled until a real guest-OS backend is integrated and tested. This build must not be described as a working virtual Android phone.

## Planned stages
1. Validate device ABI, free storage, memory pressure and graphics support.
2. Select and license-audit a QEMU-based Android guest backend suitable for Android 11 hosts.
3. Package a compatible ARM64 Android guest image and implement VM lifecycle, display, input, audio and networking.
4. Add guest storage management, pause/resume and safe shutdown.
5. Build and test on physical Android 11 devices; document performance and compatibility limits.

No VPN, mass-account automation, or anti-abuse verification bypass features are in scope.
