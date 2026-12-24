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
| Macro recording | Not implemented | Android does not provide ordinary apps a safe general-purpose way to capture another game's touch coordinates; manual coordinate sequence playback is available |
| Crosshair | Basic implemented | Centered overlay; game may hide/block it |
| Floating panel | Basic implemented | Stop tap + close; further controls planned |
| Sensitivity profile | Local save implemented | Values are notes/settings; app cannot inject game sensitivity settings |
| Magnifier | Android settings shortcut | Opens Accessibility settings so the user can enable system Magnification; no private screen capture or game lens is claimed |
| Key mapping | Basic implemented | Optional Volume Up hardware-key-to-screen-tap mapping through AccessibilityService; intercepts Volume Up while enabled and requires user-enabled service |
| FPS/GPU telemetry | Not available generically | Android does not expose dependable per-game FPS/GPU telemetry to ordinary apps across devices |
| Temperature / device monitor | Basic implemented | Reads battery temperature, battery level/status, Android thermal severity and available/total RAM; battery temperature is not CPU/GPU temperature |
| Shizuku integration | Not implemented | Optional privileged helper may expand device-specific functions, not guaranteed |
| Game launch / Android settings shortcuts | Implemented | Uses Android intents |
| Ads/VIP/subscription | Intentionally absent | Knox app remains free; no GG license bypass |

## Build and testing
APK build has intentionally been left unrun at the user's request. The GitHub Actions workflow is manual-only (`workflow_dispatch`); source pushes do not start an APK build. A successful CI run would still not be the same as device testing. Before calling this release complete, verify:
2. Install and launch on Samsung Galaxy A07 / Android 17.
3. Overlay permission flow and crosshair/panel open-close.
4. Accessibility service enable/disable, Crazy Tap start/stop, macro playback and optional Volume Up mapping.
5. FF and FF MAX launch, profile persistence, app restart.
6. Check Android logcat for crashes and service lifecycle issues.

## Current source implementation
- Kotlin native UI, black/neon-green theme
- Package: `com.xeno.knoxsgamespace`
- Crazy Tap and manual macro playback through AccessibilityService
- Crosshair and floating panel through OverlayService
- Optional Volume Up hardware-key mapping to one configured screen coordinate (Accessibility key filtering)
- Device monitor: battery level/temperature, Android thermal severity, available/total RAM
- System Magnification settings shortcut
- Local sensitivity profiles via SharedPreferences
- No ads, billing, VIP gate or subscription

This tracker deliberately separates implemented features from planned/limited features. Do not label the app a complete GG clone until all feasible modules are implemented and tested.