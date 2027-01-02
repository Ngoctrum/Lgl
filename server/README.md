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

## Device limit (HWID)

Each key allows up to `limit` devices. The app sends the device's HWID (`ANDROID_ID`); the server
registers it on first use and refuses the key once the limit is reached.

`keys.json` (config you edit):

```json
{
  "MORA-CORE-2026": { "limit": 1, "expires": null },
  "MORACORE-VIP":   { "limit": 3, "expires": null }
}
```

- `limit`: max devices. `0` or missing = unlimited.
- `expires`: `YYYY-MM-DD` or `null`.

The PHP server writes registered devices to `devices.json` (created automatically, must be writable).
To free a slot, remove that key's entry from `devices.json`. The app shows each user their HWID on the
key screen (tap to copy), so they can send it to you.

## Option A — PHP (`check.php` + `keys.json`)

Upload both files to any host with PHP 7.4+ and HTTPS, and make the folder writable so `devices.json`
can be created. `keys.json` holds your keys.

## Option B — Cloudflare Worker (`worker.js`)

Create a Worker and paste `worker.js`. For the device limit, bind a KV namespace named `MORA_KV`
(Settings > Variables > KV namespace bindings). Workers are free and serve HTTPS automatically.

## Notes

- HTTPS only. The app rejects `http://`. Modern Android blocks cleartext anyway.
- The offline `DemoKeys()` fallback in the app has no device limit; the limit is enforced server-side.
- Keep your key list private. Do not commit real keys to a public repo.
- Add rate limiting at your host/CDN if you expose this publicly.
