# MultiCam Studio

A separate Android app project for a 1-controller + 2–3 camera phones workflow.

## Product target
- Controller phone pairs with up to three camera phones over the same Wi-Fi network / hotspot.
- Camera phones capture and save their own original video files.
- Controller receives low-latency live previews and can switch the program view between cameras.
- One controller command starts/stops recording on all connected camera phones.
- A later production stage will combine the selected camera feeds into a single program recording.

## Implementation stages
1. Android project shell, role selection, local-network pairing and device discovery.
2. CameraX preview + local recording on camera devices.
3. Reliable controller-to-camera start/stop commands with clock synchronization.
4. WebRTC preview streams and controller-side camera switching.
5. Program recording/mixing, reconnect handling, permissions and device testing.

## Important
This is an in-progress project, not an installable APK yet. Preview transport and multi-device synchronization must be implemented and tested on real Android phones. The app does not require a cloud account or paid service; initial pairing is designed for a shared local Wi-Fi network.
