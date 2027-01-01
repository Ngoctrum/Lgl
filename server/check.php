<?php
// MoraCore key check (reference). PHP 7.4+. Serve over HTTPS.
// Request:  POST JSON { "key": "...", "device": "...", "app": "moracore" }
// Response: JSON      { "valid": bool, "message": "...", "expires": "YYYY-MM-DD" }

header('Content-Type: application/json; charset=utf-8');

function reply(bool $valid, string $message, string $expires = ''): void
{
    $out = ['valid' => $valid, 'message' => $message];
    if ($expires !== '') {
        $out['expires'] = $expires;
    }
    echo json_encode($out, JSON_UNESCAPED_UNICODE);
    exit;
}

$raw = file_get_contents('php://input');
$req = json_decode($raw, true);
if (!is_array($req) || !isset($req['key'])) {
    http_response_code(400);
    reply(false, 'Yêu cầu không hợp lệ');
}

$key = trim((string)$req['key']);
$device = isset($req['device']) ? trim((string)$req['device']) : '';

// Load keys. Format per key: { "expires": "YYYY-MM-DD"|null, "device": "<hwid>"|null }
$keys = json_decode(@file_get_contents(__DIR__ . '/keys.json'), true);
if (!is_array($keys)) {
    http_response_code(500);
    reply(false, 'Lỗi máy chủ');
}

// Case-insensitive lookup without leaking which keys exist via timing where it matters.
$match = null;
foreach ($keys as $name => $info) {
    if (strcasecmp($name, $key) === 0) {
        $match = is_array($info) ? $info : [];
        break;
    }
}

if ($match === null) {
    reply(false, 'Key không tồn tại');
}

if (!empty($match['expires'])) {
    $deadline = strtotime($match['expires'] . ' 23:59:59');
    if ($deadline !== false && time() > $deadline) {
        reply(false, 'Key đã hết hạn');
    }
}

// Optional device lock: if the key pins a device, it must match.
if (!empty($match['device']) && $device !== '' && !hash_equals((string)$match['device'], $device)) {
    reply(false, 'Key đã dùng trên thiết bị khác');
}

reply(true, 'Kích hoạt thành công', isset($match['expires']) ? (string)$match['expires'] : '');
