# Liqueed

A reusable Liquid Glass-inspired component library for Android, built with Kotlin and Jetpack Compose.

> **Renderer status (0.3.0-alpha01):** `LiquidGlassBackdrop` records the background content explicitly supplied by the host app. `LiquidGlassSurface` replays a blurred copy of that content on Android 12 (API 31) and later. Android 8–11 keep the translucent gradient/edge-highlight fallback. The provider does not capture the whole app window or unrelated sibling content, and `refractionStrength` does not yet perform physical pixel displacement.

## Modules

- `:liquidglass` — reusable Compose UI library.
- `:sample` — interactive showcase app.

## Requirements

- Android Studio with Android Gradle Plugin 8.7.3 support
- JDK 17
- Gradle 8.9
- Android SDK 35
- Minimum Android version: API 26

## Build

If Gradle is installed:

```bash
gradle assembleDebug
gradle testDebugUnitTest
```

Open the repository root in Android Studio and allow Gradle sync to complete to build from the IDE.

## Use the library

Add the module to your project:

```kotlin
// settings.gradle.kts
include(":liquidglass")
```

```kotlin
// app/build.gradle.kts
dependencies {
    implementation(project(":liquidglass"))
}
```

Wrap a host-owned background and the glass content in `LiquidGlassBackdrop`:

```kotlin
LiquidGlassBackdrop(
    modifier = Modifier.fillMaxSize(),
    background = {
        AppBackground() // Gradients, images and Compose content are supported.
    },
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        tokens = LiquidGlassPresets.Aurora,
    ) {
        Text("Hello glass")
    }
}
```

`LiquidGlassSurface` and the higher-level components automatically use the nearest backdrop provider. The normalized `blurStrength` token maps to a maximum blur radius of 24.dp on API 31+. Without a provider, or on API 26–30, components use the existing translucent fallback.

The provider captures only its `background` slot. It does not sample arbitrary content outside that slot or the host window. Physical refraction/displacement is not implemented yet.

## Components

- `LiquidGlassBackdrop`
- `LiquidGlassSurface`
- `LiquidGlassCard`
- `LiquidGlassButton`
- `LiquidGlassPill`
- `LiquidGlassSwitch`
- `LiquidGlassSlider`
- `LiquidGlassDialog`
- `LiquidGlassNavigationBar`

## Presets

- `LiquidGlassPresets.Clear`
- `LiquidGlassPresets.Frosted`
- `LiquidGlassPresets.Aurora`
- `LiquidGlassPresets.Smoke`

All components accept a `LiquidGlassTokens` instance so an app can define its own tint, highlight, border, shadow, opacity and motion language.

## CI

GitHub Actions builds the sample and library and runs JVM unit tests on pushes and pull requests.

## Roadmap

See [ROADMAP.md](ROADMAP.md).

## License

See [LICENSE](LICENSE).
