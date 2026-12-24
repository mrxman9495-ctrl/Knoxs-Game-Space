# GG Game Space APK — Initial Static Analysis

Target file supplied by the project owner: `GG Game Space.apk`

## Verified package facts
- Android APK archive; approximately 36 MB.
- Package name previously identified as `com.zjx.gamebox` (manifest decoding still needed for independent confirmation in this report).
- Contains six DEX files (`classes.dex` through `classes6.dex`).
- Static string/class references include app modules for:
  - Crosshair: `com.zjx.gamebox.plugin.crosshair.CrosshairPlugin`, `CrosshairSettingsView`, six crosshair type constants.
  - Magnifier: `com.zjx.gamebox.plugin.magnifier.MagnifierPlugin`, `MagnifierPluginUserSettings`.
  - Free Fire sensitivity: `com.zjx.gamebox.plugin.ffsensitivity.FFSensitivitySettingsView`.
  - Device info graphs: `FpsGraphViewerView`, `TemperatureGraphViewerView`.
  - Macro UI: `MacroRecorderRecordingControlPanel`, `MacroRecorderSaveMacroPanel`.
  - Floating panel: `FloatingWindowManager`.
  - Shizuku service reference: `ShizukuUserServiceImpl`.
  - Premium system: `getIsPremium`, `getPremiumInfo`, `CheckPremiumResponse`, `MembershipPremiumInfo`, `MembershipPremiumPlan`, premium product and purchase UI classes.
  - Crosshair style endpoint string: `/api/v3/app/crosshair_plugin/styles/`.

## What this confirms—and what it does not
These DEX strings and class descriptors confirm that code/modules and UI/API references exist in the APK. They do **not** by themselves establish how each feature is executed, which permissions or service calls it requires, whether it is gated by premium at runtime, or whether every feature works on a particular device.

## VIP / Premium architecture clues
The APK contains explicit premium membership response models, premium info/plan/product classes, a premium purchase screen, and `getIsPremium` / `getPremiumInfo` references. This suggests entitlement state is represented in app logic and membership-related API data. The exact check path and backend decision flow require decompilation and call-site tracing; this inventory does not recommend modifying GG's paid entitlement checks.

## Independent Knox implementation plan
1. Trace each feature's entry point, settings model, service/permission dependencies, and runtime start/stop flow from decompiled code.
2. Build clean-room equivalents in Knox's own package and UI; do not copy proprietary code/assets or alter GG's license checks.
3. Prioritize independently implementable tools: crosshair overlay, local sensitivity presets, magnifier, floating control panel, and accessibility-based tap automation with explicit user consent.
4. Investigate macro recording/playback and Shizuku/privileged input separately; document device/game compatibility and anti-cheat limitations.
5. Validate feature behavior on the target Android device and keep implemented, tested, and unsupported statuses distinct.

## Analysis status
Initial archive and DEX string/class inventory completed. Full JADX-style decompilation, manifest permission/service mapping, call graph tracing, and runtime feature tests remain pending.
