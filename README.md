# Liqueed

A reusable Liquid Glass-inspired component library for Android, built with Kotlin and Jetpack Compose.

> **Current renderer status:** Liqueed currently draws layered translucent surfaces, specular highlights, edge strokes and shadows. It does **not** capture the app window, blur arbitrary content behind a surface, or perform physically accurate backdrop refraction. The `blurStrength` and `refractionStrength` values are design hints for the current renderer.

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

Example:

```kotlin
LiquidGlassCard(
    modifier = Modifier.fillMaxWidth(),
    tokens = LiquidGlassPresets.Aurora,
) {
    Text("Hello glass")
}
```

## Components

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

1. Stabilize the Compose API and automated build.
2. Add device-level visual tests and accessibility coverage.
3. Prototype a separate Android 13+ shader renderer with graceful fallbacks.
4. Evaluate true backdrop capture/refraction approaches and their performance costs before exposing them as a stable API.

## License

See [LICENSE](LICENSE).
