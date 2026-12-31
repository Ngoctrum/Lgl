# MoraCore UI skin

MoraCore is a visual redesign of the public [LGLTeam Android Mod Menu](https://github.com/LGLTeam/Android-Mod-Menu), inspired by the supplied violet artwork.

## What changed

- Violet/black glass panel with rounded corners and a thin glow border
- New fox-orb floating icon in `res/drawable/ic_moracore_orb.xml`
- Branded header, status pill, compact settings action, and balanced footer
- Card-style toggles, sliders, selectors, inputs, collapsible groups, and buttons
- New neutral controls that demonstrate every important UI state
- Removed the startup advertisement dialog and toast
- Native `Changes(...)` callback is intentionally a no-op and the hook thread does not start. This version is a safe UI template only.

## Main customization points

- Palette and dimensions: `app/src/main/java/com/android/support/Menu.java`
- Header copy and settings list: `app/src/main/jni/Menu/Menu.cpp`
- Demo control list: `app/src/main/jni/Main.cpp`
- Floating icon: `app/src/main/res/drawable/ic_moracore_orb.xml`
- Static design preview: `Docs/MoraCore-preview.svg`

## Verified build

The debug APK was built successfully with:

- Java 17
- Gradle 8.14.9
- Android Gradle Plugin 8.11.2
- Android SDK 36
- Android NDK 27.0.12077973
- ARMv7 and ARM64 ABIs

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## License

This derivative remains under GNU GPL-3.0. Keep `LICENSE`, source availability, attribution, and GPL notices when redistributing it.
