# MoraCore UI

MoraCore is a visual redesign of the public [LGLTeam Android Mod Menu](https://github.com/LGLTeam/Android-Mod-Menu).
The menu recreates the supplied landscape mock-up: avatar sidebar, status header, main feature card,
large character card, advanced settings and information cards. Version 1.4.0 uses the supplied
character artwork in the large card and for the floating icon.

![MoraCore preview](Docs/MoraCore-preview.png)

## How it is built

- `MoraPanel.java` builds the open menu. Every position comes from `MoraSpec` in design units on a
  1000 × 480 canvas, so the layout scales evenly on any screen.
- Static art (panels, glows, tabs, logo, avatars) is one baked background. Interactive parts (navigation,
  toggles, sliders, texts, FPS and ping) are normal Android views drawn on top.
- `Menu.java` handles the floating window. It gives the window an explicit size when the menu opens and
  fits it to the current screen, also after rotation (`Launcher.onConfigurationChanged`).
- Images are embedded in the native library (`MoraAssets.hpp`, read through the JNI method `Asset`).
  The menu uses no app resources, so it still works when the dex and `.so` are injected into a game.

### v1.3.0 layout fix

The v1.2.0 window used `WRAP_CONTENT`. Android first measures such windows at about 320 dp, and the old
`RelativeLayout` root shrank the menu to that width without reporting it, so columns and text collapsed on
phones. The window now has an explicit size and the root is a `FrameLayout`.

## Customizing

| What | Where |
| --- | --- |
| Feature list (`Type_Title\|Description\|icon`) | `app/src/main/jni/Main.cpp` |
| Settings list, header title, tagline | `app/src/main/jni/Menu/Menu.cpp` |
| Layout positions and text sizes | `tools/moracore/spec.py` |
| Avatars | `tools/moracore/art/chibi.png`, `tools/moracore/art/portrait.png` |
| Ping host (TCP connect time, header chip) | `PING_HOST` in `Menu.java` |

Feature names must not contain `_`. Available icons: crown, bolt, crosshair, eyeoff, star, rocket, tune,
palette, sun, shield, version, author, status, home, settings, info, heart.

After changing `spec.py` or the art, rebuild the generated files:

```
uv run --with pillow --with cairosvg python tools/moracore/build_assets.py
```

This regenerates `app/src/main/jni/Menu/MoraAssets.hpp`, `MoraSpec.java` and `Docs/MoraCore-preview.png`.

## Behaviour

- Toggles, the opacity slider and the size slider work. The demo features are UI only: the native
  `Changes(...)` callback is a no-op and the hook thread does not start.
- FPS counts UI frames while the menu is open. Ping measures a TCP connection to `1.1.1.1:443` every
  4 seconds while the menu is open; no data is sent.
- Tap **Thoát** to minimize, hold it to close the menu.

## Credits and licenses

- Base project: LGL Android Mod Menu, GNU GPL-3.0. This derivative stays under GPL-3.0.
- Icons: [Material Design Icons](https://pictogrammers.com/library/mdi/) (`@mdi/js`), Apache-2.0.
- Lettering baked into the art: Bangers and Be Vietnam Pro (SIL Open Font License), downloaded by the
  builder.
- Large character artwork (`portrait.png`, also used for the floating icon) was supplied by the project
  owner. The sidebar chibi (`chibi.png`) was generated with AI (AI Horde, MeinaMix model). Replace either
  file in `tools/moracore/art/` to change the artwork.
