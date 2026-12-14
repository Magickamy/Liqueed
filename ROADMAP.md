# Liqueed — Product & Rendering Roadmap

This document is the persistent source of truth for the intended visual direction, rendering architecture, implementation priorities, and current limitations of Liqueed.

## Product vision

Build a reusable, production-minded liquid-glass rendering library for Android with Kotlin and Jetpack Compose. The visual target is the supplied Pinterest screen recording: a floating, horizontally elongated water-like glass capsule over a soft, rounded, blue textured background. The same material behavior must work on pills, buttons, cards, circular controls and other supported surfaces—not only the audio capsule.

## Target visual language

- A stretched capsule with a continuous convex crown and fuller, rounded ends.
- The **entire perimeter** behaves like a convex lens: top, bottom, rounded ends and corner transitions all magnify, bend and deform backdrop features.
- The lens field is derived from the nearest point and local normal of the complete surface boundary; its strength fades toward the central region.
- A readable, transparent center; backdrop features should remain recognizable but visibly displaced.
- Cool blue reflections near the ends and restrained magenta/pink environmental reflections through the center.
- A glossy contact rim, subtle dark contact line, broad soft highlights and convincing volume.
- All components share one optical material system; silhouettes differ by component shape, not by using unrelated effects.
- Foreground text, timer and icons remain crisp and undistorted.
- Avoid flat neon outlines, opaque frosted fill and a perfect circular droplet silhouette.

## Rendering architecture principles

- Use one shared rendering pipeline/material model for Surface, Card, Button, Pill, Dialog, Navigation and future components.
- Separate backdrop acquisition, blur, refraction/distortion, lighting/reflections, tint, edge treatment and foreground content rendering.
- Keep host backdrop ownership and capture boundaries explicit. Never claim to capture arbitrary window content if only a supplied Compose slot is sampled.
- Prefer GPU shader paths (AGSL / RuntimeShader where supported), with platform/version checks and documented fallbacks.
- Expose normalized, well-documented material parameters through tokens/presets.
- Profile GPU time, memory, overdraw and frame pacing on real devices before treating an effect as production-ready.

## Roadmap

### 0.1 — Foundation (completed)
- [x] Token-driven renderer and presets
- [x] Compose surface, pill and button
- [x] Sample application

### 0.2 — Component system (mostly complete)
- [x] Card, switch, slider, navigation container and dialog container
- [x] Reusable motion specs
- [ ] Screenshot tests across light/dark and varied backdrops
- [ ] Accessibility and interaction-state review

### 0.3 — Backdrop foundation (in progress)
- [ ] Stable host-owned backdrop provider API with explicit capture bounds and lifecycle
- [x] Backdrop capture/replay implementation compiled and passed CI
- [x] Android 12+ blur path with graceful fallback on older Android versions
- [ ] Tests for nested providers, resize, scrolling, clipping, coordinate mapping and missing providers
- [ ] GPU profiling and benchmark baseline

### 0.4 — Optical volume engine (in progress)
- [x] AGSL rounded-capsule distance and normal field
- [x] Perimeter-wide convex-lens displacement, not only end-cap distortion
- [x] Additional radial magnification and tangential shear in rounded corners
- [x] Independent shader-space backdrop blur on API 33+
- [x] Shared renderer and clear-material defaults across all component surfaces
- [ ] Calibrate geometric warp and blur against high-contrast on-device test patterns
- [ ] Curvature-aware geometry for arbitrary Compose Shapes and end caps
- [ ] Separate nested convex material for the stop/action button
- [ ] Better calibrated contact line, Fresnel response and environmental reflection
- [ ] GPU profiling and real-device frame pacing tests
- [ ] Static and animated reference comparisons in the sample app

### 0.5 — Motion and material behavior
- [ ] Organic morphing between compatible shapes
- [ ] Smooth response to press, drag, focus, recording and disabled states
- [ ] Stable optical effects during size/position changes
- [ ] Reduced-motion option and accessibility-safe behavior

### 0.6 — Production readiness
- [ ] API stability review and semantic versioning
- [ ] Compose UI and screenshot tests across Android versions
- [ ] Accessibility audit and performance budgets
- [ ] Maven publishing workflow
- [ ] Sample gallery, API reference and migration guide

## Acceptance criteria for the visual target

1. All glass surfaces show a consistent convex-volume material, independent of their component role.
2. Background texture is visibly magnified and bent across the complete perimeter, not only at the two ends.
3. Blur is independently visible and adjustable without replacing or masking refraction.
4. Blue reflections and restrained pink center reflections provide depth without obscuring the backdrop.
5. The contact rim and subtle inner contact line create a volumetric boundary, not a uniform neon stroke.
6. Foreground text/icons remain crisp, correctly contrasted and undistorted.
7. Motion does not cause flicker, coordinate drift, stale backdrop frames or unacceptable frame drops.

## Current implementation status and guardrails

- AGSL currently approximates rounded surfaces using a signed-distance and normal field. It is not arbitrary Shape-aware and is not a physically complete Snell-law renderer.
- The current perimeter-lens field applies normal displacement, corner radial mapping and a small tangential shear around the full boundary.
- API 33+ uses a five-sample shader-space blur kernel. Its GPU cost must be benchmarked on device.
- API 31–32 retain native blur; API 26–30 retain the translucent fallback.
- Do not claim physical accuracy, path-aware normals, production performance or verified reference matching until device testing confirms them.
- Keep the sample useful as a visual test bench, not just a component showcase.
