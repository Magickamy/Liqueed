# Liqueed — Liquid Glass for Jetpack Compose

An extensible Android UI library for optical-glass surfaces, controls and motion, built with Kotlin and Jetpack Compose.

> **Rendering honesty:** the default renderer provides layered translucency, tint, edge lighting, gradient highlights and elevation. It does not claim arbitrary live backdrop refraction. Real backdrop blur requires a host-provided blurred layer or a platform-specific capture pipeline; shader refraction is an opt-in enhancement and must be profiled on target devices.

## Modules
- `:liquidglass` — reusable library.
- `:sample` — interactive showcase.

## Requirements
- Android Studio / JDK 17
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- compileSdk 35, minSdk 26

## Quick start
```kotlin
LiquidGlassSurface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    style = LiquidGlassStyle.Aurora,
) { Text("Hello glass") }

LiquidGlassButton(onClick = {}, contentDescription = "Add") {
    Text("+")
}
```

## Components
- `LiquidGlassSurface` — configurable base surface.
- `LiquidGlassCard` — padded content container.
- `LiquidGlassPill` — capsule container.
- `LiquidGlassButton` — accessible clickable glass control.
- `LiquidGlassSwitch` — accessible toggle control.
- `LiquidGlassSlider` — Material slider with glass track container.
- `LiquidGlassNavigationBar` — bottom navigation container.
- `LiquidGlassDialog` — glass dialog container.

## Customization
Use `LiquidGlassStyle` / `LiquidGlassTokens` to configure tint, highlight, edge, shadow, radius, border, blur hint and lighting. Prefer tokens over one-off values. Components accept caller modifiers and content so they can be composed into different products.

## Backdrop blur integration
Place a blurred representation of the screen content behind the glass surface, then draw `LiquidGlassSurface` above it. Avoid capturing the whole window for every component: that can create expensive readbacks and feedback loops. Keep the backdrop provider owned by the host application.

## Performance & accessibility
- Keep blur radii modest and avoid animating large blurred layers.
- Use `enabled`, semantic roles and content descriptions on controls.
- Respect system animation preferences in host applications; `LiquidGlassMotion` exposes reusable motion specs.
- Test on low-end GPUs and API 26–30 devices; blur behavior differs by platform.

## Build
Open in Android Studio and run the `sample` configuration. CLI: `./gradlew :sample:assembleDebug` (after generating the Gradle wrapper in Android Studio or with a local Gradle installation).

## Roadmap
See [ROADMAP.md](ROADMAP.md). Contributions and bug reports are welcome; see [CONTRIBUTING.md](CONTRIBUTING.md).
