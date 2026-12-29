# KNOX'S GAME SPACE — Feature Implementation Status

Last updated: 2026-12-29

## Implemented in source

| Module | Implementation | Boundary |
|---|---|---|
| Game Library | Installed game discovery, search, favourites, launch | Package visibility / launcher entries govern results |
| Game Mode | Per-game convenience presets and user-approved system brightness, timeout, DND | No CPU/GPU overclock or hidden performance tuning |
| Device Graph | Live CPU/RAM graph and device telemetry | Values depend on Android kernel/device exposure |
| Clear Memory | KNOX process GC and memory overview | Cannot clear another app's memory |
| Process Info | Android-visible process list | Android limits visibility |
| Macro Editor | TAP/HOLD/SWIPE manual editor and local touch-pad gesture recorder | Cannot record another game's raw touch events |
| Macro Playback | Accessibility gesture playback, repeat and stop | Explicit Accessibility permission; games may block/restrict it |
| Key Mapping | Multi-button profiles with coordinates and tap/hold/repeat overlay | No physical keyboard/gamepad key injection |
| Virtual Mouse | Draggable pointer and tap action | Accessibility gesture, not a hardware mouse device |
| Joystick | Directional pointer pad | Not an analog gamepad axis device |
| Swipe / Scroll / Long Press | Accessibility gesture actions | User-initiated and permission-gated |
| Free Look | User-triggered drag gesture | Game compatibility varies |
| Crazy Tap | Repeated accessibility taps | User-configured; game policy restrictions may apply |
| Floating Panel | Overlay shortcuts to supported services | Overlay permission required |
| Crosshair | Visual-only crosshair overlay | No game pixel or rendering modification |
| Screen Magnifier | Shortcut to Android's built-in magnification settings | Uses OS feature, not an in-app game capture magnifier |
| Screen Filters | Local preset previews and translucent tint overlay | Tint only; no true sharpen/reverse/sketch processing of another app |
| Screen Management | In-app brightness and Android display settings | Global settings require user-granted Modify System Settings |
| Screen Off | Device Admin activation and user-triggered lock | User must approve Device Admin |
| FPS Monitor | KNOX-process frame cadence estimate | Not true game FPS; no automatic root prompts |
| Touch Statistics | Counts KNOX-dispatched accessibility gestures | Cannot observe game touch stream |
| Temperature Monitor | Battery temperature and Android thermal status | CPU/GPU temperature may be unavailable |
| Ping Test | HTTPS round-trip latency | Not ICMP ping or game-server ping |
| Free Fire Sensitivity | Editable local reference profiles | Does not alter Free Fire settings |
| RC Adjustment | Saves local reference offsets | Does not alter recoil or aim in a game |
| Sound / Equalizer | Shortcut to Android sound settings | Cannot control another app's private audio session |
| Profile Backup / Import | Export and restore local preferences | Import replaces current KNOX preferences |
| DND / Stopwatch / Timer / Session Timer | Working local utilities | DND requires policy access |
| Keep Screen On | Activity flag and optional timeout preset | Global timeout changes require Modify System Settings |
| Permission Center | Status and settings shortcuts | Opening settings does not grant a permission |
| Shizuku / ADB / Root | Shizuku launch/status, Developer Options, optional explicit root check | No privileged Shizuku command bridge is wired into the app |

## Explicitly not implemented / not available to ordinary apps

- CPU/GPU clock overclocking or forced game FPS/graphics controls.
- Clearing other apps' memory, reading their private process data, or modifying game memory.
- Anti-cheat bypass, code injection, recoil automation, or hidden input automation.
- Direct Free Fire sensitivity or internal setting changes.
- Universal true per-game FPS and raw touch telemetry.
- True game-wide pixel filters or magnification without a user-consented MediaProjection pipeline.
- Equalizer control of another app's private audio session.
- A Shizuku privileged command backend.

## Build and test

GitHub Actions workflow: `.github/workflows/android-build.yml`.
Build command: `gradle --no-daemon clean assembleDebug`.
A successful CI build verifies compilation and APK packaging, not runtime behaviour on every phone. Physical-device permission and compatibility testing is still required.
