# Liqueed

A reusable liquid-glass material and component library for Android, built with Kotlin and Jetpack Compose.

> **Renderer status (0.5.0-alpha02):** On Android 13+ the shared AGSL path applies a convex lens field around the complete rounded perimeter of every surface, plus a separate five-sample shader-space blur kernel. Refraction and blur are independent controls: the former moves backdrop coordinates; the latter softens the sampled backdrop. Rounded corner regions receive additional radial curvature. Foreground Compose content is drawn afterwards and remains sharp. Android 12 (API 31–32) uses native blur; Android 8–11 use the translucent fallback.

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

- API 33+: AGSL/RuntimeShader approximates every supported rounded surface as a convex liquid lens. The nearest-boundary distance and normal field drives normal displacement around the entire perimeter; rounded corners add radial magnification and tangential shear. A five-sample shader-space blur kernel is applied independently to the displaced backdrop sample.
- API 31–32: native blur fallback; geometric refraction is not yet available on this path.
- API 26–30: translucent tint and edge fallback.

The optical shader is a real-time visual approximation, not a complete physical Snell-law renderer. Arbitrary Shape path geometry, measured device light probes, physically based multilayer transmission and production GPU benchmarks remain future work. Blur softens; refraction spatially displaces the background. The sample exposes independent controls for perimeter lens, refraction, blur, transparency, dispersion, reflections and optical thickness, and includes high-contrast background geometry for visual inspection.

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
