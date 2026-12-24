# GG Game Space APK — A–Z Feature Audit

**Source:** user-supplied `GG Game Space.apk`  
**Package namespace observed:** `com.zjx.gamebox`  
**APK structure:** 1,362 ZIP entries; six DEX files.  
**Method:** static inspection of DEX class names and packaged resource/layout names. This confirms that code/resources for a module exist; it does not prove that every feature works on every device or that every menu is enabled in the supplied build.

## Confirmed feature modules found in the APK

| Feature / module | Evidence found | What can safely be concluded |
|---|---|---|
| Crosshair | `plugin/crosshair/CrosshairPlugin`, settings view, crosshair drawable assets | Crosshair overlay/settings module exists. |
| Device information | DeviceInfoPlugin, floating panel, battery/FPS/temperature graph viewers | Device information panel and graph screens exist. Exact telemetry accuracy/device support needs runtime testing. |
| Do Not Disturb | `DoNotDisturbPlugin`, menu icon | DND integration module exists. |
| Free Fire sensitivity | `FFSensitivityPlugin`, settings view, menu icon | Free Fire sensitivity settings module exists. It does not establish that game memory is modified. |
| General RC / dynamic controls | `GeneralRCPlugin`, dynamic RC adjustment views, floating panel, data manager | General configurable control/RC adjustment system exists. Exact semantics need UI/runtime inspection. |
| Macro | MacroPlugin, MacroMenuView, recorder control/save panels, OperationEditor, TimeBlockEditor | Macro menu, recorder UI, save flow and operation/time editors exist. |
| Magnifier | MagnifierPlugin, scalable view, screen capture service, hunting modes | Screen magnifier module exists, with modes: Hawkeye, Light, Night, Pure, Reverse, Sharpen and Sketch. |
| Mapping / key mapping | MappingPlugin, floating panel, keymap upload panel, mapping settings | Mapping editor and floating mapping panel exist. |
| Converter / controller mapping | ConverterPlugin, VirtualMouseView, settings views for Free Look, Joystick, Long Press Group, Macro, Normal Touch, Scroll and Swipe | Input conversion/controller mapping supports multiple component types in code/resources. |
| Performance Booster | PerformanceBoosterPlugin, menu icon | Performance booster module exists; actual system-level effect is not established by static inspection. |
| Process Info | ProcessInfoPlugin and ProcessInfoView | Process information screen exists. |
| Screen Management | ScreenManagementPlugin and settings view | Screen management module exists. |
| Screen Off | ScreenOffPlugin and floating view | Screen-off tool exists. |
| Sound Effects / Equalizer | SoundEffectPlugin, settings view, equalizer menu icon | Sound-effect/equalizer module exists. |
| Stopwatch / Timer | StopWatchPlugin, setting/view/menu classes and menu icon | Stopwatch/timer tool and floating/menu UI exist. |
| Touch Statistics | TouchStatisticsPlugin and panel view | Touch statistics panel exists. |
| Clear Memory | ClearMemoryPlugin and loading view | Memory-clear module exists. |
| Plugin settings | PluginSettingsView, settings page and settings layouts | Central and per-plugin settings UI exists. |
| Game library / launch | add-game and start-game layouts, game controller/add-game resources | Game add/select/start UI resources exist. |

## A–Z inventory (feature names, not a claim that each letter is a separate feature)

- **A — Add Game / App Library:** add-game and start-game UI resources found.
- **B — Booster:** Performance Booster module found.
- **C — Clear Memory; Crosshair; Controller Converter:** all have app-specific classes/resources.
- **D — Device Info; Do Not Disturb:** both modules found.
- **E — Equalizer / Sound Effects:** SoundEffect module and equalizer menu icon found.
- **F — Free Fire Sensitivity; Free Look controls:** sensitivity module and Free Look component settings view found.
- **G — General RC / Dynamic RC adjustment:** configurable RC views and floating panel found.
- **H — Hawkeye magnifier mode:** magnifier hunting mode class found.
- **I — Input mapping:** mapping and converter modules found.
- **J — Joystick mapping:** JoystickComponentSettingsView found.
- **K — Key Mapping / Keymap editor:** mapping/keymap editor classes and settings found.
- **L — Long Press Group:** component settings view found.
- **M — Macro Recorder / Macro Editor / Magnifier:** recorder, save, operation editor and time-block editor found; magnifier module found.
- **N — Night / Normal Touch:** Night magnifier mode and Normal Touch component settings found.
- **O — Operation Editor:** macro operation editor found.
- **P — Process Info / Performance Booster / Pure magnifier mode:** corresponding modules/classes found.
- **Q — Quick floating panels:** multiple plugin floating-panel classes found; a universal quick panel is not established.
- **R — Reverse / RC Data Manager:** Reverse magnifier mode and RC data manager found.
- **S — Screen Management / Screen Off / Screen Magnifier / Sound Effects / Stopwatch / Swipe / Scroll:** corresponding modules or component settings found.
- **T — Touch Statistics / Temperature Graph / Time Block Editor:** corresponding classes/views found.
- **U — User-configurable control components:** multiple component settings views found; exact supported user workflows need runtime inspection.
- **V — Virtual Mouse:** VirtualMouseView found.
- **W — Widget / Floating Views:** plugin floating panels and scalable views found; do not assume every panel is freely resizable.
- **X — X/Y touch coordinates:** not confirmed from class names alone; inspect macro/mapping UI before claiming.
- **Y — Y-axis / sensitivity tuning:** not confirmed as a separate named feature.
- **Z — Zoom / magnifier scaling:** MagnifierScalableView and magnifier settings resources found.

