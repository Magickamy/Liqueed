# Liqueed

A reusable liquid-glass material and component library for Android, built with Kotlin and Jetpack Compose.

> **Renderer status (0.5.0-alpha01):** On Android 13+ the shared AGSL path approximates a convex liquid capsule. A signed-distance/normal field follows the entire rounded perimeter, so top, bottom, end caps and their transitions all bend and magnify backdrop detail. A dedicated perimeter-lens token controls this effect. A low-amplitude crown, restrained dispersion, contact rim and localized reflections add volume. Foreground Compose content is drawn afterwards and remains sharp. Android 12 (API 31–32) uses native blur; Android 8–11 use the translucent fallback.

## Modules

- `:liquidglass` — reusable Compose material and UI components.
- `:sample` — interactive on-device optical test bench.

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
        AppBackground()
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

`LiquidGlassSurface` and higher-level components use the nearest backdrop provider. The provider captures only its explicit `background` slot. It does not sample arbitrary content outside that slot, sibling composables, Android Views or the host window.

## Optical model and limitations

- API 33+: AGSL/RuntimeShader approximates a convex capsule with a full-perimeter lens field. The nearest point and outward normal are evaluated at every pixel; a radial profile magnifies/deforms backdrop detail around the top, bottom, end caps and corner transitions.
- API 31–32: native blur fallback.
- API 26–30: translucent tint and edge fallback.

The optical shader is a real-time visual approximation, not a complete physical Snell-law renderer. Arbitrary Shape path geometry, measured device light probes, physically based multilayer transmission and production GPU benchmarks remain future work. Blur softens; refraction spatially displaces the background. The sample app exposes independent controls for perimeter lens, refraction, blur, transparency, dispersion, reflections and optical thickness.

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

## Material parameters

`LiquidGlassTokens` exposes normalized `blurStrength`, `refractionStrength`, `perimeterLensStrength`, `chromaticAberration`, `iridescence`, `opticalThickness`, `surfaceAlpha`, plus tint, highlight, edge, radius and elevation. Values are shared across components; the renderer does not implement one-off effects per component.

## CI

GitHub Actions builds the sample and library and runs JVM unit tests on pushes and pull requests. The device test workflow publishes a debug APK artifact.

## Roadmap

See [ROADMAP.md](ROADMAP.md).

## License

See [LICENSE](LICENSE).
