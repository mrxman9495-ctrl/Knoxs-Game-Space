# GG Game Space — DEX Feature Map

Analyzed the owner-provided `GG Game Space.apk` archive locally by inspecting the strings and class-name descriptors in each DEX. This is static inventory, not a full decompile or runtime test.

## Archive layout
- `classes.dex`: 7,770,788 bytes
- `classes2.dex`: 33,660 bytes
- `classes3.dex`: 7,596,516 bytes
- `classes4.dex`: 6,283,772 bytes
- `classes5.dex`: 8,031,596 bytes
- `classes6.dex`: 1,274,728 bytes

## Feature references located
| Module / clue | DEX files with matching references |
|---|---|
| Macro Recorder | classes3.dex, classes5.dex |
| Free Fire sensitivity | classes3.dex, classes5.dex |
| Floating window manager | classes3.dex, classes5.dex |
| Shizuku user service implementation | classes3.dex |
| Premium / membership + `getIsPremium`, `getPremiumInfo` | classes3.dex, classes5.dex |
| Temperature graph / FPS graph viewer | classes3.dex, classes5.dex |
| Mapping plugin | classes3.dex, classes5.dex |
| Crazy Tap / `enableCrazyTap` / `CrazyTapOperation` | classes5.dex |
| Crosshair plugin | classes5.dex |
| Magnifier plugin | classes5.dex |

## Interpretation
The app's feature code and related UI/model references are concentrated in DEX 3 and DEX 5, while the other DEX files may contain app framework, dependencies, or unrelated code. Matching strings alone cannot reveal full call chains, method bodies, runtime permission requirements, server-side entitlement decisions, or actual game compatibility.

## Next reverse-engineering steps
- Decode the binary manifest and enumerate declared permissions, activities, services, receivers, and providers.
- Decompile DEX 3 and DEX 5 with JADX; trace feature launch points to service/API calls and settings models.
- Identify which UI entries are premium-gated by following entitlement checks, without patching GG's original premium checks.
- Implement feature equivalents independently in Knox's package and test each feature on-device.
