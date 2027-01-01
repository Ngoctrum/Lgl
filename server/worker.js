// MoraCore key check — Cloudflare Worker (reference). Serves HTTPS automatically.
// Request:  POST JSON { "key": "...", "device": "...", "app": "moracore" }
// Response: JSON      { "valid": bool, "message": "...", "expires": "YYYY-MM-DD" }
//
// Keys: edit the KEYS map below, or move them to a KV namespace bound as `env.KEYS`.

const KEYS = {
  "MORA-CORE-2026": { expires: "2026-12-31", device: null },
  "MORACORE-VIP": { expires: null, device: null },
  "FREE-TRIAL": { expires: "2026-01-31", device: null },
};

function reply(valid, message, expires) {
  const out = { valid, message };
  if (expires) out.expires = expires;
  return new Response(JSON.stringify(out), {
    headers: { "Content-Type": "application/json; charset=utf-8" },
  });
}

export default {
  async fetch(request) {
    if (request.method !== "POST") {
      return reply(false, "Yêu cầu không hợp lệ");
    }
    let req;
    try {
      req = await request.json();
    } catch (e) {
      return reply(false, "Yêu cầu không hợp lệ");
    }
    const key = (req.key || "").trim();
    const device = (req.device || "").trim();

    const name = Object.keys(KEYS).find((k) => k.toLowerCase() === key.toLowerCase());
    if (!name) return reply(false, "Key không tồn tại");

    const info = KEYS[name];
    if (info.expires) {
      const deadline = Date.parse(info.expires + "T23:59:59");
      if (!isNaN(deadline) && Date.now() > deadline) return reply(false, "Key đã hết hạn");
    }
    if (info.device && device && info.device !== device) {
      return reply(false, "Key đã dùng trên thiết bị khác");
    }
    return reply(true, "Kích hoạt thành công", info.expires || undefined);
  },
};
