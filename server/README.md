# MoraCore key server (reference)

The menu's login sends the typed key to an HTTPS endpoint and unlocks only if the server replies
that the key is valid. This folder is a small reference server you can host. It is a plain license
key check; it does not enable anything in a game.

## Protocol

The app sends `POST <KeyApiUrl>` with a JSON body:

```json
{ "key": "MORA-CORE-2026", "device": "<android id>", "app": "moracore" }
```

The server must reply with JSON:

```json
{ "valid": true,  "message": "Kích hoạt thành công", "expires": "2026-12-31" }
{ "valid": false, "message": "Key không hợp lệ" }
```

Only `valid` is required. `message` is shown to the user; `expires` (optional) is appended to the
success message. Any non-2xx status or unreachable server shows "Không kết nối được máy chủ".

## Point the app at your server

Edit `jni/Menu/Menu.cpp`, function `KeyApiUrl()`, and return your HTTPS URL:

```cpp
jstring KeyApiUrl(JNIEnv *env, jobject thiz) {
    return env->NewStringUTF(OBFUSCATE("https://your-domain.example/check.php"));
}
```

Leave it empty (`""`) to skip the server and accept the offline `DemoKeys()` list instead.

## Option A — PHP (`check.php` + `keys.json`)

Upload both files to any host with PHP 7.4+ and HTTPS. `keys.json` holds your keys. Done.

## Option B — Cloudflare Worker (`worker.js`)

Create a Worker, paste `worker.js`, and keep the keys in the `KEYS` KV namespace or inline map.
Workers are free and serve HTTPS automatically.

## Notes

- HTTPS only. The app rejects `http://`. Modern Android blocks cleartext anyway.
- `device` lets you bind a key to one device (HWID lock). The PHP sample supports it if you set
  `"device"` on a key; otherwise the key works on any device.
- Keep your key list private. Do not commit real keys to a public repo.
- Add rate limiting at your host/CDN if you expose this publicly.
