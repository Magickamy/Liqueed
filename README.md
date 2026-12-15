# Liqueed

A reusable liquid-glass material and component library for Android, built with Kotlin and Jetpack Compose.

> **Renderer status (0.5.0-alpha04):** On Android 13+ the shared AGSL path reads the actual rounded-corner radii from the Compose `Shape`, builds a local perimeter-normal field, and spatially displaces the backdrop coordinates. A separate normalized 9-tap blur kernel softens the displaced sample. Refraction and blur are independent controls. Angle-dependent highlights and a restrained environment response add material depth. Foreground Compose content is drawn afterwards and remains sharp. Android 12 (API 31–32) uses native blur; Android 8–11 use the translucent fallback.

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
        tokens = LiquidGlassPresets.Clear,
    ) {
        Text("Hello glass")
    }
}
```

`LiquidGlassSurface` and higher-level components use the nearest backdrop provider. The provider captures only its explicit `background` slot. It does not sample arbitrary content outside that slot, sibling composables, Android Views or the host window.

## Optical model and limitations

- API 33+: AGSL/RuntimeShader approximates supported rounded surfaces from their Compose outline. Each corner radius is passed to the shader independently. A signed-distance/normal field drives 2D screen-space refraction around the perimeter; rounded corners add radial magnification. A normalized 9-tap shader-space blur kernel is applied independently to the displaced backdrop sample.
- API 31–32: native blur fallback; geometric refraction is not yet available on this path.
- API 26–30: translucent tint and edge fallback.

The optical shader is a real-time visual approximation, not a complete physical Snell-law renderer. Arbitrary `Outline.Generic` paths currently use a rounded-rectangle approximation; measured device light probes, physically based multilayer transmission and production GPU benchmarks remain future work. Blur softens; refraction spatially displaces the background. The sample includes a high-contrast sky/grass grid, a rounded rectangular weather panel, a pill, a circle and the audio capsule so the same material can be inspected across shapes. A diagnostic selector can isolate raw backdrop sampling, blur-only, known coordinate shift and lens-only output to distinguish a backdrop-pipeline fault from an optical-model fault.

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

`LiquidGlassTokens` exposes normalized `blurStrength`, `refractionStrength`, `perimeterLensStrength`, `chromaticAberration`, `iridescence`, `opticalThickness`, `surfaceAlpha`, plus tint, highlight, edge, radius and elevation. The same renderer and token set are shared by all components; there is no separate audio-capsule-only material.

## CI

GitHub Actions builds the sample and library and runs JVM unit tests on pushes and pull requests. The device test workflow publishes a debug APK artifact.

## Roadmap

See [ROADMAP.md](ROADMAP.md).

## License

See [LICENSE](LICENSE).
