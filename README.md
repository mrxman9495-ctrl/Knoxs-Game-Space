# KNOX'S GAME SPACE
**XENO Technology** · Android game companion · Java/Kotlin · Android 11+

KNOX'S GAME SPACE is an independent Android game companion with a game library, user-configured overlays, accessibility gesture tools, device telemetry, game-session presets, and local profile backup. It does not modify game memory, inject code, bypass anti-cheat, or promise that any feature is approved by a game's publisher.

## Implemented modules

- **Game library:** detect installed launcher games, search, favourites, and launch.
- **Game mode:** save per-game Performance / Balanced / Battery Saver convenience presets; apply user-approved brightness and screen-timeout settings; optional DND.
- **Device information:** CPU and RAM live graph, storage, battery, battery temperature, Android thermal status, and Android-limited process information.
- **Memory tools:** app self-GC and device memory overview only. Android does not allow ordinary apps to clear other apps' memory.
- **Macro editor/recorder:** add TAP, HOLD, and SWIPE events manually or record gestures on the in-app gesture pad; save/load profiles and play through the explicitly enabled Accessibility service. The pad cannot record touches inside another game.
- **Key mapping:** create multi-button coordinate layouts with tap/hold/repeat actions; load saved layouts, drag controls into position on-screen, and persist their coordinates. This is on-screen accessibility gesture mapping, not hardware-keyboard conversion.
- **Virtual pointer/controller:** draggable pointer, directional pad, tap, long press, scroll, and free-look swipe controls. Requires Overlay and Accessibility permissions.
- **Crazy Tap:** user-configured repeated taps through Accessibility; save, load and delete named tap profiles.
- **Floating panel:** quick launch controls for supported overlay tools.
- **Crosshair:** visual-only overlay; does not modify game rendering.
- **Screen filters:** local previews and optional translucent tint overlay. It does not reverse, sharpen, or inspect another app's pixels.
- **Screen controls:** in-app brightness, Android display settings, built-in magnification settings, and a user-approved Device Admin screen-lock shortcut.
- **FPS monitor:** clearly labelled estimate of KNOX's own frame cadence. An optional user-approved root mode samples SurfaceFlinger display cadence with a timeout; this is not a per-game FPS reading and root is never requested automatically.
- **Touch statistics:** counts gestures dispatched by KNOX, not raw touches occurring inside a game.
- **Network test:** HTTPS round-trip latency check, not ICMP ping.
- **Free Fire sensitivity / RC profiles:** save reference values and calibration offsets only. KNOX cannot directly change Free Fire's internal sensitivity or recoil settings.
- **Sound:** opens Android sound settings. A normal third-party app cannot attach an equalizer to another game's private audio session.
- **Quick utilities:** stopwatch, countdown, session timer, DND, and keep-screen-on while KNOX is open.
- **Backup:** export and restore local KNOX preferences and profiles, including tap profiles and per-game presets.
- **Permission center:** shortcuts and status for Overlay, Accessibility, Notifications, Usage Access, Modify System Settings, DND, battery settings, Shizuku Binder detection and explicit permission request (with a restricted read-only Android property check), Developer Options, and optional root availability.

## Android limitations (important)

An ordinary Android app cannot universally:
- overclock CPU/GPU or force a game's graphics/FPS settings;
- clear another app's memory or inspect its private process data;
- read the game's true FPS or raw touch stream on every device;
- inject hardware key events into arbitrary games without a supported privileged path;
- change another app's sensitivity, recoil, or internal configuration;
- apply true pixel-processing filters to another app without a user-consented screen-capture pipeline.

Feature availability depends on Android version, manufacturer, permission state, and game policy. Accessibility gesture automation can be restricted by individual games and may violate their terms; use it only where permitted. No ban-safety guarantee is made.

## Build

Open the repository in Android Studio or manually run the repository's GitHub Actions **Android Build** workflow when you are ready. The workflow is manual-only during development; it runs `gradle --no-daemon clean assembleDebug` and uploads `knox-game-space-debug-apk` as a workflow artifact. The project uses Java 17/Kotlin 17, compile SDK 34, min SDK 30, and target SDK 34.

## Permissions

Permissions are not silently granted. Overlay, Accessibility, DND, Modify System Settings, notifications, and Device Admin require explicit user action in Android settings/system prompts. Device Admin is used only for the user-triggered Screen Off action.
