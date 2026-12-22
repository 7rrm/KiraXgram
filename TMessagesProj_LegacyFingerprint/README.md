# Legacy platform fingerprint bridge

Compiles the existing Apache-2.0 Android fingerprint adapter against API 36,
the last SDK exposing `android.hardware.fingerprint`. The main application
compiles against API 37. This is real implementation code packaged in the APK,
not a stub or replacement for Android framework classes.

The bridge retains the existing legacy-device fingerprint callbacks and crypto
objects. The wallet still uses the framework BiometricPrompt on API 30 and
later; the app biometric prompt and its credential policy are unchanged.
No targetSdk or minSdk of the application is changed by this module.

The original adapter license header is retained. Test fingerprint success,
retry, cancellation, credential fallback and encrypted unlock on physical
legacy and current Android devices before release.
