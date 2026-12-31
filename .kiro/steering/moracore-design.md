# MoraCore design baseline

- The user approved MoraCore UI v1.3.0 (commit 390e911, tag `v1.3.0`, backup branch `backup/v1.3.0`).
  Treat it as the baseline: keep the landscape layout, avatar art, colors and card structure unless the
  user asks to change them.
- Layout numbers live in `tools/moracore/spec.py`. Rebuild generated files with
  `uv run --with pillow --with cairosvg python tools/moracore/build_assets.py`.
- Keep the menu free of app resources (`R.drawable`, layouts). Images go through the native `Asset` JNI
  method so the menu still works when injected into a game.
- Never return the overlay window to `WRAP_CONTENT` while the panel is open; it squeezes the panel to
  about 320dp on phones.
- GitHub release asset uploads fail in this environment; ship APKs in `release/` and link the raw file.
