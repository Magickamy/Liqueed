# Changelog

## 0.5.0-alpha10 — Production shader child-input probe

- Changed the Core diagnostic to run the production optical RuntimeShader against a synthetic cyan GraphicsLayer input in raw-child-sampling mode.
- Expected cyan output confirms the production shader can read the RenderEffect child shader; magenta remains reserved for the minimal FX probe.


## 0.5.0-alpha09 — Production shader isolation

- Added a Core diagnostic that runs the production optical RuntimeShader against a synthetic cyan GraphicsLayer input.
- The Core test supplies every production uniform and forces the shader's early magenta return.
- This separates production-shader execution from real backdrop capture, layer positioning and refraction coordinates.


## 0.5.0-alpha08 — Synthetic-input RenderEffect probe

- Added an isolated GraphicsLayer diagnostic that records a synthetic cyan surface and applies a minimal AGSL RuntimeShader RenderEffect expected to turn it magenta.
- This test bypasses backdrop capture, production shader coordinates and optical calculations.
- Moved the production shader's magenta diagnostic return to the start of main() so it bypasses all optical math.


## 0.5.0-alpha07 — Independent renderer diagnostics

- Added a solid Compose draw probe that bypasses backdrop capture and all shader effects.
- Added a standalone AGSL RuntimeShader/ShaderBrush probe that bypasses RenderEffect and backdrop sampling.
- Kept a separate RuntimeShader RenderEffect probe to isolate the effect-compositing path.
- Split the diagnostic controls into two rows so each test can be selected clearly.


## 0.5.0-alpha06 — Isolated RuntimeShader probe

- Added a solid magenta diagnostic mode that bypasses backdrop sampling and optical calculations.
- Use this probe to confirm that the RuntimeShader RenderEffect reaches the clipped glass surface before testing backdrop coordinates or refraction.


## 0.5.0-alpha05 — Backdrop sampling bounds

- Clamp every AGSL backdrop sample, including blur taps and chromatic offsets, to the captured backdrop's pixel bounds.
- Keep sampling outside the glass silhouette enabled so perimeter refraction can still pull in surrounding backdrop pixels.
- Preserve the existing optical field, corner radii, material parameters and lighting from alpha04.


## 0.5.0-alpha04 — Renderer diagnostic build

- Added raw-backdrop, blur-only, fixed-shift and lens-only AGSL diagnostic passes.
- Added a device-test selector so the backdrop input path can be validated independently from the optical model.
- Kept the app UI and Compose integration in Kotlin; language migration is not indicated unless the diagnostic confirms a platform rendering limitation.


## 0.5.0-alpha03 — Shape-aware optical material prototype

- Reworked the shared AGSL material around a per-surface perimeter distance/normal field.
- Pass each Compose `Outline.Rounded` corner radius independently to the shader.
- Added radial magnification in rounded corners and a normalized 9-tap shader-space blur kernel.
- Kept refraction, blur, tint and reflective response as independent material stages.
- Added a high-contrast sky/grass grid backdrop and rounded rectangular weather panel to the device test bench.
- Unified all component defaults around the same clear material preset.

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