## Important distinctions / not yet verified

1. Static APK inspection is not a live execution test. Feature presence does not guarantee compatibility with Android 17, Samsung One UI, or every game.
2. FPS and temperature graph screens exist, but their data source, refresh rate and accuracy are not confirmed. Do not label battery temperature as CPU/GPU temperature.
3. Performance Booster and Clear Memory modules exist; their actual impact on modern Android memory/process scheduling is unverified.
4. DND, Screen Off, screen capture, overlays, key mapping and input conversion can require special permissions, accessibility, MediaProjection, or device-specific support.
5. Macro recording/editor classes exist, but exact recording semantics, playback timing, and restrictions need dynamic inspection.
6. Free Fire sensitivity settings exist, but static evidence does not prove direct in-game sensitivity injection or guaranteed gameplay effects.
7. Billing-related libraries/classes are present in the APK. This audit does not attempt to bypass purchases, VIP, licensing, ads, or server-side entitlement checks.
8. No proprietary source code is copied into Knox's Game Space. The goal is an independent implementation of feasible user-facing functionality.

## Knox's Game Space implementation checklist

Use these statuses only after checking the current source:
- **Existing in Knox's:** code is present in the repository; not necessarily build/device tested.
- **Needs implementation:** no matching implementation confirmed.
- **Permission / device limited:** feasible only with Android permissions, APIs, Shizuku/root, or hardware support.
- **Not verified:** APK contains a module, but its exact behavior is not yet known.

### Priority implementation groups
1. Core: game library/launcher, plugin dashboard, settings and floating panel.
2. Input: macro recorder/editor, key mapping, controller converter (joystick, virtual mouse, free look, swipe, scroll, long press).
3. Overlay tools: crosshair, magnifier modes, floating controls.
4. Device tools: device info, process info, FPS/temperature graph with honest telemetry labels, touch statistics.
5. System tools: DND, screen off, screen management, clear memory, performance booster.
6. Extras: Free Fire sensitivity profiles, sound effects/equalizer, stopwatch.

**Build policy:** APK build intentionally skipped. This document is a static APK inventory, not a completed Knox's implementation or test report.


## Current Knox's repository comparison (source inspection on 2026-12-24)

Inspected the current `MainActivity.java`, `FloatingService.java` and `AndroidManifest.xml` in the Knox's repository. These are source-presence findings only; no APK build or device test was run.

### Present in current Knox source
- Game library: lists launcher apps, search, launch, favourites.
- Device monitor: battery percentage/temperature, RAM and storage.
- Ping test: runs a ping to 1.1.1.1 (network/environment dependent).
- Floating panel: movable launcher bubble; panel has music volume and screen brightness sliders.
- Local sensitivity profile: General, Red Dot, 2x, 4x, Sniper and Free Look values saved locally; user must enter values in-game.
- Session stopwatch / launch count.
- Do Not Disturb toggle (requires notification-policy access).
- Keep-screen-on toggle.
- Profile backup export/import.

### Not found in the inspected Knox source yet
- Macro recorder, macro editor and macro playback.
- Crosshair overlay.
- Magnifier / screen capture modes.
- Key mapping and controller/input converter (joystick, virtual mouse, free look, swipe, scroll, long press).
- FPS and temperature graphs / touch statistics.
- Process Info, Clear Memory and Performance Booster.
- Screen Off and Screen Management tools.
- Sound Effects / Equalizer.
- Dedicated plugin dashboard and per-plugin settings.

### Status warning
“Not found” means absent from the three inspected current source files, not a claim that no code exists anywhere else in the repository. Recheck the complete repository tree before implementation. The existing Knox features above are also not yet build/device verified.


## Implementation update — 2026-12-24
A visual-only crosshair overlay service was added to Knox's source. It uses Android's application-overlay permission and draws a centered green reticle. It is non-touchable and does not automate input, modify game memory, control recoil, or provide aim assistance.

The MainActivity now exposes Enable/Disable Crosshair controls. The manifest declares the service. This is source implementation only: compilation and device behavior have not yet been verified. Remaining modules listed above are still pending; do not treat the app as a complete GG Game Space replacement yet.


## Additional system tool — Screen Off
A Device Admin receiver and explicit user-consent activation flow were added. Once the user activates the administrator in Android's system dialog, the Screen Off button calls DevicePolicyManager.lockNow(). The user can deactivate the administrator from Android settings. Source-only change; not build/device tested.


## Permission Center implementation — 2026-12-24
Added an in-app Permission Center with system-setting shortcuts for overlay, modify system settings, DND access, usage access, accessibility settings, and battery optimization settings. Added user-initiated MediaProjection consent request and Android 13+ notification runtime permission request. This is a permission launcher/consent entry point, not proof that every permission is granted or that the dependent features are implemented. Accessibility and screen capture require their own service implementations before they can power advanced game tools. No permissions are silently enabled.
