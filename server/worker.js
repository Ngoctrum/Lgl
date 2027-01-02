// MoraCore key check with device limit — Cloudflare Worker (reference). HTTPS automatic.
// Request:  POST JSON { "key": "...", "device": "<hwid>", "app": "moracore" }
// Response: JSON      { "valid": bool, "message": "...", "expires": "YYYY-MM-DD" }
//
// Device tracking needs a KV namespace bound as MORA_KV (stores dev:<KEY> -> ["hwid", ...]).
// In the dashboard: Workers > your worker > Settings > Variables > KV namespace bindings.
// KEYS below is the config: limit (0 = unlimited) and optional expires.

const KEYS = {
  "MORA-CORE-2026": { limit: 1, expires: null },
  "MORACORE-VIP": { limit: 3, expires: null },
  "FREE-TRIAL": { limit: 1, expires: "2030-12-31" },
};

function reply(valid, message, expires) {
  const out = { valid, message };
  if (expires) out.expires = expires;
  return new Response(JSON.stringify(out), {
    headers: { "Content-Type": "application/json; charset=utf-8" },
  });
}

export default {
  async fetch(request, env) {
    if (request.method !== "POST") return reply(false, "Yêu cầu không hợp lệ");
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

    const limit = info.limit | 0;
    if (limit <= 0) return reply(true, "Kích hoạt thành công", info.expires || undefined);
    if (!device) return reply(false, "Thiếu mã thiết bị");

    // Without a KV binding we cannot track devices; fail safe.
    if (!env || !env.MORA_KV) return reply(false, "Chưa cấu hình KV cho giới hạn thiết bị");

    const kvKey = "dev:" + name;
    const list = JSON.parse((await env.MORA_KV.get(kvKey)) || "[]");
    if (list.includes(device)) {
      return reply(true, "Kích hoạt thành công", info.expires || undefined);
    }
    if (list.length >= limit) {
      return reply(false, "Key đã đủ số thiết bị (" + limit + ")");
    }
    list.push(device);
    await env.MORA_KV.put(kvKey, JSON.stringify(list));
    return reply(true, "Kích hoạt thành công (" + list.length + "/" + limit + " thiết bị)", info.expires || undefined);
  },
};
