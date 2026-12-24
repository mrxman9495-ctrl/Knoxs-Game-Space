# KNOX'S GAME SPACE — A-to-Z implementation tracker

This project is an independent Android gaming toolbox inspired by publicly visible GG Game Space features. It must not patch GG's APK, remove its VIP checks, or reuse proprietary code/assets.

## Feature inventory based on the uploaded GG APK's static DEX/string scan
The scan found references/modules for Crazy Tap, Macro Recorder, Crosshair, Magnifier, FPS/Temperature graphs, Mapping, Free Fire sensitivity, floating window, Shizuku service, and membership/premium. Static strings and class names identify modules, but do not prove their complete runtime behavior or exact implementation.

## Knox feature plan
| Feature | Current state | Implementation notes / blockers |
|---|---|---|
| Free Fire / FF MAX launch | Implemented | Launch intent; app must be installed |
| Crazy Tap | Basic implemented | Accessibility gesture; user enables service; coordinates are screen-specific; game policy compatibility |
| Macro playback | Basic implemented | Manual X,Y sequence (up to 30), repeats at interval |
| Macro recording | Not implemented | Ordinary Android app cannot silently read other apps' touch coordinates; needs a safe user-driven recording/overlay approach |
| Crosshair | Basic implemented | Centered overlay; game may hide/block it |
| Floating panel | Basic implemented | Stop tap + close; further controls planned |
| Sensitivity profile | Local save implemented | Values are notes/settings; app cannot inject game sensitivity settings |
| Magnifier | Not implemented | Need screen capture/magnification permission workflow; cannot promise universal game compatibility |
| Key mapping | Not implemented | Requires game/device-specific input strategy; arbitrary remapping not universally available |
| FPS/GPU telemetry | Not implemented | Android doesn't expose dependable per-game FPS/GPU data to normal apps across devices |
| Temperature | Not implemented | Sensor access varies by phone; need device validation |
| Shizuku integration | Not implemented | Optional privileged helper may expand device-specific functions, not guaranteed |
| Game launch / Android settings shortcuts | Implemented | Uses Android intents |
| Ads/VIP/subscription | Intentionally absent | Knox app remains free; no GG license bypass |

## Build and testing
GitHub Actions workflow builds a debug APK. A successful CI run is not the same as device testing. Before calling this release complete, verify:
1. GitHub Actions build passes.
2. Install and launch on Samsung Galaxy A07 / Android 17.
3. Overlay permission flow and crosshair/panel open-close.
4. Accessibility service enable/disable, Crazy Tap start/stop, macro playback.
5. FF and FF MAX launch, profile persistence, app restart.
6. Check Android logcat for crashes and service lifecycle issues.

## Current source implementation
- Kotlin native UI, black/neon-green theme
- Package: `com.xeno.knoxsgamespace`
- Crazy Tap and manual macro playback through AccessibilityService
- Crosshair and floating panel through OverlayService
- Local sensitivity profiles via SharedPreferences
- No ads, billing, VIP gate or subscription

This tracker deliberately separates implemented features from planned/limited features. Do not label the app a complete GG clone until all feasible modules are implemented and tested.