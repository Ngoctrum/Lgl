# MoraCore UI skin

MoraCore is a visual redesign of the public [LGLTeam Android Mod Menu](https://github.com/LGLTeam/Android-Mod-Menu), inspired by the supplied violet artwork.

## What changed

- Vertical 360 dp touch layout that stays distinct from desktop-style ImGui panels
- Violet/black glass panel with rounded corners and a thin glow border
- Original MoraCore fox hero, crown artwork, and floating orb
- Three working tabs: Home, Style, and About
- Branded header, live interface state, hero banner, and balanced footer
- Card-style toggles with descriptions, sliders, selectors, inputs, and collapsible groups
- Responsive width that fits narrow phone screens
- Removed the startup advertisement dialog and toast
- Native `Changes(...)` callback is intentionally a no-op and the hook thread does not start. This version is a safe UI template only.

## Main customization points

- Palette and dimensions: `app/src/main/java/com/android/support/Menu.java`
- Header copy and settings list: `app/src/main/jni/Menu/Menu.cpp`
- Demo control list: `app/src/main/jni/Main.cpp`
- Floating icon: `app/src/main/res/drawable/ic_moracore_orb.xml`
- Hero mascot: `app/src/main/res/drawable/ic_moracore_hero.xml`
- Static design preview: `Docs/MoraCore-preview.svg`

## Verified build

The debug APK was built successfully with:

- Java 17
- Gradle 8.13
- Android Gradle Plugin 8.11.2
- Android SDK 36
- Android NDK 27.0.12077973
- ARMv7 and ARM64 ABIs

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## License

This derivative remains under GNU GPL-3.0. Keep `LICENSE`, source availability, attribution, and GPL notices when redistributing it.
