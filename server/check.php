<?php
// MoraCore key check with device limit (reference). PHP 7.4+. Serve over HTTPS.
// Request:  POST JSON { "key": "...", "device": "<hwid>", "app": "moracore" }
// Response: JSON      { "valid": bool, "message": "...", "expires": "YYYY-MM-DD" }
//
// keys.json    (config, you edit):  { "KEY": { "limit": 2, "expires": "YYYY-MM-DD"|null } }
//   limit: max devices for that key (0 or missing = unlimited).
// devices.json (state, written by this script): { "KEY": ["hwid1","hwid2"] }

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

$req = json_decode(file_get_contents('php://input'), true);
if (!is_array($req) || !isset($req['key'])) {
    http_response_code(400);
    reply(false, 'Yêu cầu không hợp lệ');
}

$key = trim((string)$req['key']);
$device = isset($req['device']) ? trim((string)$req['device']) : '';

$keys = json_decode(@file_get_contents(__DIR__ . '/keys.json'), true);
if (!is_array($keys)) {
    http_response_code(500);
    reply(false, 'Lỗi máy chủ');
}

// Find the key (case-insensitive) and its canonical name.
$name = null;
$info = null;
foreach ($keys as $k => $v) {
    if (strcasecmp($k, $key) === 0) {
        $name = $k;
        $info = is_array($v) ? $v : [];
        break;
    }
}
if ($name === null) {
    reply(false, 'Key không tồn tại');
}

if (!empty($info['expires'])) {
    $deadline = strtotime($info['expires'] . ' 23:59:59');
    if ($deadline !== false && time() > $deadline) {
        reply(false, 'Key đã hết hạn');
    }
}

$limit = isset($info['limit']) ? (int)$info['limit'] : 0; // 0 = unlimited
$expires = isset($info['expires']) ? (string)$info['expires'] : '';

if ($limit <= 0) {
    reply(true, 'Kích hoạt thành công', $expires);
}

if ($device === '') {
    reply(false, 'Thiếu mã thiết bị');
}

// Register the device under a lock so concurrent requests can't exceed the limit.
$path = __DIR__ . '/devices.json';
$fp = fopen($path, 'c+');
if ($fp === false) {
    http_response_code(500);
    reply(false, 'Lỗi máy chủ');
}
flock($fp, LOCK_EX);
$state = json_decode(stream_get_contents($fp), true);
if (!is_array($state)) {
    $state = [];
}
$list = isset($state[$name]) && is_array($state[$name]) ? $state[$name] : [];

if (in_array($device, $list, true)) {
    flock($fp, LOCK_UN);
    fclose($fp);
    reply(true, 'Kích hoạt thành công', $expires);
}

if (count($list) >= $limit) {
    flock($fp, LOCK_UN);
    fclose($fp);
    reply(false, 'Key đã đủ số thiết bị (' . $limit . ')');
}

$list[] = $device;
$state[$name] = $list;
rewind($fp);
ftruncate($fp, 0);
fwrite($fp, json_encode($state, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT));
fflush($fp);
flock($fp, LOCK_UN);
fclose($fp);

reply(true, 'Kích hoạt thành công (' . count($list) . '/' . $limit . ' thiết bị)', $expires);
