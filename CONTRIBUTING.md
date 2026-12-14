# Contributing

1. Keep public APIs small, composable and source-compatible where practical.
2. Add new visual parameters to tokens before hard-coding component-specific values.
3. Provide a graceful fallback for API-dependent rendering.
4. Add or update sample usage and tests with each component.
5. Do not describe a visual approximation as true physical refraction or live backdrop sampling.
6. Run `./gradlew :liquidglass:assembleDebug :sample:assembleDebug :liquidglass:test` before submitting changes.
