# KNOX'S GAME SPACE

**By XENO Technology** — an independent Android gaming toolbox with a black + neon-green interface.

## Implemented in this source revision
- Native Kotlin Android app and custom KNOX launcher icon.
- One-tap launch for Free Fire and Free Fire MAX.
- **Crazy Tap:** user-configured X/Y coordinates and interval, dispatched through Android AccessibilityService after the user explicitly enables the service and starts tapping.
- **Macro Playback (basic):** save a list of screen points (`X,Y;X,Y;...`, up to 30) and replay them repeatedly at the configured interval using the accessibility gesture API. This is macro playback, not automatic recording of touches in other apps.
- **Crosshair overlay:** a simple centered reticle using Android's display-over-other-apps permission.
- **Floating game panel:** overlay with a stop-tap control and close action.
- **Sensitivity profiles:** save local General, Red Dot, 2x and 4x values on the device.
- Android battery, display and Do Not Disturb settings shortcuts.
- No ads SDK, billing, VIP lock, subscription or analytics SDK.

## Not yet implemented / limitations
- Macro Recorder / record-from-game: not implemented. Current macro tool only replays manually entered coordinates; Android does not let an ordinary app silently capture every touch in another app. A user-controlled recording workflow and compatibility testing are still needed.
- Key Mapping: not implemented. Reliable mapping of arbitrary game controls is device/game dependent and may require privileged input APIs.
- Live FPS/GPU telemetry: not implemented. Android does not expose reliable per-game FPS/GPU telemetry to ordinary apps on every device.
- Temperature display: not implemented yet; supported thermal sensors vary by device.
- Magnifier: not implemented yet.
- The crosshair is a simple overlay; some games hide/block overlays.
- Crazy Tap requires Accessibility permission and correct screen coordinates. Some games may prohibit automation or block injected gestures. Use only where permitted.
- This source revision has not yet been verified on the target Samsung device. GitHub Actions build must pass before the user builds/installs the APK.

This project is an independent implementation. It does not modify GG Game Space or bypass its VIP/licensing system.

## Build
1. Open the repository's **Actions** tab.
2. Open the latest **Android APK** workflow run.
3. After a successful run, download the **Knoxs-Game-Space-debug** artifact.

Package: `com.xeno.knoxsgamespace`  
Minimum Android: 6.0 (API 23)  
Target SDK: 35
