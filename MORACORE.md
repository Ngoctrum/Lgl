# MoraCore UI skin

MoraCore is a visual redesign of the public [LGLTeam Android Mod Menu](https://github.com/LGLTeam/Android-Mod-Menu), inspired by the supplied violet artwork.

## What changed

- Landscape dashboard matching the supplied 1024 × 608 composition
- Left identity rail with logo, character portrait, navigation, and profile footer
- Top status bar, main feature card, large character card, advanced controls, and information card
- Original vector chibi character with cat-ear hood, silver hair, violet eyes, crown, and hair clip
- Working Home, Settings, Theme, About, and Minimize navigation
- Violet/black glass surfaces, diagonal accents, rounded borders, and neon highlights
- Responsive outer dimensions that stay inside the current display
- Native `Changes(...)` callback remains a no-op and the hook thread does not start. This version is a safe UI template only.

## Main customization points

- Palette and dimensions: `app/src/main/java/com/android/support/Menu.java`
- Header copy and settings list: `app/src/main/jni/Menu/Menu.cpp`
- Demo control list: `app/src/main/jni/Main.cpp`
- Floating icon: `app/src/main/res/drawable/ic_moracore_orb.xml`
- Character artwork: `app/src/main/res/drawable/ic_moracore_character.xml`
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
