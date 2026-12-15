First official release of Liqueed: an Android Liquid Glass optical material for Jetpack Compose.

**Highlights**
- Real backdrop capture with edge refraction, rounded-corner lens, native Gaussian blur, restrained dispersion and rim lighting
- New Swirl control; softened rim mapping that avoids corner folds and edge streaks
- Optimised sample APK (R8, non-debuggable, debug-signed) for judging real performance
- Sample defaults taken from device Test 3

**Notes**
- Visuals checked by screenshots on one device only; emulator pixel tests are not reliable evidence.
- No GPU profiling baseline yet.
- Full shader path needs Android 13+ (API 31–32 blur only, older devices get a translucent fallback).
