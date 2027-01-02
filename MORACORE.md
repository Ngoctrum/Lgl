# MoraCore UI

MoraCore is a visual redesign of the public [LGLTeam Android Mod Menu](https://github.com/LGLTeam/Android-Mod-Menu).
The menu recreates the supplied landscape mock-up: avatar sidebar, status header, main feature card,
large character card, advanced settings and information cards.

Version history: 1.4.0 used the supplied character artwork; 1.5.0 added a login screen and renamed
the package from `com.android.support` to `com.mora.moramenu`.

## Key system (login)

When the menu first expands it shows `MoraLogin` (portrait hero + a key card). The user types a key and
taps **KÍCH HOẠT**; `Menu.verifyKey` checks it on a background thread and unlocks the panel only on a
valid result.

- If `KeyApiUrl()` (in `jni/Menu/Menu.cpp`) is an HTTPS URL, the key is POSTed to that server and the
  JSON reply decides. A ready-to-host reference server is in `server/` (PHP + Cloudflare Worker).
- If `KeyApiUrl()` is empty, the key is checked offline against the `DemoKeys()` list so it works before
  you set up a server. Demo keys: `MORA-CORE-2026`, `MORACORE-VIP`, `FREE-TRIAL`.
- "Ghi nhớ key" stores the key; on the next launch it is re-checked automatically (so revoked or expired
  keys are caught). "Đăng xuất" in **Cài Đặt** (native feature `-7`) clears it and returns to the key screen.

### Device limit (HWID)

The app sends the device id (`ANDROID_ID`) with every check and shows it on the key screen (tap to copy).
The server binds each key to at most `limit` devices: it registers a device on first use and refuses the
key once the limit is reached (`"Key đã đủ số thiết bị"`). Configure `limit` per key in `server/keys.json`
(0 or missing = unlimited); free a slot by removing that key from `server/devices.json`. The device-limit
logic was verified against `server/worker.js` (same algorithm as `check.php`); the offline demo keys have
no limit.

The overlay window is `FLAG_NOT_FOCUSABLE` so it never steals game input; `Menu` clears that flag only
while the key screen is shown so the field gets a keyboard, then restores it for the panel. Unlocking the
menu does not enable any game modification.

## Package name

`applicationId` and the Java package are `com.mora.moramenu`. The native JNI `FindClass` strings in
`jni/Menu/Setup.cpp` and `jni/Menu/Jni.cpp` must match this path, or `RegisterNatives` fails at load.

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
| Login layout and backdrop | `LOGIN_*` in `tools/moracore/spec.py`, `build_login_bg` in `build_assets.py` |
| Key server URL / demo keys | `KeyApiUrl()` and `DemoKeys()` in `jni/Menu/Menu.cpp`; server in `server/` |
| Package name | `applicationId`/`namespace` in `app/build.gradle`, Java package, JNI `FindClass` strings |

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
- Login remembers the account only when "Ghi nhớ đăng nhập" is on; otherwise it asks again next open.

## Credits and licenses

- Base project: LGL Android Mod Menu, GNU GPL-3.0. This derivative stays under GPL-3.0.
- Icons: [Material Design Icons](https://pictogrammers.com/library/mdi/) (`@mdi/js`), Apache-2.0.
- Lettering baked into the art: Bangers and Be Vietnam Pro (SIL Open Font License), downloaded by the
  builder.
- Large character artwork (`portrait.png`, also used for the floating icon) was supplied by the project
  owner. The sidebar chibi (`chibi.png`) was generated with AI (AI Horde, MeinaMix model). Replace either
  file in `tools/moracore/art/` to change the artwork.
