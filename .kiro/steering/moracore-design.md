# MoraCore design baseline

- Approved versions: v1.3.0 (tag `v1.3.0`, backup branch `backup/v1.3.0`), v1.4.0 (user portrait art),
  v1.5.0 (login screen + package renamed to `com.mora.moramenu`). Treat the latest as the baseline: keep the landscape layout, avatar art, colors and card structure unless the
  user asks to change them.
- Layout numbers live in `tools/moracore/spec.py`. Rebuild generated files with
  `uv run --with pillow --with cairosvg python tools/moracore/build_assets.py`.
- Keep the menu free of app resources (`R.drawable`, layouts). Images go through the native `Asset` JNI
  method so the menu still works when injected into a game.
- Never return the overlay window to `WRAP_CONTENT` while the panel is open; it squeezes the panel to
  about 320dp on phones.
- GitHub release asset uploads fail in this environment; ship APKs in `release/` and link the raw file.
- Package is `com.mora.moramenu`. If it ever changes, update it in lockstep: Java package, `applicationId`,
  `namespace`, AndroidManifest, the JNI `FindClass` strings in `jni/Menu/{Setup,Jni}.cpp`, the
  `MoraSpec.java` package line in `build_assets.py`, and the preview harness — or the native load fails.
