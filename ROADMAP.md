# Liqueed — Product & Rendering Roadmap

This document is the persistent source of truth for the intended visual direction, rendering architecture, implementation priorities, and current limitations of Liqueed. Read it before planning or implementing future work. Do not silently replace the target with a generic frosted-glass UI.

## Product vision

Build a reusable, production-minded Liquid Glass rendering library for Android with Kotlin and Jetpack Compose. The target is a convincing optical material, not merely translucent cards with blur.

The visual reference is the supplied Pinterest screen recording (10.6 seconds): a floating, horizontally elongated voice-control capsule over a soft, rounded, blue textured background. The capsule behaves like a thick, transparent, smoothly deformed glass object. Its contents remain crisp while the background is visibly distorted through the material.

### Target visual language

- Thick, clear, rounded glass with a continuous organic silhouette; avoid a flat pill with a simple border.
- Strong but controlled background refraction: objects behind the glass should bend, magnify, compress, and shift near curved edges.
- Subtle chromatic separation at high-curvature edges (blue/cyan and magenta/pink fringes), not a constant RGB outline.
- Iridescent internal reflections with restrained blue, violet, pink, and occasional warm amber tones.
- Soft specular highlights, directional reflections, bright rim lighting, and believable edge thickness.
- Layered depth: a brighter outer rim, darker/thicker side zones, transparent center, and localized reflections.
- Smooth organic contour and subtle shape animation; avoid a rigid, generic rounded rectangle.
- UI content (icons, timer, labels) should stay sharp and readable above the optical material.
- Effects must react consistently to shape, size, corner curvature, light direction, and animation state.

## Rendering architecture principles

- Use one shared rendering pipeline/material model for Surface, Card, Button, Pill, Dialog, Navigation and future components. Components must not implement independent one-off glass effects.
- Separate backdrop acquisition, blur, refraction/distortion, lighting/reflections, tint, edge treatment, and content rendering into explicit layers.
- Keep the host app's backdrop ownership and capture boundaries explicit. Never claim to capture arbitrary window content if only a supplied Compose slot is sampled.
- Prefer GPU shader paths (AGSL / RuntimeShader where supported) for per-pixel distortion and optical effects. Keep platform/version checks and a documented fallback.
- Expose normalized, well-documented material parameters through tokens/presets; avoid hard-coded visual behavior inside individual components.
- Keep content rendering independent from the glass material so text and icons do not become blurred or distorted unintentionally.
- Profile GPU time, memory, overdraw, and frame pacing on real devices before treating an effect as production-ready.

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

### 0.3 — Backdrop foundation (in progress; do not mark complete until CI and device validation pass)
- [ ] Stable host-owned backdrop provider API with explicit capture bounds and lifecycle
- [ ] Correct, compiling backdrop capture/replay implementation
- [ ] Android 12+ blur path with graceful fallback on older Android versions
- [ ] Sample screen with high-contrast shapes/textures behind multiple glass shapes
- [ ] Tests for nested providers, resize, scrolling, clipping, coordinate mapping and missing providers
- [ ] GPU profiling and benchmark baseline
- [ ] Accurate README/API documentation of capture limitations

### 0.4 — Optical refraction engine (in progress)
- [x] First AGSL / RuntimeShader pass for rounded-rectangle edge displacement on Android 13+
- [ ] Shape-aware AGSL / RuntimeShader renderer for per-pixel background displacement
- [ ] Shape-aware normal approximation and edge curvature controls
- [ ] Thickness/depth model with center-to-edge optical transition
- [ ] Chromatic aberration limited to curved/high-curvature edge regions
- [ ] Iridescence and angle/light-dependent color response
- [ ] Specular highlights, rim lighting and directional reflections
- [ ] Parameterized material presets (clear, frosted, iridescent, dark)
- [ ] Static and animated shader previews in the sample app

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

A milestone is not complete because the project compiles or because a surface looks translucent. Evaluate against the supplied reference:

1. Background features are visibly displaced through the glass, especially near its curved ends.
2. The center remains transparent enough to preserve recognizable background detail.
3. Edge thickness, rim highlights and internal reflections create a sense of a 3D glass volume.
4. Chromatic color fringes appear selectively at refractive edges rather than as a flat border.
5. The capsule silhouette feels continuous and organic, not like a standard Material rounded rectangle.
6. Foreground text/icons remain crisp, high-contrast and undistorted.
7. Animation does not cause flicker, coordinate drift, stale backdrop frames or unacceptable frame drops.

## Current implementation status and guardrails

- The 0.2 renderer is layered translucent gradients, tint, edge highlights and shadows; it is not physical refraction.
- The 0.3.2 backdrop capture/blur implementation compiles and passes CI, but still requires device validation and edge-case tests before milestone 0.3 can be marked complete.
- The first 0.4 alpha shader displaces backdrop samples near an approximated rounded-rectangle edge band on API 33+. It is not yet Shape-aware and does not implement chromatic aberration, iridescence, or a physically accurate thickness model.
- API 31–32 retain native blur; API 26–30 retain the translucent fallback.
- Do not describe blur as refraction. Blur softens; refraction spatially displaces the background.
- Do not claim physical thickness, chromatic aberration, iridescence, or dynamic lighting until each is actually implemented and verified.
- Keep the sample app useful as a visual test bench, not just a component showcase.
- Every future patch must be based on the latest main commit, checked with `git apply --check`, and run through Android CI before it is described as successful.
