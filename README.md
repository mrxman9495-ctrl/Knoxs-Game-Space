# KNOX'S GAME SPACE

**By XENO Technology** — an independent Android gaming toolbox with a black + neon-green interface.

## Implemented in this source revision
- Native Kotlin Android app and custom KNOX launcher icon.
- One-tap launch for Free Fire and Free Fire MAX.
- **Crazy Tap:** user-configured X/Y coordinates and interval, dispatched through Android AccessibilityService after the user explicitly enables the service and starts tapping.
- **Crosshair overlay:** a simple centered reticle using Android's display-over-other-apps permission.
- **Floating game panel:** overlay with a stop-tap control and close action.
- **Sensitivity profiles:** save local General, Red Dot, 2x and 4x values on the device.
- Android battery, display and Do Not Disturb settings shortcuts.
- No ads SDK, billing, VIP lock, subscription or analytics SDK.

## Not yet implemented / limitations
- Macro Recorder: not implemented. Android does not let an ordinary app silently capture every touch in another app; a safe implementation needs a user-controlled recording method and compatibility testing.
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
