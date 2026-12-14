# Changelog

## 0.3.0-alpha01 — Host-owned backdrop prototype

- Added `LiquidGlassBackdrop` to capture a host-supplied Compose background in a reusable graphics layer.
- Glass surfaces now replay a blurred copy of that background on Android 12 (API 31) and later.
- Kept the translucent renderer as a fallback on Android 8–11 and when no provider is present.
- Updated the sample with layered color shapes so backdrop blur is visible and testable.
- Documented capture boundaries and the remaining lack of physical refraction.

## 0.2.0 — Renderer and build foundation

- Reworked the glass surface gradients to scale with the component bounds instead of fixed pixel coordinates.
- Clamped derived alpha values to valid ranges.
- Added validation for dimensions and visual intensity tokens.
- Added a pressed-state scale animation and disabled-state treatment to `LiquidGlassButton`.
- Made the sample screen scrollable and added a live preset/opacity preview.
- Added GitHub Actions build and unit-test workflow.
- Updated documentation to state renderer limitations explicitly.

## 0.1.0

- Initial Compose components, tokens, presets and sample screen.
