<?php
declare(strict_types=1);

/**
 * Sakinah Ta'aruf — REST API Backend untuk cPanel (PHP 8.1+ & MariaDB/MySQL)
 *
 * Seluruh aturan bisnis dan keamanan (autentikasi Bearer, proteksi plan_tier &
 * is_verified, pemblokiran dua arah, kecocokan timbal-balik, kuota pilihan &
 * pesan, catatan pribadi milik sendiri, serta Midtrans Snap & Webhook SHA-512)
 * ditegakkan penuh di sisi server.
 */

// -----------------------------------------------------------------------------
// 1. HEADER CORS & UTILITAS RESPON JSON
// -----------------------------------------------------------------------------

header('Content-Type: application/json; charset=utf-8');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Headers: Authorization, X-Auth-Token, Content-Type, Accept');
header('Access-Control-Allow-Methods: GET, POST, OPTIONS');

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'OPTIONS') {
    http_response_code(200);
    echo json_encode(['ok' => true]);
    exit;
}

const PLAN_PRICES = [
    'member_50'  => ['amount' => 50000,  'label' => 'Paket Member 50 Rb Sakinah'],
    'member_100' => ['amount' => 100000, 'label' => 'Paket Member 100 Rb Sakinah'],
    'member'     => ['amount' => 200000, 'label' => 'Paket Member 200 Rb Sakinah'],
    'vip'        => ['amount' => 500000, 'label' => 'Paket Member VIP 500 Rb Sakinah'],
];

const TIER_RANK = [
    'free'       => 0,
    'member_50'  => 1,
    'member_100' => 2,
    'member'     => 3,
    'vip'        => 4,
];

const PLAN_CHAT_LIMITS = [
    'free'       => ['max_partners' => 3,    'max_messages' => 3],
    'member_50'  => ['max_partners' => 10,   'max_messages' => 10],
    'member_100' => ['max_partners' => 20,   'max_messages' => 20],
    'member'     => ['max_partners' => 30,   'max_messages' => 30],
    'vip'        => ['max_partners' => null, 'max_messages' => null],
];

const PLAN_LIKE_LIMITS = [
    'free'       => 2,
    'member_50'  => 5,
    'member_100' => 10,
    'member'     => 20,
    'vip'        => null,
];

const WA_SHARE_TARGET_GROUPS = 5;
const WA_SHARE_BONUS_LIKES = 2;

const ALLOWED_STAGES = [
    'Perkenalan',
    'Tukar CV',
    'Musyawarah Keluarga',
    'Nadzor',
    'Khitbah',
    'Siap Akad',
];

function respond(mixed $payload, int $status = 200): never {
    http_response_code($status);
    echo json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    exit;
}

function respondError(string $message, int $status = 400, ?string $code = null): never {
    $body = ['error' => $message];
    if ($code !== null) {
        $body['code'] = $code;
    }
    respond($body, $status);
}

function readJsonBody(): array {
    $raw = file_get_contents('php://input');
    if ($raw === false || trim($raw) === '') {
        return [];
    }
    $decoded = json_decode($raw, true);
    return is_array($decoded) ? $decoded : [];
}

function generateUuidV4(): string {
    $bytes = random_bytes(16);
    $bytes[6] = chr((ord($bytes[6]) & 0x0f) | 0x40);
    $bytes[8] = chr((ord($bytes[8]) & 0x3f) | 0x80);
    return vsprintf('%s%s-%s-%s-%s-%s%s%s', str_split(bin2hex($bytes), 4));
}

function toIsoUtc(?string $mysqlDatetime): string {
    if ($mysqlDatetime === null || trim($mysqlDatetime) === '') {
        return '';
    }
    $trimmed = trim($mysqlDatetime);
    if (str_contains($trimmed, 'T') && (str_ends_with($trimmed, 'Z') || str_contains($trimmed, '+'))) {
        return $trimmed;
    }
    return str_replace(' ', 'T', $trimmed) . 'Z';
}

function decodeJsonObject(?string $raw): object {
    if ($raw === null || trim($raw) === '') {
        return new stdClass();
    }
    $decoded = json_decode($raw, true);
    if (!is_array($decoded) || $decoded === []) {
        return new stdClass();
    }
    return (object) $decoded;
}

function decodeJsonStringList(?string $raw): array {
    if ($raw === null || trim($raw) === '') {
        return [];
    }
    $decoded = json_decode($raw, true);
    if (!is_array($decoded)) {
        return [];
    }
    $result = [];
    foreach ($decoded as $item) {
        if (is_string($item) && trim($item) !== '') {
            $result[] = trim($item);
        }
    }
    return array_values($result);
}

function encodeJsonObjectInput(mixed $input, array $allowedKeys): string {
    $clean = [];
    if (is_array($input)) {
        foreach ($allowedKeys as $key) {
            if (array_key_exists($key, $input) && is_scalar($input[$key])) {
                $clean[$key] = trim((string) $input[$key]);
            } else {
                $clean[$key] = '';
            }
        }
    }
    return json_encode($clean === [] ? new stdClass() : $clean, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES) ?: '{}';
}

function encodeStringListInput(mixed $input): string {
    $clean = [];
    if (is_array($input)) {
        foreach ($input as $item) {
            if (is_scalar($item)) {
                $val = trim((string) $item);
                if ($val !== '') {
                    $clean[] = mb_substr($val, 0, 80);
                }
            }
        }
    }
    $clean = array_values(array_unique(array_slice($clean, 0, 30)));
    return json_encode($clean, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES) ?: '[]';
}

function sanitizePhotoInput(mixed $raw): string {
    if (!is_string($raw)) {
        return '';
    }
    $val = trim($raw);
    if ($val === '') {
        return '';
    }
    if (strlen($val) > 600000) {
        respondError('Ukuran foto terlalu besar. Mohon pilih foto lain yang lebih ringan.', 400);
    }
    if (preg_match('/^data:image\/(jpeg|jpg|png|webp);base64,[A-Za-z0-9+\/=]+$/', $val)) {
        return $val;
    }
    if (preg_match('/^https?:\/\/\S+$/i', $val) && strlen($val) <= 1024) {
        return $val;
    }
    respondError('Format foto profil tidak didukung.', 400);
}

function sanitizeWhatsappNumber(mixed $raw): string {
    if (!is_scalar($raw)) {
        return '';
    }
    $cleaned = preg_replace('/[^0-9+]/', '', trim((string) $raw)) ?? '';
    if ($cleaned === '') {
        return '';
    }
    return substr($cleaned, 0, 24);
}

/**
 * $includeWaliSecret = true hanya untuk pemilik profil sendiri atau Super Admin.
 * Pada kasus itu foto asli & kontak wali ikut dikirim. Untuk pengguna lain foto
 * disembunyikan (siluet) sampai pemilik foto menyetujui permintaan melihat foto
 * (lihat attachPhotoAccess()).
 */
function formatProfileRow(array $row, bool $includeWaliSecret = false): array {
    $rawPhoto = trim((string) ($row['photo_url'] ?? ''));
    $rawWaliWa = trim((string) ($row['wali_whatsapp'] ?? ''));
    $rawWaliName = trim((string) ($row['wali_name'] ?? ''));
    return [
        'id'                         => (string) $row['id'],
        'name'                       => $includeWaliSecret ? (string) $row['name'] : maskPersonName((string) $row['name']),
        'role'                       => (string) ($row['role'] ?? 'user'),
        'gender'                     => (string) $row['gender'],
        'age'                        => (int) $row['age'],
        'city'                       => (string) $row['city'],
        'job'                        => (string) ($row['job'] ?? ''),
        'bio'                        => (string) ($row['bio'] ?? ''),
        'interests'                  => decodeJsonStringList($row['interests'] ?? null),
        'ciri_karakter'              => decodeJsonObject($row['ciri_karakter'] ?? null),
        'quran_detail'               => decodeJsonObject($row['quran_detail'] ?? null),
        'biodata'                    => decodeJsonObject($row['biodata'] ?? null),
        'qa_agama'                   => decodeJsonObject($row['qa_agama'] ?? null),
        'qa_nikah'                   => decodeJsonObject($row['qa_nikah'] ?? null),
        'last_active_at'             => toIsoUtc($row['last_active_at'] ?? null),
        'is_verified'                => ((int) ($row['is_verified'] ?? 0)) === 1,
        'is_active'                  => ((int) ($row['is_active'] ?? 1)) === 1,
        'hide_full_name_until_match' => ((int) ($row['hide_full_name_until_match'] ?? 0)) === 1,
        'plan_tier'                  => (string) ($row['plan_tier'] ?? 'free'),
        'bonus_like_quota'           => (int) ($row['bonus_like_quota'] ?? 0),
        'wa_share_progress'          => (int) ($row['wa_share_progress'] ?? 0),
        'chat_warning_count'         => (int) ($row['chat_warning_count'] ?? 0),
        'is_chat_blocked'            => ((int) ($row['is_chat_blocked'] ?? 0)) === 1,
        'chat_blocked_reason'        => (string) ($row['chat_blocked_reason'] ?? ''),
        'photo_url'                  => $includeWaliSecret ? $rawPhoto : '',
        'has_photo'                  => $rawPhoto !== '',
        'photo_access'               => $includeWaliSecret ? 'granted' : 'none',
        'has_wali_contact'           => $rawWaliWa !== '',
        'wali_name'                  => $includeWaliSecret ? $rawWaliName : '',
        'wali_whatsapp'              => $includeWaliSecret ? $rawWaliWa : '',
        'created_at'                 => toIsoUtc($row['created_at'] ?? null),
    ];
}

/**
 * Mengisi status izin foto (photo_access) & membuka foto asli hanya untuk profil
 * yang pemiliknya sudah menyetujui permintaan $viewerId.
 * Nilai photo_access: granted | pending | declined | none | unavailable
 *
 * @param array<int, array> $profiles hasil formatProfileRow() tanpa rahasia
 */
function attachPhotoAccess(PDO $pdo, array $profiles, string $viewerId): array {
    $ids = [];
    foreach ($profiles as $pr) {
        if (isset($pr['id']) && (string) $pr['id'] !== $viewerId) {
            $ids[] = (string) $pr['id'];
        }
    }
    if ($ids === []) {
        return $profiles;
    }
    $ids = array_values(array_unique($ids));
    $in = implode(',', array_fill(0, count($ids), '?'));
    $stmt = $pdo->prepare(
        "SELECT r.owner_id, r.status, p.name, p.photo_url
         FROM photo_access_requests r
         INNER JOIN profiles p ON p.id = r.owner_id
         WHERE r.requester_id = ? AND r.owner_id IN ($in)"
    );
    $stmt->execute(array_merge([$viewerId], $ids));
    $byOwner = [];
    foreach ($stmt->fetchAll() as $row) {
        $byOwner[(string) $row['owner_id']] = $row;
    }
    foreach ($profiles as $i => $pr) {
        $pid = (string) ($pr['id'] ?? '');
        if ($pid === '' || $pid === $viewerId) {
            continue;
        }
        $status = $byOwner[$pid]['status'] ?? null;
        if ($status === 'approved') {
            $profiles[$i]['photo_access'] = 'granted';
            $profiles[$i]['name'] = (string) ($byOwner[$pid]['name'] ?? $profiles[$i]['name']);
            $profiles[$i]['photo_url'] = (string) ($byOwner[$pid]['photo_url'] ?? '');
        } elseif ($status === 'pending') {
            $profiles[$i]['photo_access'] = 'pending';
        } elseif ($status === 'declined') {
            $profiles[$i]['photo_access'] = 'declined';
        } else {
            $profiles[$i]['photo_access'] = 'none';
        }
    }
    return $profiles;
}

function maskPersonName(string $name): string {
    $trimmed = trim($name);
    if ($trimmed === '') {
        return 'Sakinah';
    }
    if (preg_match('/^Sakinah\s+([A-Z]\.)+$/u', $trimmed) === 1) {
        return $trimmed;
    }
    $parts = preg_split('/\s+/u', $trimmed) ?: [];
    $initials = [];
    foreach ($parts as $part) {
        if ($part !== '' && preg_match('/\p{L}/u', $part, $m) === 1) {
            $initials[] = mb_strtoupper($m[0]) . '.';
            if (count($initials) >= 4) {
                break;
            }
        }
    }
    return $initials === [] ? 'Sakinah' : ('Sakinah ' . implode('', $initials));
}

function resolveVisibleActorName(PDO $pdo, string $actorId, string $recipientId): string {
    $stmt = $pdo->prepare(
        "SELECT p.name,
                EXISTS(
                    SELECT 1 FROM photo_access_requests r
                    WHERE r.requester_id = ? AND r.owner_id = p.id AND r.status = 'approved'
                ) AS is_granted
         FROM profiles p
         WHERE p.id = ?
         LIMIT 1"
    );
    $stmt->execute([$recipientId, $actorId]);
    $row = $stmt->fetch();
    if (!$row) {
        return 'Peserta Sakinah';
    }
    return ((int) $row['is_granted']) === 1
        ? (string) $row['name']
        : maskPersonName((string) $row['name']);
}

function createActivityNotification(
    PDO $pdo,
    string $recipientId,
    ?string $actorId,
    string $eventType,
    string $title,
    string $body,
    int $dedupeMinutes = 0
): void {
    if ($recipientId === '' || ($actorId !== null && $recipientId === $actorId)) {
        return;
    }
    try {
        if ($dedupeMinutes > 0 && $actorId !== null) {
            $chk = $pdo->prepare(
                'SELECT 1 FROM activity_notifications
                 WHERE recipient_id = ? AND actor_id = ? AND event_type = ?
                   AND created_at >= DATE_SUB(UTC_TIMESTAMP(), INTERVAL ? MINUTE)
                 LIMIT 1'
            );
            $chk->execute([$recipientId, $actorId, $eventType, $dedupeMinutes]);
            if ($chk->fetchColumn()) {
                return;
            }
        }
        $ins = $pdo->prepare(
            'INSERT INTO activity_notifications
                (id, recipient_id, actor_id, event_type, title, body, is_read, created_at)
             VALUES (?, ?, ?, ?, ?, ?, 0, UTC_TIMESTAMP())'
        );
        $ins->execute([
            generateUuidV4(),
            $recipientId,
            $actorId,
            $eventType,
            mb_substr($title, 0, 160),
            mb_substr($body, 0, 1000),
        ]);
    } catch (Throwable $e) {
        // Jangan gagalkan aksi utama bila pencatatan notifikasi bermasalah
    }
}

function formatMessageRow(array $row): array {
    return [
        'id'          => (string) $row['id'],
        'sender_id'   => (string) $row['sender_id'],
        'receiver_id' => (string) $row['receiver_id'],
        'content'     => (string) $row['content'],
        'created_at'  => toIsoUtc($row['created_at'] ?? null),
    ];
}

function formatPrivateNoteRow(array $row): array {
    return [
        'id'             => (string) $row['id'],
        'owner_id'       => (string) $row['owner_id'],
        'target_user_id' => (string) $row['target_user_id'],
        'stage'          => (string) $row['stage'],
        'note'           => (string) ($row['note'] ?? ''),
        'updated_at'     => toIsoUtc($row['updated_at'] ?? null),
    ];
}

function formatPaymentOrderRow(array $row): array {
    return [
        'id'                => (string) $row['id'],
        'order_id'          => (string) $row['order_id'],
        'user_id'           => (string) $row['user_id'],
        'target_tier'       => (string) $row['target_tier'],
        'amount'            => (int) $row['amount'],
        'status'            => (string) $row['status'],
        'payment_type'      => $row['payment_type'] !== null ? (string) $row['payment_type'] : null,
        'snap_token'        => $row['snap_token'] !== null ? (string) $row['snap_token'] : null,
        'snap_redirect_url' => $row['snap_redirect_url'] !== null ? (string) $row['snap_redirect_url'] : null,
        'created_at'        => toIsoUtc($row['created_at'] ?? null),
    ];
}

// -----------------------------------------------------------------------------
// 2. MUAT KONFIGURASI PRIVAT & KONEKSI PDO MARIADB/MYSQL
// -----------------------------------------------------------------------------

function loadConfig(): array {
    $candidates = [];
    $home = dirname(__DIR__, 2); // Jika di /home/<user>/public_html/sakinah-api -> /home/<user>
    $candidates[] = $home . '/sakinah_config.php';
    $candidates[] = dirname(__DIR__) . '/sakinah_config.php';
    if (isset($_SERVER['HOME']) && is_string($_SERVER['HOME'])) {
        $candidates[] = rtrim($_SERVER['HOME'], '/') . '/sakinah_config.php';
    }

    foreach (array_unique($candidates) as $path) {
        if (is_file($path) && is_readable($path)) {
            $cfg = require $path;
            if (is_array($cfg)) {
                return $cfg;
            }
        }
    }

    respondError('Konfigurasi server Sakinah belum ditemukan.', 500);
}

function connectDb(array $config): PDO {
    $host = trim((string) ($config['db_host'] ?? '127.0.0.1'));
    $port = (int) ($config['db_port'] ?? 3306);
    $name = (string) ($config['db_name'] ?? '');
    $user = (string) ($config['db_user'] ?? '');
    $pass = (string) ($config['db_pass'] ?? '');
    $customSocket = trim((string) ($config['db_socket'] ?? ''));

    $options = [
        PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        PDO::ATTR_EMULATE_PREPARES   => false,
        PDO::ATTR_TIMEOUT            => 8,
    ];

    $dsns = [];
    if ($customSocket !== '') {
        $dsns[] = sprintf('mysql:unix_socket=%s;dbname=%s;charset=utf8mb4', $customSocket, $name);
    }
    if ($host !== '') {
        $dsns[] = sprintf('mysql:host=%s;port=%d;dbname=%s;charset=utf8mb4', $host, $port, $name);
    }

    // Fallback otomatis untuk hosting cPanel/CloudLinux/LiteSpeed bila TCP 127.0.0.1 atau default socket gagal (errno 2002)
    $socketCandidates = [
        (string) ini_get('pdo_mysql.default_socket'),
        (string) ini_get('mysqli.default_socket'),
        '/var/lib/mysql/mysql.sock',
        '/tmp/mysql.sock',
        '/run/mysqld/mysqld.sock',
        '/var/run/mysqld/mysqld.sock',
    ];
    foreach (array_unique(array_filter($socketCandidates)) as $sock) {
        if (@file_exists($sock)) {
            $dsns[] = sprintf('mysql:unix_socket=%s;dbname=%s;charset=utf8mb4', $sock, $name);
        }
    }
    if ($host !== 'localhost') {
        $dsns[] = sprintf('mysql:host=localhost;dbname=%s;charset=utf8mb4', $name);
    }
    if ($host !== '127.0.0.1') {
        $dsns[] = sprintf('mysql:host=127.0.0.1;port=%d;dbname=%s;charset=utf8mb4', $port, $name);
    }

    $lastException = null;
    foreach (array_unique($dsns) as $dsn) {
        try {
            $pdo = new PDO($dsn, $user, $pass, $options);
            $pdo->exec("SET time_zone = '+00:00'");
            return $pdo;
        } catch (PDOException $e) {
            $lastException = $e;
            $errno = (int) ($e->errorInfo[1] ?? 0);
            // Hanya lanjut fallback jika error koneksi jaringan/socket (2002/2003/2005/2006)
            if (!in_array($errno, [2002, 2003, 2005, 2006], true)) {
                throw $e;
            }
        }
    }

    throw $lastException ?? new PDOException('Tidak dapat terhubung ke database.');
}

// -----------------------------------------------------------------------------
// 2B. AUTO-MIGRASI SKEMA DATABASE (IDEMPOTEN & BERBASIS VERSI)
// -----------------------------------------------------------------------------

const SCHEMA_VERSION = '2026_12_30_007_mysql8_compat_migrations';

function detectProfilesTableCollation(PDO $pdo): string {
    try {
        $val = $pdo->query(
            "SELECT TABLE_COLLATION FROM INFORMATION_SCHEMA.TABLES
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'profiles'
             LIMIT 1"
        )->fetchColumn();
        if (is_string($val) && preg_match('/^[a-zA-Z0-9_]+$/', $val) === 1) {
            return $val;
        }
    } catch (Throwable $e) {
        // Fallback ke utf8mb4_unicode_ci
    }
    return 'utf8mb4_unicode_ci';
}

function getSchemaMigrations(string $collation = 'utf8mb4_unicode_ci'): array {
    $charset = explode('_', $collation)[0] ?: 'utf8mb4';
    return [
        '2026_12_23_001_super_admin' => [
            "ALTER TABLE profiles ADD COLUMN role ENUM('user', 'super_admin') NOT NULL DEFAULT 'user'",
        ],
        '2026_12_23_002_chat_tiers_moderation' => [
            "ALTER TABLE profiles MODIFY COLUMN plan_tier ENUM('free', 'member_50', 'member_100', 'member', 'vip') NOT NULL DEFAULT 'free'",
            "ALTER TABLE profiles ADD COLUMN chat_warning_count TINYINT UNSIGNED NOT NULL DEFAULT 0",
            "ALTER TABLE profiles ADD COLUMN is_chat_blocked TINYINT(1) NOT NULL DEFAULT 0",
            "ALTER TABLE profiles ADD COLUMN chat_blocked_reason VARCHAR(255) NOT NULL DEFAULT ''",
            "ALTER TABLE payment_orders MODIFY COLUMN target_tier ENUM('member_50', 'member_100', 'member', 'vip') NOT NULL",
        ],
        '2026_12_23_003_photo_wali_nadzor' => [
            "ALTER TABLE profiles ADD COLUMN photo_url MEDIUMTEXT NULL",
            "ALTER TABLE profiles ADD COLUMN wali_name VARCHAR(100) NOT NULL DEFAULT ''",
            "ALTER TABLE profiles ADD COLUMN wali_whatsapp VARCHAR(30) NOT NULL DEFAULT ''",
            "CREATE TABLE IF NOT EXISTS nadzor_requests (
                id CHAR(36) NOT NULL,
                ikhwan_id CHAR(36) NOT NULL,
                akhwat_id CHAR(36) NOT NULL,
                wali_requested TINYINT(1) NOT NULL DEFAULT 0,
                nadzor_day VARCHAR(20) NOT NULL DEFAULT '',
                nadzor_date TINYINT UNSIGNED NOT NULL DEFAULT 0,
                nadzor_month VARCHAR(20) NOT NULL DEFAULT '',
                nadzor_year SMALLINT UNSIGNED NOT NULL DEFAULT 2026,
                nadzor_time VARCHAR(20) NOT NULL DEFAULT '',
                notes TEXT NOT NULL,
                created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                PRIMARY KEY (id),
                UNIQUE KEY uq_nadzor_pair (ikhwan_id, akhwat_id),
                KEY idx_nadzor_ikhwan (ikhwan_id),
                KEY idx_nadzor_akhwat (akhwat_id),
                CONSTRAINT fk_nadzor_ikhwan
                    FOREIGN KEY (ikhwan_id) REFERENCES profiles (id) ON DELETE CASCADE,
                CONSTRAINT fk_nadzor_akhwat
                    FOREIGN KEY (akhwat_id) REFERENCES profiles (id) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET={$charset} COLLATE={$collation}",
        ],
        '2026_12_24_004_photo_access_requests' => [
            "CREATE TABLE IF NOT EXISTS photo_access_requests (
                id CHAR(36) NOT NULL,
                requester_id CHAR(36) NOT NULL,
                owner_id CHAR(36) NOT NULL,
                status ENUM('pending', 'approved', 'declined') NOT NULL DEFAULT 'pending',
                created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                PRIMARY KEY (id),
                UNIQUE KEY uq_photo_access_pair (requester_id, owner_id),
                KEY idx_photo_access_owner (owner_id, status),
                CONSTRAINT fk_photo_access_requester
                    FOREIGN KEY (requester_id) REFERENCES profiles (id) ON DELETE CASCADE,
                CONSTRAINT fk_photo_access_owner
                    FOREIGN KEY (owner_id) REFERENCES profiles (id) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET={$charset} COLLATE={$collation}",
        ],
        '2026_12_24_005_like_quotas_wa_share_bonus' => [
            "ALTER TABLE profiles ADD COLUMN bonus_like_quota INT UNSIGNED NOT NULL DEFAULT 0",
            "ALTER TABLE profiles ADD COLUMN wa_share_progress TINYINT UNSIGNED NOT NULL DEFAULT 0",
        ],
        '2026_12_25_006_activity_notifications' => [
            "CREATE TABLE IF NOT EXISTS activity_notifications (
                id CHAR(36) NOT NULL,
                recipient_id CHAR(36) NOT NULL,
                actor_id CHAR(36) NULL,
                event_type VARCHAR(40) NOT NULL,
                title VARCHAR(160) NOT NULL,
                body TEXT NOT NULL,
                is_read TINYINT(1) NOT NULL DEFAULT 0,
                created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                PRIMARY KEY (id),
                KEY idx_notif_recipient_time (recipient_id, is_read, created_at),
                KEY idx_notif_dedupe (recipient_id, actor_id, event_type, created_at),
                CONSTRAINT fk_notif_recipient
                    FOREIGN KEY (recipient_id) REFERENCES profiles (id) ON DELETE CASCADE,
                CONSTRAINT fk_notif_actor
                    FOREIGN KEY (actor_id) REFERENCES profiles (id) ON DELETE SET NULL
            ) ENGINE=InnoDB DEFAULT CHARSET={$charset} COLLATE={$collation}",
        ],
        '2026_12_30_007_mysql8_compat_migrations' => [
            "ALTER TABLE profiles ADD COLUMN bonus_like_quota INT UNSIGNED NOT NULL DEFAULT 0",
            "ALTER TABLE profiles ADD COLUMN wa_share_progress TINYINT UNSIGNED NOT NULL DEFAULT 0",
        ],
    ];
}

function stripForeignKeyClauses(string $sql): string {
    return preg_replace('/,\s*CONSTRAINT\s+[a-zA-Z0-9_]+\s+FOREIGN\s+KEY\s*\([^)]+\)\s+REFERENCES\s+[^,)]+\([^)]+\)(?:\s+ON\s+(?:DELETE|UPDATE)\s+(?:CASCADE|SET NULL|RESTRICT|NO ACTION))*/i', '', $sql) ?? $sql;
}

function ensureSchemaMigrations(PDO $pdo, array $config): void {
    $dbName = preg_replace('/[^a-zA-Z0-9_]/', '_', (string) ($config['db_name'] ?? 'sakinah')) ?? 'sakinah';
    $markerFile = rtrim(sys_get_temp_dir(), '/\\') . '/sakinah_schema_' . $dbName . '.ver';

    if (is_file($markerFile) && is_readable($markerFile)) {
        $cached = trim((string) @file_get_contents($markerFile));
        if ($cached === SCHEMA_VERSION) {
            return;
        }
    }

    $collation = detectProfilesTableCollation($pdo);
    $charset = explode('_', $collation)[0] ?: 'utf8mb4';

    $pdo->exec("
        CREATE TABLE IF NOT EXISTS schema_migrations (
            version VARCHAR(100) NOT NULL,
            applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
            PRIMARY KEY (version)
        ) ENGINE=InnoDB DEFAULT CHARSET={$charset} COLLATE={$collation}
    ");

    $applied = [];
    $rows = $pdo->query('SELECT version FROM schema_migrations')->fetchAll(PDO::FETCH_COLUMN);
    if (is_array($rows)) {
        foreach ($rows as $v) {
            $applied[(string) $v] = true;
        }
    }

    $insertStmt = $pdo->prepare('INSERT IGNORE INTO schema_migrations (version, applied_at) VALUES (?, UTC_TIMESTAMP())');
    foreach (getSchemaMigrations($collation) as $version => $statements) {
        if (isset($applied[$version])) {
            continue;
        }
        foreach ($statements as $sql) {
            try {
                $pdo->exec($sql);
            } catch (PDOException $e) {
                $errCode = (int) ($e->errorInfo[1] ?? 0);
                // 1060 = Duplicate column, 1050 = Table exists, 1061 = Duplicate key
                if (in_array($errCode, [1050, 1060, 1061], true)) {
                    continue;
                }
                // Jika FK gagal karena perbedaan engine/kolasi/indeks di hosting lama (1005/1215/1824/3780/3823), ulangi tanpa FK
                if (in_array($errCode, [1005, 1215, 1824, 3780, 3823], true) && stripos($sql, 'CREATE TABLE') !== false) {
                    $fallbackSql = stripForeignKeyClauses($sql);
                    $pdo->exec($fallbackSql);
                    continue;
                }
                throw $e;
            }
        }
        $insertStmt->execute([$version]);
    }

    @file_put_contents($markerFile, SCHEMA_VERSION);
}

// -----------------------------------------------------------------------------
// 3. PEMBANTU AUTENTIKASI & ATURAN DOMAIN
// -----------------------------------------------------------------------------

function extractAuthToken(): ?string {
    $header = $_SERVER['HTTP_X_AUTH_TOKEN'] ?? '';
    if (is_string($header) && trim($header) !== '') {
        return trim($header);
    }

    $auth = $_SERVER['HTTP_AUTHORIZATION'] ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION'] ?? '';
    if ($auth === '' && function_exists('getallheaders')) {
        foreach (getallheaders() as $k => $v) {
            if (strtolower((string) $k) === 'authorization') {
                $auth = (string) $v;
                break;
            }
            if (strtolower((string) $k) === 'x-auth-token' && trim((string) $v) !== '') {
                return trim((string) $v);
            }
        }
    }

    if (is_string($auth) && preg_match('/^Bearer\s+(.+)$/i', trim($auth), $m)) {
        return trim($m[1]);
    }
    return null;
}

function createSession(PDO $pdo, string $userId, int $ttlDays): string {
    $token = bin2hex(random_bytes(32));
    $hash = hash('sha256', $token);
    $expiresAt = gmdate('Y-m-d H:i:s', time() + max(1, $ttlDays) * 86400);

    $stmt = $pdo->prepare('INSERT INTO sessions (token_hash, user_id, expires_at, created_at) VALUES (?, ?, ?, UTC_TIMESTAMP())');
    $stmt->execute([$hash, $userId, $expiresAt]);

    // Bersihkan sesi kedaluwarsa milik user ini secara ringan
    $cleanup = $pdo->prepare('DELETE FROM sessions WHERE user_id = ? AND expires_at < UTC_TIMESTAMP()');
    $cleanup->execute([$userId]);

    return $token;
}

function requireAuthUser(PDO $pdo): array {
    $token = extractAuthToken();
    if ($token === null || $token === '') {
        respondError('Sesi masuk tidak ditemukan. Silakan masuk kembali.', 401, 'UNAUTHORIZED');
    }

    $hash = hash('sha256', $token);
    $stmt = $pdo->prepare(
        'SELECT u.id, u.email, s.token_hash
         FROM sessions s
         INNER JOIN users u ON u.id = s.user_id
         WHERE s.token_hash = ? AND s.expires_at > UTC_TIMESTAMP()
         LIMIT 1'
    );
    $stmt->execute([$hash]);
    $row = $stmt->fetch();

    if (!$row) {
        respondError('Sesi masuk telah berakhir. Silakan masuk kembali.', 401, 'UNAUTHORIZED');
    }
    return $row;
}

function fetchProfileById(PDO $pdo, string $userId, bool $includeWaliSecret = false): ?array {
    $stmt = $pdo->prepare('SELECT * FROM profiles WHERE id = ? LIMIT 1');
    $stmt->execute([$userId]);
    $row = $stmt->fetch();
    return $row ? formatProfileRow($row, $includeWaliSecret) : null;
}

function requireSuperAdmin(PDO $pdo, string $userId): array {
    $profile = fetchProfileById($pdo, $userId);
    if (!$profile || ($profile['role'] ?? 'user') !== 'super_admin') {
        respondError('Akses ditolak: hanya akun Super Admin yang diizinkan.', 403, 'FORBIDDEN');
    }
    return $profile;
}

function isBlockedBetween(PDO $pdo, string $userA, string $userB): bool {
    $stmt = $pdo->prepare(
        'SELECT 1 FROM blocks
         WHERE (blocker_id = ? AND blocked_id = ?)
            OR (blocker_id = ? AND blocked_id = ?)
         LIMIT 1'
    );
    $stmt->execute([$userA, $userB, $userB, $userA]);
    return (bool) $stmt->fetchColumn();
}

function isMutualMatch(PDO $pdo, string $userA, string $userB): bool {
    if (isBlockedBetween($pdo, $userA, $userB)) {
        return false;
    }
    $stmt = $pdo->prepare(
        'SELECT (
            EXISTS(SELECT 1 FROM likes WHERE from_user_id = ? AND to_user_id = ?)
            AND
            EXISTS(SELECT 1 FROM likes WHERE from_user_id = ? AND to_user_id = ?)
        ) AS is_mutual'
    );
    $stmt->execute([$userA, $userB, $userB, $userA]);
    return ((int) $stmt->fetchColumn()) === 1;
}

/**
 * Peserta dapat memulai obrolan pada setiap pilihan yang disukainya,
 * atau membalas pesan dari peserta lain yang telah mengirim pesan lebih dulu.
 */
function canChatWithPartner(PDO $pdo, string $senderId, string $partnerId): bool {
    if (isBlockedBetween($pdo, $senderId, $partnerId)) {
        return false;
    }
    $stmt = $pdo->prepare(
        'SELECT (
            EXISTS(SELECT 1 FROM likes WHERE from_user_id = ? AND to_user_id = ?)
            OR
            EXISTS(SELECT 1 FROM messages WHERE sender_id = ? AND receiver_id = ?)
        ) AS can_chat'
    );
    $stmt->execute([$senderId, $partnerId, $partnerId, $senderId]);
    return ((int) $stmt->fetchColumn()) === 1;
}

/**
 * Mendeteksi pengiriman nomor telepon atau WhatsApp baik dalam bentuk angka,
 * huruf/kata (Indonesia & Inggris), campuran angka+huruf, kata tanpa spasi, maupun tautan WA.
 */
function detectPhoneOrWaContent(string $content): bool {
    $lower = mb_strtolower(trim($content), 'UTF-8');
    if ($lower === '') {
        return false;
    }

    // 1. Tautan langsung WhatsApp / telepon
    if (preg_match('/(wa\.me\/|api\.whatsapp\.com|whatsapp\.com\/|chat\.whatsapp\.com|tel:\s*\+?\d)/iu', $lower)) {
        return true;
    }

    // Normalisasi tanda petik di dalam kata (mis. "wa'alaikumsalam" -> "waalaikumsalam") agar tidak memicu kata kunci "wa"
    $normalizedForKeywords = preg_replace('/(?<=[a-z])[\'’`ʼ](?=[a-z])/iu', '', $lower) ?? $lower;
    $hasContactKeyword = (bool) preg_match(
        '/\b(wa|w\.a|whatsapp|whatsap|wasap|watsap|whtsapp|telp|telfon|telepon|tlp|tlpn|hp|hape|nomor|nomer|no\s*hp|no\s*wa|kontak|hubungi|japri|call|chat\s*pribadi)\b/iu',
        $normalizedForKeywords
    ) || preg_match('/\bw\s+a\b/iu', $normalizedForKeywords);

    $wordToDigit = [
        'nol' => '0', 'kosong' => '0', 'zero' => '0',
        'satu' => '1', 'siji' => '1', 'one' => '1', 'saatu' => '1',
        'dua' => '2', 'loro' => '2', 'two' => '2', 'duaa' => '2',
        'tiga' => '3', 'telu' => '3', 'three' => '3', 'tga' => '3',
        'empat' => '4', 'papat' => '4', 'four' => '4', 'mpat' => '4',
        'lima' => '5', 'limo' => '5', 'five' => '5', 'lma' => '5',
        'enam' => '6', 'nem' => '6', 'six' => '6', 'nam' => '6',
        'tujuh' => '7', 'tuju' => '7', 'pitu' => '7', 'seven' => '7',
        'delapan' => '8', 'lapan' => '8', 'wolu' => '8', 'eight' => '8', 'dlapan' => '8',
        'sembilan' => '9', 'songo' => '9', 'nine' => '9', 'smbln' => '9',
        'sepuluh' => '10', 'sebelas' => '11',
        'duabelas' => '12', 'tigabelas' => '13', 'empatbelas' => '14', 'limabelas' => '15',
        'enambelas' => '16', 'tujuhbelas' => '17', 'delapanbelas' => '18', 'sembilanbelas' => '19',
        'duapuluh' => '20', 'tigapuluh' => '30', 'empatpuluh' => '40', 'limapuluh' => '50',
        'enampuluh' => '60', 'tujuhpuluh' => '70', 'delapanpuluh' => '80', 'sembilanpuluh' => '90',
    ];

    $connectors = ['dan', 'terus', 'trus', 'lalu', 'sama', 'spasi', 'strip', 'plus', 'kode', 'belas', 'puluh', 'ratus'];

    // 2. Deteksi kata angka yang digabung tanpa spasi (mis. kosongdelapansatuduatigaempatlima)
    $alphaOnly = preg_replace('/[^a-z]+/', '', $lower) ?? '';
    $concatPattern = '/kosong|sembilan|delapan|tujuh|empat|enam|lima|tiga|satu|lapan|zero|seven|eight|nine|four|five|three|two|one|dua|nol|six/i';
    if (preg_match_all('/(?:kosong|sembilan|delapan|tujuh|empat|enam|lima|tiga|satu|lapan|zero|seven|eight|nine|four|five|three|two|one|dua|nol|six){6,}/i', $alphaOnly)) {
        return true;
    }

    // 3. Tokenisasi dengan memisahkan angka, huruf, dan simbol penghubung
    $tokens = preg_split('/[\s\-\._\/\(\)\+\:\,\;\|\*\#]+/u', $lower, -1, PREG_SPLIT_NO_EMPTY) ?: [];

    $clusters = [];
    $currentCluster = '';
    $totalExtractedDigits = 0;

    foreach ($tokens as $tok) {
        $digitChunk = null;

        if (preg_match('/^\d+$/', $tok)) {
            $digitChunk = $tok;
        } elseif (isset($wordToDigit[$tok])) {
            $digitChunk = $wordToDigit[$tok];
        } elseif ($tok === 'o' && $currentCluster !== '') {
            $digitChunk = '0';
        } elseif (preg_match('/^[0-9ol]+$/i', $tok) && preg_match('/\d/', $tok)) {
            // Leet speak: o812 / 08l2
            $digitChunk = strtr($tok, ['o' => '0', 'l' => '1']);
        } elseif (preg_match('/^(?:kosong|sembilan|delapan|tujuh|empat|enam|lima|tiga|satu|lapan|dua|nol|\d)+$/i', $tok)) {
            // Campuran tanpa spasi seperti "nol812" atau "08lima"
            $converted = preg_replace_callback($concatPattern, static function ($m) use ($wordToDigit) {
                return $wordToDigit[strtolower($m[0])] ?? '';
            }, $tok);
            if (is_string($converted) && preg_match('/^\d+$/', $converted)) {
                $digitChunk = $converted;
            }
        }

        if ($digitChunk !== null) {
            $currentCluster .= $digitChunk;
            $totalExtractedDigits += strlen($digitChunk);
        } elseif (in_array($tok, $connectors, true) && $currentCluster !== '') {
            // Kata penghubung singkat di tengah rangkaian nomor tidak memutus kluster
            continue;
        } else {
            if ($currentCluster !== '') {
                $clusters[] = $currentCluster;
                $currentCluster = '';
            }
        }
    }
    if ($currentCluster !== '') {
        $clusters[] = $currentCluster;
    }

    foreach ($clusters as $cluster) {
        $len = strlen($cluster);
        if ($len >= 8) {
            return true;
        }
        if ($len >= 7 && (str_starts_with($cluster, '08') || str_starts_with($cluster, '628') || str_starts_with($cluster, '6208'))) {
            return true;
        }
        if ($hasContactKeyword && $len >= 5) {
            return true;
        }
    }

    if ($hasContactKeyword && $totalExtractedDigits >= 6) {
        return true;
    }

    return false;
}

function normalizeMidtransStatus(string $txStatus, ?string $fraudStatus = null): string {
    if ($txStatus === 'capture') {
        return $fraudStatus === 'challenge' ? 'pending' : 'capture';
    }
    $valid = ['settlement', 'pending', 'deny', 'cancel', 'expire', 'failure'];
    return in_array($txStatus, $valid, true) ? $txStatus : 'pending';
}

function curlJsonRequest(string $method, string $url, array $headers, ?array $body = null): array {
    $ch = curl_init($url);
    $opts = [
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_CUSTOMREQUEST  => $method,
        CURLOPT_HTTPHEADER     => $headers,
        CURLOPT_TIMEOUT        => 25,
    ];
    if ($body !== null) {
        $opts[CURLOPT_POSTFIELDS] = json_encode($body, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    }
    curl_setopt_array($ch, $opts);
    $respBody = curl_exec($ch);
    $httpCode = (int) curl_getinfo($ch, CURLINFO_HTTP_CODE);
    $curlErr = curl_error($ch);
    curl_close($ch);

    if ($respBody === false) {
        return ['ok' => false, 'status' => 0, 'data' => null, 'error' => $curlErr];
    }
    $decoded = json_decode($respBody, true);
    return [
        'ok'     => $httpCode >= 200 && $httpCode < 300,
        'status' => $httpCode,
        'data'   => is_array($decoded) ? $decoded : null,
        'raw'    => $respBody,
    ];
}

// -----------------------------------------------------------------------------
// 4. ROUTER UTAMA
// -----------------------------------------------------------------------------

$dbStage = 'config';
$method = strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET');
$route = trim((string) ($_GET['route'] ?? ''), '/');
if ($route === '') {
    $pathInfo = (string) ($_SERVER['PATH_INFO'] ?? '');
    $route = trim($pathInfo, '/');
}

try {
    $config = loadConfig();
    $dbStage = 'connect';
    $pdo = connectDb($config);
    $dbStage = 'migrate';
    ensureSchemaMigrations($pdo, $config);
    $dbStage = 'query';


    // ---- HEALTH CHECK ----
    if ($route === '' || $route === 'health') {
        $dbCheck = $pdo->query('SELECT COUNT(*) FROM profiles')->fetchColumn();
        respond([
            'status'         => 'ok',
            'service'        => 'sakinah-cpanel-api',
            'database'       => 'connected',
            'schema_version' => SCHEMA_VERSION,
            'profiles'       => (int) $dbCheck,
            'server_time'    => gmdate('Y-m-d\TH:i:s\Z'),
        ]);
    }

    // ---- AUTH: SIGN UP ----
    if ($route === 'auth/signup' && $method === 'POST') {
        $body = readJsonBody();
        $email = strtolower(trim((string) ($body['email'] ?? '')));
        $password = (string) ($body['password'] ?? '');
        $name = trim((string) ($body['name'] ?? ''));
        $gender = strtolower(trim((string) ($body['gender'] ?? '')));
        $age = (int) ($body['age'] ?? 0);
        $city = trim((string) ($body['city'] ?? ''));
        $photoUrl = sanitizePhotoInput($body['photo_url'] ?? '');
        $waliName = $gender === 'akhwat' ? mb_substr(trim((string) ($body['wali_name'] ?? '')), 0, 100) : '';
        $waliWhatsapp = $gender === 'akhwat' ? sanitizeWhatsappNumber($body['wali_whatsapp'] ?? '') : '';

        if ($email === '' || !filter_var($email, FILTER_VALIDATE_EMAIL)) {
            respondError('Mohon masukkan alamat email yang valid.', 400);
        }
        if (strlen($password) < 6) {
            respondError('Kata sandi minimal 6 karakter.', 400);
        }
        if (mb_strlen($name) < 2 || mb_strlen($name) > 80) {
            respondError('Nama panggilan harus terdiri dari 2 hingga 80 karakter.', 400);
        }
        if (!in_array($gender, ['ikhwan', 'akhwat'], true)) {
            respondError('Jenis kelamin harus ikhwan atau akhwat.', 400);
        }
        if ($age < 18 || $age > 60) {
            respondError('Usia peserta harus antara 18 hingga 60 tahun (khusus dewasa 18+).', 400);
        }
        if (mb_strlen($city) < 2) {
            respondError('Mohon pilih kota domisili.', 400);
        }
        if ($gender === 'akhwat' && $waliWhatsapp !== '' && strlen(preg_replace('/\D/', '', $waliWhatsapp) ?? '') < 9) {
            respondError('Mohon masukkan nomor WhatsApp wali yang valid (minimal 9 digit).', 400);
        }

        $existsStmt = $pdo->prepare('SELECT 1 FROM users WHERE email = ? LIMIT 1');
        $existsStmt->execute([$email]);
        if ($existsStmt->fetchColumn()) {
            respondError('Email tersebut sudah terdaftar. Silakan masuk.', 409, 'EMAIL_EXISTS');
        }

        $userId = generateUuidV4();
        $passwordHash = password_hash($password, PASSWORD_BCRYPT);

        $pdo->beginTransaction();
        try {
            $uStmt = $pdo->prepare(
                'INSERT INTO users (id, email, password_hash, created_at, updated_at)
                 VALUES (?, ?, ?, UTC_TIMESTAMP(), UTC_TIMESTAMP())'
            );
            $uStmt->execute([$userId, $email, $passwordHash]);

            $pStmt = $pdo->prepare(
                'INSERT INTO profiles (
                    id, name, gender, age, city, job, bio,
                    interests, ciri_karakter, quran_detail, biodata, qa_agama, qa_nikah,
                    last_active_at, is_verified, is_active, hide_full_name_until_match, plan_tier,
                    photo_url, wali_name, wali_whatsapp,
                    created_at, updated_at
                 ) VALUES (
                    ?, ?, ?, ?, ?, "", "",
                    "[]", "{}", "{}", "{}", "{}", "{}",
                    UTC_TIMESTAMP(), 0, 1, 0, "free",
                    ?, ?, ?,
                    UTC_TIMESTAMP(), UTC_TIMESTAMP()
                 )'
            );
            $pStmt->execute([$userId, $name, $gender, $age, $city, $photoUrl, $waliName, $waliWhatsapp]);

            $token = createSession($pdo, $userId, (int) ($config['session_ttl_days'] ?? 90));
            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        $profile = fetchProfileById($pdo, $userId, true);
        respond(['token' => $token, 'profile' => $profile], 201);
    }

    // ---- AUTH: SIGN IN ----
    if ($route === 'auth/signin' && $method === 'POST') {
        $body = readJsonBody();
        $email = strtolower(trim((string) ($body['email'] ?? '')));
        $password = (string) ($body['password'] ?? '');

        if ($email === '' || $password === '') {
            respondError('Mohon isi email dan kata sandi Anda.', 400);
        }

        $stmt = $pdo->prepare('SELECT id, email, password_hash FROM users WHERE email = ? LIMIT 1');
        $stmt->execute([$email]);
        $user = $stmt->fetch();

        if (!$user || !password_verify($password, (string) $user['password_hash'])) {
            respondError('Email atau kata sandi belum sesuai.', 401, 'INVALID_CREDENTIALS');
        }

        $pdo->prepare('UPDATE profiles SET last_active_at = UTC_TIMESTAMP() WHERE id = ?')->execute([$user['id']]);
        $token = createSession($pdo, (string) $user['id'], (int) ($config['session_ttl_days'] ?? 90));
        $profile = fetchProfileById($pdo, (string) $user['id'], true);

        if (!$profile) {
            respondError('Profil peserta belum ditemukan di database.', 404);
        }

        respond(['token' => $token, 'profile' => $profile]);
    }

    // ---- AUTH: SIGN OUT ----
    if ($route === 'auth/signout' && $method === 'POST') {
        $token = extractAuthToken();
        if ($token !== null && $token !== '') {
            $hash = hash('sha256', $token);
            $pdo->prepare('DELETE FROM sessions WHERE token_hash = ?')->execute([$hash]);
        }
        respond(['ok' => true]);
    }

    // ---- MIDTRANS WEBHOOK (Publik, terverifikasi SHA-512) ----
    if ($route === 'payments/midtrans-webhook' && $method === 'POST') {
        $midtransKey = (string) ($config['midtrans_server_key'] ?? '');
        if ($midtransKey === '') {
            respondError('Server configuration incomplete', 500);
        }

        $payload = readJsonBody();
        $orderId = (string) ($payload['order_id'] ?? '');
        $statusCode = (string) ($payload['status_code'] ?? '');
        $grossAmount = (string) ($payload['gross_amount'] ?? '');
        $signatureKey = strtolower((string) ($payload['signature_key'] ?? ''));
        $txStatus = (string) ($payload['transaction_status'] ?? 'pending');
        $fraudStatus = isset($payload['fraud_status']) ? (string) $payload['fraud_status'] : null;
        $paymentType = isset($payload['payment_type']) ? (string) $payload['payment_type'] : null;

        if ($orderId === '' || $statusCode === '' || $grossAmount === '' || $signatureKey === '') {
            respondError('Payload notifikasi Midtrans tidak lengkap', 400);
        }

        $expectedSig = hash('sha512', $orderId . $statusCode . $grossAmount . $midtransKey);
        if (!hash_equals($expectedSig, $signatureKey)) {
            respondError('Invalid signature', 403);
        }

        $oStmt = $pdo->prepare('SELECT id, order_id, user_id, target_tier, amount, status FROM payment_orders WHERE order_id = ? LIMIT 1');
        $oStmt->execute([$orderId]);
        $order = $oStmt->fetch();
        if (!$order) {
            respondError('Order not found', 404);
        }

        $paidAmount = (int) round((float) $grossAmount);
        if ($paidAmount !== (int) $order['amount']) {
            respondError('Amount mismatch', 400);
        }

        $nextStatus = normalizeMidtransStatus($txStatus, $fraudStatus);
        $rawJson = json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);

        $pdo->beginTransaction();
        try {
            $pdo->prepare(
                'UPDATE payment_orders
                 SET status = ?, payment_type = COALESCE(?, payment_type), raw_notification = ?, updated_at = UTC_TIMESTAMP()
                 WHERE id = ?'
            )->execute([$nextStatus, $paymentType, $rawJson, $order['id']]);

            if ($nextStatus === 'settlement' || $nextStatus === 'capture') {
                $pStmt = $pdo->prepare('SELECT plan_tier FROM profiles WHERE id = ? FOR UPDATE');
                $pStmt->execute([$order['user_id']]);
                $currentTier = (string) ($pStmt->fetchColumn() ?: 'free');

                $curRank = TIER_RANK[$currentTier] ?? 0;
                $targetRank = TIER_RANK[(string) $order['target_tier']] ?? 0;
                if ($targetRank > $curRank) {
                    $pdo->prepare('UPDATE profiles SET plan_tier = ?, updated_at = UTC_TIMESTAMP() WHERE id = ?')
                        ->execute([$order['target_tier'], $order['user_id']]);
                }
            }
            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        respond(['received' => true, 'order_id' => $orderId, 'status' => $nextStatus]);
    }

    // =========================================================================
    // ENDPOINT TERPROTEKSI (WAJIB BEARER / X-AUTH-TOKEN)
    // =========================================================================

    $authUser = requireAuthUser($pdo);
    $meId = (string) $authUser['id'];

    // ---- AUTH: CHANGE PASSWORD (Super Admin & pengguna terautentikasi) ----
    if ($route === 'auth/change-password' && $method === 'POST') {
        $body = readJsonBody();
        $currentPassword = (string) ($body['current_password'] ?? '');
        $newPassword = (string) ($body['new_password'] ?? '');

        if ($currentPassword === '') {
            respondError('Mohon isi kata sandi saat ini.', 400);
        }
        if (strlen($newPassword) < 6 || strlen($newPassword) > 128) {
            respondError('Kata sandi baru harus terdiri dari 6 hingga 128 karakter.', 400);
        }
        if ($newPassword === $currentPassword) {
            respondError('Kata sandi baru harus berbeda dari kata sandi saat ini.', 400);
        }

        $uStmt = $pdo->prepare('SELECT password_hash FROM users WHERE id = ? LIMIT 1');
        $uStmt->execute([$meId]);
        $currentHash = $uStmt->fetchColumn();

        if (!is_string($currentHash) || !password_verify($currentPassword, $currentHash)) {
            respondError('Kata sandi saat ini belum sesuai.', 400, 'INVALID_CURRENT_PASSWORD');
        }

        $newHash = password_hash($newPassword, PASSWORD_BCRYPT);
        $pdo->beginTransaction();
        try {
            $pdo->prepare('UPDATE users SET password_hash = ?, updated_at = UTC_TIMESTAMP() WHERE id = ?')
                ->execute([$newHash, $meId]);

            // Cabut sesi perangkat lain agar wajib masuk ulang dengan kata sandi baru
            $pdo->prepare('DELETE FROM sessions WHERE user_id = ? AND token_hash <> ?')
                ->execute([$meId, (string) $authUser['token_hash']]);

            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        respond(['ok' => true, 'message' => 'Kata sandi berhasil diperbarui.']);
    }

    // ---- AUTH: HAPUS AKUN PERMANEN (WAJIB KEBIJAKAN GOOGLE PLAY STORE) ----
    if ($route === 'auth/delete-account' && $method === 'POST') {
        $body = readJsonBody();
        $password = (string) ($body['password'] ?? '');
        if ($password === '') {
            respondError('Mohon masukkan kata sandi Anda untuk konfirmasi penghapusan akun.', 400);
        }

        $uStmt = $pdo->prepare(
            'SELECT u.password_hash, p.role
             FROM users u
             INNER JOIN profiles p ON p.id = u.id
             WHERE u.id = ?
             LIMIT 1'
        );
        $uStmt->execute([$meId]);
        $uRow = $uStmt->fetch();
        if (!$uRow || !password_verify($password, (string) $uRow['password_hash'])) {
            respondError('Kata sandi yang Anda masukkan belum sesuai.', 400, 'INVALID_CURRENT_PASSWORD');
        }

        if (($uRow['role'] ?? 'user') === 'super_admin') {
            $adminCount = (int) $pdo->query("SELECT COUNT(*) FROM profiles WHERE role = 'super_admin'")->fetchColumn();
            if ($adminCount <= 1) {
                respondError('Akun Super Admin terakhir tidak dapat dihapus.', 400);
            }
        }

        $pdo->beginTransaction();
        try {
            $pdo->prepare('DELETE FROM sessions WHERE user_id = ?')->execute([$meId]);
            $pdo->prepare('DELETE FROM profiles WHERE id = ?')->execute([$meId]);
            $pdo->prepare('DELETE FROM users WHERE id = ?')->execute([$meId]);
            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        respond(['ok' => true, 'message' => 'Akun dan seluruh data Anda telah dihapus secara permanen.']);
    }

    // ---- ME: GET PROFILE ----
    if ($route === 'me' && $method === 'GET') {
        $profile = fetchProfileById($pdo, $meId, true);
        if (!$profile) {
            respondError('Profil pengguna tidak ditemukan.', 404);
        }
        respond($profile);
    }

    // ---- ME: HEARTBEAT ----
    if ($route === 'me/heartbeat' && $method === 'POST') {
        $pdo->prepare('UPDATE profiles SET last_active_at = UTC_TIMESTAMP() WHERE id = ?')->execute([$meId]);
        respond(['last_active_at' => gmdate('Y-m-d\TH:i:s\Z')]);
    }

    // ---- ME: UPDATE PROFILE (plan_tier & is_verified dilindungi ketat) ----
    if ($route === 'me/profile' && $method === 'POST') {
        $existingProfile = fetchProfileById($pdo, $meId, true);
        if (!$existingProfile) {
            respondError('Profil pengguna tidak ditemukan.', 404);
        }

        $body = readJsonBody();
        $name = trim((string) ($body['name'] ?? ''));
        $age = (int) ($body['age'] ?? 0);
        $city = trim((string) ($body['city'] ?? ''));
        $job = trim((string) ($body['job'] ?? ''));
        $bio = trim((string) ($body['bio'] ?? ''));
        $isActive = !empty($body['is_active']) ? 1 : 0;
        $hideName = !empty($body['hide_full_name_until_match']) ? 1 : 0;

        $photoUrl = array_key_exists('photo_url', $body)
            ? sanitizePhotoInput($body['photo_url'])
            : (string) ($existingProfile['photo_url'] ?? '');

        $isAkhwat = ($existingProfile['gender'] ?? '') === 'akhwat';
        $waliName = $isAkhwat
            ? (array_key_exists('wali_name', $body)
                ? mb_substr(trim((string) $body['wali_name']), 0, 100)
                : (string) ($existingProfile['wali_name'] ?? ''))
            : '';
        $waliWhatsapp = $isAkhwat
            ? (array_key_exists('wali_whatsapp', $body)
                ? sanitizeWhatsappNumber($body['wali_whatsapp'])
                : (string) ($existingProfile['wali_whatsapp'] ?? ''))
            : '';

        if (mb_strlen($name) < 2 || mb_strlen($name) > 80) {
            respondError('Nama panggilan harus terdiri dari 2 hingga 80 karakter.', 400);
        }
        if ($age < 18 || $age > 60) {
            respondError('Usia peserta harus antara 18 hingga 60 tahun (khusus dewasa 18+).', 400);
        }
        if (mb_strlen($city) < 2) {
            respondError('Kota domisili tidak valid.', 400);
        }
        if ($isAkhwat && $waliWhatsapp !== '' && strlen(preg_replace('/\D/', '', $waliWhatsapp) ?? '') < 9) {
            respondError('Mohon masukkan nomor WhatsApp wali yang valid (minimal 9 digit).', 400);
        }

        $interestsJson = encodeStringListInput($body['interests'] ?? []);
        $ciriJson = encodeJsonObjectInput($body['ciri_karakter'] ?? [], [
            'tinggi_cm', 'berat_kg', 'bentuk_badan', 'panjang_rambut', 'jenis_rambut',
            'warna_kulit', 'kondisi_emosional', 'keadaan_semangat', 'keadaan_komunikasi',
        ]);
        $quranJson = encodeJsonObjectInput($body['quran_detail'] ?? [], [
            'kemampuan_baca', 'hafalan_disetorkan', 'hafalan_murojaah', 'tilawah_harian', 'catatan',
        ]);
        $biodataJson = encodeJsonObjectInput($body['biodata'] ?? [], [
            'agama_ibadah', 'pendidikan', 'amal_sosial', 'rencana_masa_depan',
        ]);
        $qaAgamaJson = encodeJsonObjectInput($body['qa_agama'] ?? [], [
            'prinsip_aqidah', 'amalan_ibadah', 'manhaj_pendekatan',
            'ustadz_favorit', 'kajian_rutin', 'ulama_rujukan',
        ]);
        $qaNikahJson = encodeJsonObjectInput($body['qa_nikah'] ?? [], [
            'target_waktu_menikah', 'gambaran_pasangan', 'kriteria_utama',
            'pandangan_monogami_poligami', 'rencana_nafkah_keuangan',
            'rencana_tempat_tinggal', 'rencana_peran_pendidikan_anak',
        ]);

        $stmt = $pdo->prepare(
            'UPDATE profiles
             SET name = ?, age = ?, city = ?, job = ?, bio = ?,
                 interests = ?, ciri_karakter = ?, quran_detail = ?,
                 biodata = ?, qa_agama = ?, qa_nikah = ?,
                 is_active = ?, hide_full_name_until_match = ?,
                 photo_url = ?, wali_name = ?, wali_whatsapp = ?,
                 updated_at = UTC_TIMESTAMP()
             WHERE id = ?'
        );
        $stmt->execute([
            $name, $age, $city, mb_substr($job, 0, 160), mb_substr($bio, 0, 2000),
            $interestsJson, $ciriJson, $quranJson,
            $biodataJson, $qaAgamaJson, $qaNikahJson,
            $isActive, $hideName,
            $photoUrl, $waliName, $waliWhatsapp,
            $meId,
        ]);

        $updated = fetchProfileById($pdo, $meId, true);
        respond($updated);
    }

    // ---- EXPLORE CANDIDATES ----
    if ($route === 'explore' && $method === 'GET') {
        $me = fetchProfileById($pdo, $meId);
        if (!$me || ($me['role'] ?? 'user') === 'super_admin') {
            respond([]);
        }
        $opposite = $me['gender'] === 'ikhwan' ? 'akhwat' : 'ikhwan';

        $stmt = $pdo->prepare(
            'SELECT p.*
             FROM profiles p
             WHERE p.role = "user"
               AND p.gender = ?
               AND p.is_active = 1
               AND p.id <> ?
               AND NOT EXISTS (
                   SELECT 1 FROM blocks b
                   WHERE (b.blocker_id = ? AND b.blocked_id = p.id)
                      OR (b.blocker_id = p.id AND b.blocked_id = ?)
               )
               AND NOT EXISTS (
                   SELECT 1 FROM likes l
                   WHERE l.from_user_id = ? AND l.to_user_id = p.id
               )
             ORDER BY p.last_active_at DESC'
        );
        $stmt->execute([$opposite, $meId, $meId, $meId, $meId]);
        $rows = $stmt->fetchAll();

        $candidates = attachPhotoAccess($pdo, array_map('formatProfileRow', $rows), $meId);
        respond($candidates);
    }

    // ---- LIKES: OUTGOING COUNT ----
    if ($route === 'likes/count' && $method === 'GET') {
        $stmt = $pdo->prepare('SELECT COUNT(*) FROM likes WHERE from_user_id = ?');
        $stmt->execute([$meId]);
        respond(['count' => (int) $stmt->fetchColumn()]);
    }

    // ---- LIKES: CREATE (Enforce gender, active, block, & quota) ----
    if ($route === 'likes/create' && $method === 'POST') {
        $body = readJsonBody();
        $targetId = trim((string) ($body['to_user_id'] ?? ''));

        if ($targetId === '' || $targetId === $meId) {
            respondError('Anda tidak dapat menyukai profil sendiri.', 400);
        }

        if (isBlockedBetween($pdo, $meId, $targetId)) {
            respondError('Interaksi tidak diizinkan karena salah satu akun memblokir.', 403, 'USER_BLOCKED');
        }

        $pdo->beginTransaction();
        try {
            $meStmt = $pdo->prepare('SELECT role, gender, plan_tier, bonus_like_quota FROM profiles WHERE id = ? FOR UPDATE');
            $meStmt->execute([$meId]);
            $meRow = $meStmt->fetch();

            $targetStmt = $pdo->prepare('SELECT role, gender, is_active FROM profiles WHERE id = ? LIMIT 1');
            $targetStmt->execute([$targetId]);
            $targetRow = $targetStmt->fetch();

            if (!$meRow || !$targetRow) {
                $pdo->rollBack();
                respondError('Profil tidak ditemukan.', 404);
            }
            if (($meRow['role'] ?? 'user') !== 'user' || ($targetRow['role'] ?? 'user') !== 'user') {
                $pdo->rollBack();
                respondError("Akun Super Admin tidak ikut serta dalam daftar ta'aruf.", 403);
            }
            if ($meRow['gender'] === $targetRow['gender']) {
                $pdo->rollBack();
                respondError("Pilihan ta'aruf hanya tersedia untuk lawan jenis.", 400);
            }
            if (((int) $targetRow['is_active']) !== 1) {
                $pdo->rollBack();
                respondError('Profil calon sedang tidak aktif di daftar Jelajahi.', 400);
            }

            // Cek apakah sudah pernah menyukai sebelumnya & tegakkan kuota menyukai per paket + bonus share WA
            $dupStmt = $pdo->prepare('SELECT 1 FROM likes WHERE from_user_id = ? AND to_user_id = ? LIMIT 1');
            $dupStmt->execute([$meId, $targetId]);
            $alreadyLiked = (bool) $dupStmt->fetchColumn();

            if (!$alreadyLiked) {
                $tier = (string) ($meRow['plan_tier'] ?? 'free');
                $baseLimit = array_key_exists($tier, PLAN_LIKE_LIMITS) ? PLAN_LIKE_LIMITS[$tier] : PLAN_LIKE_LIMITS['free'];
                if ($baseLimit !== null) {
                    $bonusQuota = max(0, (int) ($meRow['bonus_like_quota'] ?? 0));
                    $maxAllowed = $baseLimit + $bonusQuota;
                    $cntStmt = $pdo->prepare('SELECT COUNT(*) FROM likes WHERE from_user_id = ?');
                    $cntStmt->execute([$meId]);
                    $currentCount = (int) $cntStmt->fetchColumn();
                    if ($currentCount >= $maxAllowed) {
                        $pdo->rollBack();
                        respondError(
                            "Kuota menyukai calon pasangan Anda sudah mencapai batas ($maxAllowed orang). Silakan upgrade paket atau bagikan iklan Sakinah ke 5 grup WhatsApp untuk mendapat +2 kesempatan menyukai.",
                            403,
                            'QUOTA_LIKES_EXCEEDED'
                        );
                    }
                }

                $ins = $pdo->prepare(
                    'INSERT INTO likes (id, from_user_id, to_user_id, created_at)
                     VALUES (?, ?, ?, UTC_TIMESTAMP())'
                );
                $ins->execute([generateUuidV4(), $meId, $targetId]);
            }

            $revStmt = $pdo->prepare('SELECT 1 FROM likes WHERE from_user_id = ? AND to_user_id = ? LIMIT 1');
            $revStmt->execute([$targetId, $meId]);
            $isMutual = (bool) $revStmt->fetchColumn();

            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        if (!$alreadyLiked) {
            if ($isMutual) {
                createActivityNotification(
                    $pdo,
                    $targetId,
                    $meId,
                    'mutual_match',
                    "Saling Cocok Ta'aruf!",
                    "Alhamdulillah, Anda dan {{ACTOR}} kini saling cocok! Ruang obrolan & Nadzor telah terbuka."
                );
            } else {
                createActivityNotification(
                    $pdo,
                    $targetId,
                    $meId,
                    'like',
                    'Ada yang Menyukai Profil Anda',
                    "{{ACTOR}} menyukai profil ta'aruf Anda. Buka Sakinah untuk melihat biodatanya."
                );
            }
        }

        respond(['is_mutual_match' => $isMutual]);
    }

    // ---- LIKES: CANCEL (DINONAKTIFKAN AGAR KUOTA SUKA TETAP ADIL) ----
    if ($route === 'likes/cancel' && $method === 'POST') {
        respondError("Pilihan calon yang sudah disukai tidak dapat dibatalkan.", 403);
    }

    // ---- SHARE BONUS: KIRIM IKLAN KE 5 GRUP WHATSAPP (+2 KUOTA SUKA) ----
    if ($route === 'share-bonus/whatsapp' && $method === 'POST') {
        $pdo->beginTransaction();
        try {
            $stmt = $pdo->prepare('SELECT wa_share_progress, bonus_like_quota FROM profiles WHERE id = ? FOR UPDATE');
            $stmt->execute([$meId]);
            $row = $stmt->fetch();
            if (!$row) {
                $pdo->rollBack();
                respondError('Profil tidak ditemukan.', 404);
            }
            $nextProgress = ((int) ($row['wa_share_progress'] ?? 0)) + 1;
            $bonusQuota = max(0, (int) ($row['bonus_like_quota'] ?? 0));
            $rewardGranted = false;
            $rewardAmount = 0;

            if ($nextProgress >= WA_SHARE_TARGET_GROUPS) {
                $nextProgress = 0;
                $bonusQuota += WA_SHARE_BONUS_LIKES;
                $rewardGranted = true;
                $rewardAmount = WA_SHARE_BONUS_LIKES;
            }

            $upd = $pdo->prepare(
                'UPDATE profiles
                 SET wa_share_progress = ?, bonus_like_quota = ?, updated_at = UTC_TIMESTAMP()
                 WHERE id = ?'
            );
            $upd->execute([$nextProgress, $bonusQuota, $meId]);
            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        $msg = $rewardGranted
            ? "Alhamdulillah! Pengiriman ke 5 grup WhatsApp selesai. Anda mendapatkan +$rewardAmount kesempatan menyukai calon pasangan (total bonus aktif: +$bonusQuota)."
            : "Tercatat kirim ke grup WhatsApp ($nextProgress/" . WA_SHARE_TARGET_GROUPS . "). Kirim ke " . (WA_SHARE_TARGET_GROUPS - $nextProgress) . " grup lagi untuk mendapatkan +" . WA_SHARE_BONUS_LIKES . " kesempatan menyukai.";

        respond([
            'wa_share_progress' => $nextProgress,
            'bonus_like_quota'  => $bonusQuota,
            'reward_granted'    => $rewardGranted,
            'reward_amount'     => $rewardAmount,
            'message'           => $msg,
        ]);
    }

    // ---- MATCHES & PRIVATE NOTES ----
    if ($route === 'matches' && $method === 'GET') {
        $stmt = $pdo->prepare(
            'SELECT
                l.to_user_id,
                l.created_at AS liked_at,
                EXISTS(
                    SELECT 1 FROM likes rl
                    WHERE rl.from_user_id = l.to_user_id AND rl.to_user_id = l.from_user_id
                ) AS is_mutual,
                p.*
             FROM likes l
             INNER JOIN profiles p ON p.id = l.to_user_id
             WHERE l.from_user_id = ?
               AND NOT EXISTS (
                   SELECT 1 FROM blocks b
                   WHERE (b.blocker_id = ? AND b.blocked_id = l.to_user_id)
                      OR (b.blocker_id = l.to_user_id AND b.blocked_id = ?)
               )
             ORDER BY l.created_at DESC'
        );
        $stmt->execute([$meId, $meId, $meId]);
        $rows = $stmt->fetchAll();

        $noteStmt = $pdo->prepare('SELECT * FROM private_notes WHERE owner_id = ?');
        $noteStmt->execute([$meId]);
        $notesByTarget = [];
        foreach ($noteStmt->fetchAll() as $nRow) {
            $notesByTarget[(string) $nRow['target_user_id']] = formatPrivateNoteRow($nRow);
        }

        $matchProfiles = attachPhotoAccess($pdo, array_map('formatProfileRow', $rows), $meId);
        $result = [];
        foreach ($rows as $idx => $row) {
            $targetId = (string) $row['to_user_id'];
            $result[] = [
                'profile'   => $matchProfiles[$idx],
                'is_mutual' => ((int) $row['is_mutual']) === 1,
                'liked_at'  => toIsoUtc($row['liked_at'] ?? null),
                'note'      => $notesByTarget[$targetId] ?? null,
            ];
        }
        respond($result);
    }

    // ---- PRIVATE NOTES: UPSERT ----
    if ($route === 'notes/save' && $method === 'POST') {
        $body = readJsonBody();
        $targetId = trim((string) ($body['target_user_id'] ?? ''));
        $stage = trim((string) ($body['stage'] ?? 'Perkenalan'));
        $note = trim((string) ($body['note'] ?? ''));

        if ($targetId === '' || $targetId === $meId) {
            respondError('Target catatan tidak valid.', 400);
        }
        if (!in_array($stage, ALLOWED_STAGES, true)) {
            respondError('Tahap ta\'aruf tidak valid.', 400);
        }

        $noteId = generateUuidV4();
        $stmt = $pdo->prepare(
            'INSERT INTO private_notes (id, owner_id, target_user_id, stage, note, updated_at)
             VALUES (?, ?, ?, ?, ?, UTC_TIMESTAMP())
             ON DUPLICATE KEY UPDATE
                stage = VALUES(stage),
                note = VALUES(note),
                updated_at = UTC_TIMESTAMP()'
        );
        $stmt->execute([$noteId, $meId, $targetId, $stage, mb_substr($note, 0, 4000)]);

        $fetch = $pdo->prepare('SELECT * FROM private_notes WHERE owner_id = ? AND target_user_id = ? LIMIT 1');
        $fetch->execute([$meId, $targetId]);
        $saved = $fetch->fetch();
        respond($saved ? formatPrivateNoteRow($saved) : [
            'id'             => $noteId,
            'owner_id'       => $meId,
            'target_user_id' => $targetId,
            'stage'          => $stage,
            'note'           => $note,
            'updated_at'     => gmdate('Y-m-d\TH:i:s\Z'),
        ]);
    }

    // ---- CHAT: THREADS (Daftar obrolan aktif & jumlah orang pilihan yang diajak chat) ----
    if ($route === 'chat/threads' && $method === 'GET') {
        $stmt = $pdo->prepare(
            'SELECT
                partner_id,
                MAX(created_at) AS last_message_at
             FROM (
                SELECT receiver_id AS partner_id, created_at FROM messages WHERE sender_id = ?
                UNION ALL
                SELECT sender_id AS partner_id, created_at FROM messages WHERE receiver_id = ?
             ) t
             WHERE NOT EXISTS (
                 SELECT 1 FROM blocks b
                 WHERE (b.blocker_id = ? AND b.blocked_id = t.partner_id)
                    OR (b.blocker_id = t.partner_id AND b.blocked_id = ?)
             )
             GROUP BY partner_id
             ORDER BY last_message_at DESC'
        );
        $stmt->execute([$meId, $meId, $meId, $meId]);
        $threadRows = $stmt->fetchAll();

        $usedPartnersStmt = $pdo->prepare('SELECT COUNT(DISTINCT receiver_id) FROM messages WHERE sender_id = ?');
        $usedPartnersStmt->execute([$meId]);
        $usedChatPartnersCount = (int) $usedPartnersStmt->fetchColumn();

        $threads = [];
        foreach ($threadRows as $tr) {
            $pid = (string) $tr['partner_id'];
            $profile = fetchProfileById($pdo, $pid);
            if (!$profile) {
                continue;
            }
            $profile = attachPhotoAccess($pdo, [$profile], $meId)[0];
            $lastStmt = $pdo->prepare(
                'SELECT content, sender_id, created_at FROM messages
                 WHERE (sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?)
                 ORDER BY created_at DESC, id DESC LIMIT 1'
            );
            $lastStmt->execute([$meId, $pid, $pid, $meId]);
            $lastRow = $lastStmt->fetch();

            $sentStmt = $pdo->prepare('SELECT COUNT(*) FROM messages WHERE sender_id = ? AND receiver_id = ?');
            $sentStmt->execute([$meId, $pid]);
            $sentByMe = (int) $sentStmt->fetchColumn();

            $threads[] = [
                'profile'          => $profile,
                'is_mutual'        => isMutualMatch($pdo, $meId, $pid),
                'last_message'     => (string) ($lastRow['content'] ?? ''),
                'last_sender_id'   => (string) ($lastRow['sender_id'] ?? ''),
                'last_message_at'  => toIsoUtc($lastRow['created_at'] ?? ($tr['last_message_at'] ?? null)),
                'sent_by_me_count' => $sentByMe,
            ];
        }

        respond([
            'used_chat_partners_count' => $usedChatPartnersCount,
            'threads'                  => $threads,
        ]);
    }

    // ---- MESSAGES: LIST ----
    if ($route === 'messages' && $method === 'GET') {
        $partnerId = trim((string) ($_GET['partner_id'] ?? ''));
        if ($partnerId === '') {
            respondError('Parameter partner_id wajib diisi.', 400);
        }
        if (isBlockedBetween($pdo, $meId, $partnerId)) {
            respond([]);
        }

        $stmt = $pdo->prepare(
            'SELECT * FROM messages
             WHERE (sender_id = ? AND receiver_id = ?)
                OR (sender_id = ? AND receiver_id = ?)
             ORDER BY created_at ASC, id ASC'
        );
        $stmt->execute([$meId, $partnerId, $partnerId, $meId]);
        $messages = array_map('formatMessageRow', $stmt->fetchAll());
        respond($messages);
    }

    // ---- MESSAGES: SEND (Auto-delete nomor HP/WA + 3 peringatan -> blokir chat + kuota orang & pesan) ----
    if ($route === 'messages/send' && $method === 'POST') {
        $body = readJsonBody();
        $partnerId = trim((string) ($body['partner_id'] ?? ''));
        $content = trim((string) ($body['content'] ?? ''));

        if ($partnerId === '' || $partnerId === $meId) {
            respondError('Tidak dapat mengirim pesan ke diri sendiri.', 400);
        }
        if ($content === '' || mb_strlen($content) > 2000) {
            respondError('Pesan harus berisi 1 hingga 2000 karakter.', 400);
        }
        if (isBlockedBetween($pdo, $meId, $partnerId)) {
            respondError('USER_BLOCKED: Tidak dapat mengirim pesan karena akun saling memblokir.', 403, 'USER_BLOCKED');
        }
        if (!canChatWithPartner($pdo, $meId, $partnerId)) {
            respondError('NOT_LIKED_FOR_CHAT: Sukai profil calon terlebih dahulu untuk memulai obrolan.', 403, 'NOT_LIKED_FOR_CHAT');
        }

        $pdo->beginTransaction();
        try {
            $meStmt = $pdo->prepare('SELECT plan_tier, chat_warning_count, is_chat_blocked FROM profiles WHERE id = ? FOR UPDATE');
            $meStmt->execute([$meId]);
            $meRow = $meStmt->fetch();

            $tier = (string) ($meRow['plan_tier'] ?? 'free');
            $warningCount = (int) ($meRow['chat_warning_count'] ?? 0);
            $isChatBlocked = ((int) ($meRow['is_chat_blocked'] ?? 0)) === 1;

            if ($isChatBlocked) {
                $pdo->rollBack();
                respond([
                    'error'              => 'Fitur obrolan Anda diblokir karena mengulangi pengiriman nomor telepon/WA setelah 3 kali peringatan. Silakan hubungi Admin Sakinah untuk membuka blokiran.',
                    'code'               => 'CHAT_BLOCKED_BY_MODERATION',
                    'chat_warning_count' => $warningCount,
                    'is_chat_blocked'    => true,
                ], 403);
            }

            // Deteksi otomatis nomor telepon / WhatsApp (angka, huruf, campuran, tautan WA)
            if (detectPhoneOrWaContent($content)) {
                $newWarning = $warningCount + 1;
                if ($newWarning <= 3) {
                    $pdo->prepare(
                        'UPDATE profiles SET chat_warning_count = ?, updated_at = UTC_TIMESTAMP() WHERE id = ?'
                    )->execute([$newWarning, $meId]);
                    $pdo->commit();

                    $msg = $newWarning < 3
                        ? "Peringatan {$newWarning}/3: Pesan Anda otomatis dihapus karena terdeteksi mengirimkan nomor telepon atau WhatsApp (angka/huruf). Mohon tetap berkomunikasi di ruang obrolan Sakinah."
                        : "Peringatan 3/3 (Terakhir): Pesan Anda otomatis dihapus karena terdeteksi mengirimkan nomor telepon atau WhatsApp. Jika masih diulangi, fitur obrolan Anda akan diblokir dan harus menghubungi Admin untuk membukanya.";

                    respond([
                        'error'              => $msg,
                        'code'               => 'CHAT_CONTACT_WARNING',
                        'chat_warning_count' => $newWarning,
                        'is_chat_blocked'    => false,
                    ], 422);
                } else {
                    $reason = 'Fitur obrolan diblokir otomatis karena mengulangi pengiriman nomor telepon/WhatsApp setelah 3 kali peringatan.';
                    $pdo->prepare(
                        'UPDATE profiles
                         SET chat_warning_count = ?, is_chat_blocked = 1, chat_blocked_reason = ?, updated_at = UTC_TIMESTAMP()
                         WHERE id = ?'
                    )->execute([$newWarning, $reason, $meId]);
                    $pdo->commit();

                    respond([
                        'error'              => 'Pesan otomatis dihapus dan fitur obrolan Anda kini DIBLOKIR karena mengulangi pengiriman nomor telepon/WhatsApp setelah 3 kali peringatan. Silakan hubungi Admin Sakinah untuk membuka blokiran.',
                        'code'               => 'CHAT_BLOCKED_BY_MODERATION',
                        'chat_warning_count' => $newWarning,
                        'is_chat_blocked'    => true,
                    ], 403);
                }
            }

            $limits = PLAN_CHAT_LIMITS[$tier] ?? PLAN_CHAT_LIMITS['free'];
            $maxPartners = $limits['max_partners'];
            $maxMessages = $limits['max_messages'];

            $cntStmt = $pdo->prepare('SELECT COUNT(*) FROM messages WHERE sender_id = ? AND receiver_id = ?');
            $cntStmt->execute([$meId, $partnerId]);
            $sentCount = (int) $cntStmt->fetchColumn();

            // Cek batas jumlah orang pilihan yang diajak berkomunikasi jika ini pesan pertama ke calon ini
            if ($sentCount === 0 && $maxPartners !== null) {
                $partnerCntStmt = $pdo->prepare('SELECT COUNT(DISTINCT receiver_id) FROM messages WHERE sender_id = ?');
                $partnerCntStmt->execute([$meId]);
                $distinctPartners = (int) $partnerCntStmt->fetchColumn();

                if ($distinctPartners >= $maxPartners) {
                    $pdo->rollBack();
                    respondError(
                        "QUOTA_CHAT_PARTNERS_EXCEEDED: Batas berkomunikasi obrolan paket Anda (maksimal {$maxPartners} orang pilihan) telah tercapai. Silakan upgrade paket.",
                        403,
                        'QUOTA_CHAT_PARTNERS_EXCEEDED'
                    );
                }
            }

            if ($maxMessages !== null && $sentCount >= $maxMessages) {
                $pdo->rollBack();
                respondError(
                    "QUOTA_MESSAGES_EXCEEDED: Kuota pembicaraan obrolan pada pilihan ini (maksimal {$maxMessages} kali chat) telah habis. Silakan upgrade paket.",
                    403,
                    'QUOTA_MESSAGES_EXCEEDED'
                );
            }

            $msgId = generateUuidV4();
            $ins = $pdo->prepare(
                'INSERT INTO messages (id, sender_id, receiver_id, content, created_at)
                 VALUES (?, ?, ?, ?, UTC_TIMESTAMP())'
            );
            $ins->execute([$msgId, $meId, $partnerId, $content]);

            $fetch = $pdo->prepare('SELECT * FROM messages WHERE id = ? LIMIT 1');
            $fetch->execute([$msgId]);
            $row = $fetch->fetch();
            $pdo->commit();
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            throw $e;
        }

        $snippet = mb_strlen($content) > 90 ? (mb_substr($content, 0, 87) . '...') : $content;
        createActivityNotification(
            $pdo,
            $partnerId,
            $meId,
            'chat_message',
            'Pesan Baru dari {{ACTOR}}',
            $snippet
        );

        respond(formatMessageRow($row), 201);
    }

    // ---- NADZOR & KONTAK WALI (KHUSUS PASANGAN SALING COCOK) ----
    if ($route === 'nadzor' && $method === 'GET') {
        $partnerId = trim((string) ($_GET['partner_id'] ?? ''));
        if ($partnerId === '' || $partnerId === $meId) {
            respondError('Parameter partner_id tidak valid.', 400);
        }
        if (!isMutualMatch($pdo, $meId, $partnerId)) {
            respond([
                'partner_id'       => $partnerId,
                'wali_requested'   => false,
                'has_wali_contact' => false,
                'wali_name'        => '',
                'wali_whatsapp'    => '',
                'nadzor_day'       => '',
                'nadzor_date'      => 0,
                'nadzor_month'     => '',
                'nadzor_year'      => 2026,
                'nadzor_time'      => '',
                'notes'            => '',
                'updated_at'       => '',
            ]);
        }

        $meStmt = $pdo->prepare('SELECT id, gender, wali_name, wali_whatsapp FROM profiles WHERE id = ? LIMIT 1');
        $meStmt->execute([$meId]);
        $meRow = $meStmt->fetch();

        $pStmt = $pdo->prepare('SELECT id, gender, wali_name, wali_whatsapp FROM profiles WHERE id = ? LIMIT 1');
        $pStmt->execute([$partnerId]);
        $partnerRow = $pStmt->fetch();

        if (!$meRow || !$partnerRow) {
            respondError('Profil pasangan tidak ditemukan.', 404);
        }

        $ikhwanId = $meRow['gender'] === 'ikhwan' ? $meId : $partnerId;
        $akhwatRow = $meRow['gender'] === 'akhwat' ? $meRow : $partnerRow;
        $akhwatId = (string) $akhwatRow['id'];

        $nStmt = $pdo->prepare('SELECT * FROM nadzor_requests WHERE ikhwan_id = ? AND akhwat_id = ? LIMIT 1');
        $nStmt->execute([$ikhwanId, $akhwatId]);
        $nRow = $nStmt->fetch();

        $waliRequested = $nRow ? (((int) $nRow['wali_requested']) === 1) : false;
        $akhwatWaliWa = trim((string) ($akhwatRow['wali_whatsapp'] ?? ''));
        $akhwatWaliName = trim((string) ($akhwatRow['wali_name'] ?? ''));
        $canRevealWali = $waliRequested || ($meId === $akhwatId);

        respond([
            'partner_id'       => $partnerId,
            'wali_requested'   => $waliRequested,
            'has_wali_contact' => $akhwatWaliWa !== '',
            'wali_name'        => $canRevealWali ? $akhwatWaliName : '',
            'wali_whatsapp'    => $canRevealWali ? $akhwatWaliWa : '',
            'nadzor_day'       => $nRow ? (string) $nRow['nadzor_day'] : '',
            'nadzor_date'      => $nRow ? (int) $nRow['nadzor_date'] : 0,
            'nadzor_month'     => $nRow ? (string) $nRow['nadzor_month'] : '',
            'nadzor_year'      => $nRow ? (int) $nRow['nadzor_year'] : 2026,
            'nadzor_time'      => $nRow ? (string) $nRow['nadzor_time'] : '',
            'notes'            => $nRow ? (string) ($nRow['notes'] ?? '') : '',
            'updated_at'       => $nRow ? toIsoUtc($nRow['updated_at'] ?? null) : '',
        ]);
    }

    if ($route === 'nadzor/save' && $method === 'POST') {
        $body = readJsonBody();
        $partnerId = trim((string) ($body['partner_id'] ?? ''));
        $nadzorDay = mb_substr(trim((string) ($body['nadzor_day'] ?? '')), 0, 20);
        $nadzorDate = (int) ($body['nadzor_date'] ?? 0);
        $nadzorMonth = mb_substr(trim((string) ($body['nadzor_month'] ?? '')), 0, 20);
        $nadzorYear = (int) ($body['nadzor_year'] ?? 2026);
        $nadzorTime = mb_substr(trim((string) ($body['nadzor_time'] ?? '')), 0, 20);
        $notes = mb_substr(trim((string) ($body['notes'] ?? '')), 0, 1000);

        if ($partnerId === '' || $partnerId === $meId) {
            respondError('Target pasangan tidak valid.', 400);
        }
        if (!isMutualMatch($pdo, $meId, $partnerId)) {
            respondError('Fitur hubungi wali & jadwal nadzor hanya terbuka untuk pasangan yang saling cocok.', 403);
        }

        $meStmt = $pdo->prepare('SELECT id, gender FROM profiles WHERE id = ? LIMIT 1');
        $meStmt->execute([$meId]);
        $meRow = $meStmt->fetch();

        $pStmt = $pdo->prepare('SELECT id, gender, wali_name, wali_whatsapp FROM profiles WHERE id = ? LIMIT 1');
        $pStmt->execute([$partnerId]);
        $partnerRow = $pStmt->fetch();

        if (!$meRow || !$partnerRow) {
            respondError('Profil pasangan tidak ditemukan.', 404);
        }
        if (($meRow['gender'] ?? '') !== 'ikhwan' || ($partnerRow['gender'] ?? '') !== 'akhwat') {
            respondError('Permintaan nomor wali & jadwal nadzor diajukan oleh pihak Ikhwan kepada wali Akhwat.', 403);
        }

        if ($nadzorDate < 0 || $nadzorDate > 31) {
            $nadzorDate = 0;
        }
        if ($nadzorYear < 2025 || $nadzorYear > 2035) {
            $nadzorYear = 2026;
        }

        // Jika Ikhwan hanya menekan "Hubungi Wali" tanpa mengganti jadwal yang sudah ada, pertahankan jadwal lama
        $existingStmt = $pdo->prepare('SELECT * FROM nadzor_requests WHERE ikhwan_id = ? AND akhwat_id = ? LIMIT 1');
        $existingStmt->execute([$meId, $partnerId]);
        $existing = $existingStmt->fetch();

        $finalDay = $nadzorDay !== '' ? $nadzorDay : ($existing ? (string) $existing['nadzor_day'] : '');
        $finalDate = $nadzorDate > 0 ? $nadzorDate : ($existing ? (int) $existing['nadzor_date'] : 0);
        $finalMonth = $nadzorMonth !== '' ? $nadzorMonth : ($existing ? (string) $existing['nadzor_month'] : '');
        $finalYear = $nadzorDate > 0 ? $nadzorYear : ($existing ? (int) $existing['nadzor_year'] : $nadzorYear);
        $finalTime = $nadzorTime !== '' ? $nadzorTime : ($existing ? (string) $existing['nadzor_time'] : '');
        $finalNotes = $notes !== '' ? $notes : ($existing ? (string) ($existing['notes'] ?? '') : '');

        $stmt = $pdo->prepare(
            'INSERT INTO nadzor_requests (
                id, ikhwan_id, akhwat_id, wali_requested,
                nadzor_day, nadzor_date, nadzor_month, nadzor_year, nadzor_time, notes,
                created_at, updated_at
             ) VALUES (?, ?, ?, 1, ?, ?, ?, ?, ?, ?, UTC_TIMESTAMP(), UTC_TIMESTAMP())
             ON DUPLICATE KEY UPDATE
                wali_requested = 1,
                nadzor_day = VALUES(nadzor_day),
                nadzor_date = VALUES(nadzor_date),
                nadzor_month = VALUES(nadzor_month),
                nadzor_year = VALUES(nadzor_year),
                nadzor_time = VALUES(nadzor_time),
                notes = VALUES(notes),
                updated_at = UTC_TIMESTAMP()'
        );
        $stmt->execute([
            generateUuidV4(),
            $meId,
            $partnerId,
            $finalDay,
            $finalDate,
            $finalMonth,
            $finalYear,
            $finalTime,
            $finalNotes,
        ]);

        $hasSched = $finalDay !== '' && $finalDate > 0 && $finalMonth !== '' && $finalTime !== '';
        $nadzorBody = $hasSched
            ? "{{ACTOR}} mengajukan jadwal Nadzor ($finalDay, $finalDate $finalMonth $finalYear • $finalTime) dan meminta kontak Wali."
            : "{{ACTOR}} menekan Hubungi Wali untuk melanjutkan proses ta'aruf.";
        createActivityNotification(
            $pdo,
            $partnerId,
            $meId,
            'nadzor_update',
            $hasSched ? 'Jadwal Nadzor Diajukan' : 'Permintaan Kontak Wali',
            $nadzorBody
        );

        $akhwatWaliWa = trim((string) ($partnerRow['wali_whatsapp'] ?? ''));
        $akhwatWaliName = trim((string) ($partnerRow['wali_name'] ?? ''));

        respond([
            'partner_id'       => $partnerId,
            'wali_requested'   => true,
            'has_wali_contact' => $akhwatWaliWa !== '',
            'wali_name'        => $akhwatWaliName,
            'wali_whatsapp'    => $akhwatWaliWa,
            'nadzor_day'       => $finalDay,
            'nadzor_date'      => $finalDate,
            'nadzor_month'     => $finalMonth,
            'nadzor_year'      => $finalYear,
            'nadzor_time'      => $finalTime,
            'notes'            => $finalNotes,
            'updated_at'       => gmdate('Y-m-d\TH:i:s\Z'),
        ]);
    }

    // ---- IZIN LIHAT FOTO & NAMA ASLI: DAFTAR (masuk & keluar) ----
    if ($route === 'photo-requests' && $method === 'GET') {
        $inStmt = $pdo->prepare(
            "SELECT r.id, r.status, r.created_at, r.updated_at,
                    p.id AS peer_id, p.name, p.gender, p.age, p.city,
                    EXISTS(
                        SELECT 1 FROM photo_access_requests rev
                        WHERE rev.requester_id = ? AND rev.owner_id = p.id AND rev.status = 'approved'
                    ) AS peer_granted_me
             FROM photo_access_requests r
             INNER JOIN profiles p ON p.id = r.requester_id
             WHERE r.owner_id = ?
             ORDER BY (r.status = 'pending') DESC, r.updated_at DESC
             LIMIT 100"
        );
        $inStmt->execute([$meId, $meId]);
        $incoming = [];
        foreach ($inStmt->fetchAll() as $row) {
            $revealed = ((int) $row['peer_granted_me']) === 1;
            $incoming[] = [
                'id'           => (string) $row['id'],
                'peer_id'      => (string) $row['peer_id'],
                'peer_name'    => $revealed ? (string) $row['name'] : maskPersonName((string) $row['name']),
                'peer_gender'  => (string) $row['gender'],
                'peer_age'     => (int) $row['age'],
                'peer_city'    => (string) $row['city'],
                'status'       => (string) $row['status'],
                'created_at'   => toIsoUtc($row['created_at'] ?? null),
                'updated_at'   => toIsoUtc($row['updated_at'] ?? null),
            ];
        }

        $outStmt = $pdo->prepare(
            'SELECT r.id, r.status, r.created_at, r.updated_at,
                    p.id AS peer_id, p.name, p.gender, p.age, p.city
             FROM photo_access_requests r
             INNER JOIN profiles p ON p.id = r.owner_id
             WHERE r.requester_id = ?
             ORDER BY r.updated_at DESC
             LIMIT 100'
        );
        $outStmt->execute([$meId]);
        $outgoing = [];
        foreach ($outStmt->fetchAll() as $row) {
            $revealed = ((string) $row['status']) === 'approved';
            $outgoing[] = [
                'id'           => (string) $row['id'],
                'peer_id'      => (string) $row['peer_id'],
                'peer_name'    => $revealed ? (string) $row['name'] : maskPersonName((string) $row['name']),
                'peer_gender'  => (string) $row['gender'],
                'peer_age'     => (int) $row['age'],
                'peer_city'    => (string) $row['city'],
                'status'       => (string) $row['status'],
                'created_at'   => toIsoUtc($row['created_at'] ?? null),
                'updated_at'   => toIsoUtc($row['updated_at'] ?? null),
            ];
        }
        respond(['incoming' => $incoming, 'outgoing' => $outgoing]);
    }

    // ---- IZIN LIHAT FOTO & NAMA ASLI: AJUKAN PERMINTAAN ----
    if ($route === 'photo-requests/create' && $method === 'POST') {
        $body = readJsonBody();
        $ownerId = trim((string) ($body['owner_id'] ?? ''));
        if ($ownerId === '' || $ownerId === $meId) {
            respondError('Calon pasangan tidak valid.', 400);
        }
        $me = fetchProfileById($pdo, $meId);
        $owner = fetchProfileById($pdo, $ownerId);
        if (!$me || !$owner || $owner['role'] === 'super_admin' || $me['gender'] === $owner['gender']) {
            respondError('Permintaan izin hanya dapat diajukan kepada calon lawan jenis.', 400);
        }
        if (isBlockedBetween($pdo, $meId, $ownerId)) {
            respondError('Permintaan tidak dapat diproses.', 403);
        }

        $exStmt = $pdo->prepare('SELECT id, status FROM photo_access_requests WHERE requester_id = ? AND owner_id = ? LIMIT 1');
        $exStmt->execute([$meId, $ownerId]);
        $existing = $exStmt->fetch();
        if ($existing) {
            if ($existing['status'] === 'declined') {
                $upd = $pdo->prepare("UPDATE photo_access_requests SET status = 'pending', updated_at = UTC_TIMESTAMP() WHERE id = ?");
                $upd->execute([(string) $existing['id']]);
                createActivityNotification(
                    $pdo,
                    $ownerId,
                    $meId,
                    'photo_request',
                    'Permohonan Izin Foto & Nama',
                    '{{ACTOR}} kembali memohon izin untuk melihat foto dan nama asli Anda.'
                );
                respond(['id' => (string) $existing['id'], 'status' => 'pending']);
            }
            respond(['id' => (string) $existing['id'], 'status' => (string) $existing['status']]);
        }
        $newId = generateUuidV4();
        $ins = $pdo->prepare(
            "INSERT INTO photo_access_requests (id, requester_id, owner_id, status, created_at, updated_at)
             VALUES (?, ?, ?, 'pending', UTC_TIMESTAMP(), UTC_TIMESTAMP())"
        );
        $ins->execute([$newId, $meId, $ownerId]);
        createActivityNotification(
            $pdo,
            $ownerId,
            $meId,
            'photo_request',
            'Permohonan Izin Foto & Nama',
            '{{ACTOR}} memohon izin untuk melihat foto dan nama asli Anda.'
        );
        respond(['id' => $newId, 'status' => 'pending']);
    }

    // ---- IZIN LIHAT FOTO & NAMA ASLI: SETUJUI / TOLAK (oleh pemilik) ----
    if ($route === 'photo-requests/respond' && $method === 'POST') {
        $body = readJsonBody();
        $requestId = trim((string) ($body['request_id'] ?? ''));
        $approve = filter_var($body['approve'] ?? false, FILTER_VALIDATE_BOOLEAN);
        if ($requestId === '') {
            respondError('Permintaan tidak ditemukan.', 400);
        }
        $find = $pdo->prepare('SELECT id, owner_id, requester_id FROM photo_access_requests WHERE id = ? LIMIT 1');
        $find->execute([$requestId]);
        $reqRow = $find->fetch();
        if (!$reqRow || (string) $reqRow['owner_id'] !== $meId) {
            respondError('Permintaan tidak ditemukan.', 404);
        }
        $newStatus = $approve ? 'approved' : 'declined';
        $upd = $pdo->prepare('UPDATE photo_access_requests SET status = ?, updated_at = UTC_TIMESTAMP() WHERE id = ?');
        $upd->execute([$newStatus, $requestId]);

        $requesterId = (string) $reqRow['requester_id'];
        createActivityNotification(
            $pdo,
            $requesterId,
            $meId,
            $approve ? 'photo_approved' : 'photo_declined',
            $approve ? 'Izin Foto & Nama Disetujui' : 'Permohonan Foto & Nama Belum Disetujui',
            $approve
                ? '{{ACTOR}} mengizinkan Anda melihat foto dan nama aslinya.'
                : '{{ACTOR}} belum berkenan membuka foto dan nama aslinya saat ini.'
        );

        respond(['id' => $requestId, 'status' => $newStatus]);
    }

    // ---- CATAT KUNJUNGAN BIODATA (NOTIFIKASI BIODATA DILIHAT) ----
    if ($route === 'profile/view' && $method === 'POST') {
        $body = readJsonBody();
        $targetId = trim((string) ($body['target_user_id'] ?? ''));
        if ($targetId === '' || $targetId === $meId) {
            respond(['ok' => true]);
        }
        $me = fetchProfileById($pdo, $meId);
        $target = fetchProfileById($pdo, $targetId);
        if ($me && $target
            && $me['role'] === 'user'
            && $target['role'] === 'user'
            && $me['gender'] !== $target['gender']
            && !isBlockedBetween($pdo, $meId, $targetId)
        ) {
            createActivityNotification(
                $pdo,
                $targetId,
                $meId,
                'biodata_view',
                'Biodata Anda Dilihat',
                "{{ACTOR}} baru saja melihat biodata ta'aruf Anda.",
                30
            );
        }
        respond(['ok' => true]);
    }

    // ---- NOTIFIKASI AKTIVITAS PESERTA ----
    if ($route === 'notifications' && $method === 'GET') {
        $stmt = $pdo->prepare(
            "SELECT n.id, n.event_type, n.actor_id, n.title, n.body, n.is_read, n.created_at,
                    p.name AS raw_actor_name, p.gender AS actor_gender,
                    EXISTS(
                        SELECT 1 FROM photo_access_requests r
                        WHERE r.requester_id = ? AND r.owner_id = n.actor_id AND r.status = 'approved'
                    ) AS actor_granted_me
             FROM activity_notifications n
             LEFT JOIN profiles p ON p.id = n.actor_id
             WHERE n.recipient_id = ?
             ORDER BY n.created_at DESC
             LIMIT 60"
        );
        $stmt->execute([$meId, $meId]);
        $items = [];
        foreach ($stmt->fetchAll() as $row) {
            $actorLabel = 'Peserta Sakinah';
            if (!empty($row['raw_actor_name'])) {
                $actorLabel = ((int) $row['actor_granted_me']) === 1
                    ? (string) $row['raw_actor_name']
                    : maskPersonName((string) $row['raw_actor_name']);
            }
            $title = str_replace('{{ACTOR}}', $actorLabel, (string) $row['title']);
            $bodyText = str_replace('{{ACTOR}}', $actorLabel, (string) $row['body']);
            $items[] = [
                'id'           => (string) $row['id'],
                'event_type'   => (string) $row['event_type'],
                'actor_id'     => $row['actor_id'] !== null ? (string) $row['actor_id'] : null,
                'actor_name'   => $actorLabel,
                'actor_gender' => (string) ($row['actor_gender'] ?? ''),
                'title'        => $title,
                'body'         => $bodyText,
                'is_read'      => ((int) $row['is_read']) === 1,
                'created_at'   => toIsoUtc($row['created_at'] ?? null),
            ];
        }
        respond($items);
    }

    if ($route === 'notifications/read' && $method === 'POST') {
        $body = readJsonBody();
        $notifId = trim((string) ($body['id'] ?? ''));
        if ($notifId !== '') {
            $pdo->prepare('UPDATE activity_notifications SET is_read = 1 WHERE id = ? AND recipient_id = ?')
                ->execute([$notifId, $meId]);
        } else {
            $pdo->prepare('UPDATE activity_notifications SET is_read = 1 WHERE recipient_id = ? AND is_read = 0')
                ->execute([$meId]);
        }
        respond(['ok' => true]);
    }

    // ---- BLOCKS: LIST ----
    if ($route === 'blocks' && $method === 'GET') {
        $stmt = $pdo->prepare(
            'SELECT b.blocked_id, p.name, p.city, p.gender, b.created_at AS blocked_at
             FROM blocks b
             INNER JOIN profiles p ON p.id = b.blocked_id
             WHERE b.blocker_id = ?
             ORDER BY b.created_at DESC'
        );
        $stmt->execute([$meId]);
        $result = [];
        foreach ($stmt->fetchAll() as $row) {
            $result[] = [
                'blocked_id' => (string) $row['blocked_id'],
                'name'       => maskPersonName((string) $row['name']),
                'city'       => (string) ($row['city'] ?? ''),
                'gender'     => (string) ($row['gender'] ?? ''),
                'blocked_at' => toIsoUtc($row['blocked_at'] ?? null),
            ];
        }
        respond($result);
    }

    // ---- BLOCKS: ADD ----
    if ($route === 'blocks/add' && $method === 'POST') {
        $body = readJsonBody();
        $blockedId = trim((string) ($body['blocked_id'] ?? ''));
        if ($blockedId === '' || $blockedId === $meId) {
            respondError('Target pemblokiran tidak valid.', 400);
        }
        $stmt = $pdo->prepare(
            'INSERT IGNORE INTO blocks (id, blocker_id, blocked_id, created_at)
             VALUES (?, ?, ?, UTC_TIMESTAMP())'
        );
        $stmt->execute([generateUuidV4(), $meId, $blockedId]);
        respond(['ok' => true]);
    }

    // ---- BLOCKS: REMOVE ----
    if ($route === 'blocks/remove' && $method === 'POST') {
        $body = readJsonBody();
        $blockedId = trim((string) ($body['blocked_id'] ?? ''));
        if ($blockedId === '') {
            respondError('Target buka blokir wajib diisi.', 400);
        }
        $pdo->prepare('DELETE FROM blocks WHERE blocker_id = ? AND blocked_id = ?')->execute([$meId, $blockedId]);
        respond(['ok' => true]);
    }

    // ---- REPORTS: CREATE ----
    if ($route === 'reports/create' && $method === 'POST') {
        $body = readJsonBody();
        $reportedId = trim((string) ($body['reported_id'] ?? ''));
        $reason = trim((string) ($body['reason'] ?? ''));
        $details = trim((string) ($body['details'] ?? ''));

        if ($reportedId === '' || $reportedId === $meId) {
            respondError('Target laporan tidak valid.', 400);
        }
        if (mb_strlen($reason) < 3) {
            respondError('Alasan laporan minimal 3 karakter.', 400);
        }

        $stmt = $pdo->prepare(
            'INSERT INTO reports (id, reporter_id, reported_id, reason, details, status, created_at)
             VALUES (?, ?, ?, ?, ?, "pending", UTC_TIMESTAMP())'
        );
        $stmt->execute([
            generateUuidV4(),
            $meId,
            $reportedId,
            mb_substr($reason, 0, 255),
            mb_substr($details, 0, 2000),
        ]);
        respond(['ok' => true], 201);
    }

    // ---- PAYMENTS: LIST ORDERS ----
    if ($route === 'payments/orders' && $method === 'GET') {
        $stmt = $pdo->prepare('SELECT * FROM payment_orders WHERE user_id = ? ORDER BY created_at DESC');
        $stmt->execute([$meId]);
        respond(array_map('formatPaymentOrderRow', $stmt->fetchAll()));
    }

    // ---- PAYMENTS: CREATE MIDTRANS SNAP TRANSACTION ----
    if ($route === 'payments/create' && $method === 'POST') {
        $midtransKey = (string) ($config['midtrans_server_key'] ?? '');
        $isProduction = !empty($config['midtrans_is_production']);

        if ($midtransKey === '') {
            respondError('Konfigurasi Midtrans Server Key di server cPanel belum diisi. Hubungi admin Sakinah.', 500);
        }

        $body = readJsonBody();
        $targetTier = strtolower(trim((string) ($body['target_tier'] ?? '')));
        if (!isset(PLAN_PRICES[$targetTier])) {
            respondError("Pilihan paket tidak valid. Pilih 'member_50', 'member_100', 'member', atau 'vip'.", 400);
        }

        $profile = fetchProfileById($pdo, $meId);
        if (!$profile) {
            respondError('Profil pengguna tidak ditemukan.', 404);
        }

        $currentRank = TIER_RANK[$profile['plan_tier']] ?? 0;
        $targetRank = TIER_RANK[$targetTier] ?? 0;
        if ($currentRank >= $targetRank) {
            respondError('Paket aktif Anda saat ini sudah ' . strtoupper($profile['plan_tier']) . '.', 400);
        }

        $planInfo = PLAN_PRICES[$targetTier];
        $shortRand = strtoupper(substr(bin2hex(random_bytes(4)), 0, 6));
        $orderId = sprintf('SAKINAH-%s-%d-%s', strtoupper($targetTier), (int) (microtime(true) * 1000), $shortRand);

        $snapUrl = $isProduction
            ? 'https://app.midtrans.com/snap/v1/transactions'
            : 'https://app.sandbox.midtrans.com/snap/v1/transactions';

        $snapPayload = [
            'transaction_details' => [
                'order_id'     => $orderId,
                'gross_amount' => $planInfo['amount'],
            ],
            'item_details' => [[
                'id'       => 'sakinah-' . $targetTier,
                'price'    => $planInfo['amount'],
                'quantity' => 1,
                'name'     => $planInfo['label'],
            ]],
            'customer_details' => [
                'first_name' => $profile['name'],
                'email'      => (string) ($authUser['email'] ?? 'peserta@sakinah.id'),
            ],
            'enabled_payments' => [
                'other_qris', 'gopay', 'shopeepay',
                'bca_va', 'bni_va', 'bri_va',
                'permata_va', 'echannel', 'cimb_va',
            ],
        ];

        $midtransAuth = 'Authorization: Basic ' . base64_encode($midtransKey . ':');
        $res = curlJsonRequest('POST', $snapUrl, [
            'Accept: application/json',
            'Content-Type: application/json',
            $midtransAuth,
        ], $snapPayload);

        $snapData = $res['data'];
        if (!$res['ok'] || empty($snapData['token']) || empty($snapData['redirect_url'])) {
            respondError('Gagal membuat tautan pembayaran Midtrans. Silakan coba kembali.', 502);
        }

        $stmt = $pdo->prepare(
            'INSERT INTO payment_orders (
                id, order_id, user_id, target_tier, amount, status,
                snap_token, snap_redirect_url, created_at, updated_at
             ) VALUES (?, ?, ?, ?, ?, "pending", ?, ?, UTC_TIMESTAMP(), UTC_TIMESTAMP())'
        );
        $stmt->execute([
            generateUuidV4(),
            $orderId,
            $meId,
            $targetTier,
            $planInfo['amount'],
            (string) $snapData['token'],
            (string) $snapData['redirect_url'],
        ]);

        respond([
            'order_id'     => $orderId,
            'target_tier'  => $targetTier,
            'amount'       => $planInfo['amount'],
            'status'       => 'pending',
            'snap_token'   => (string) $snapData['token'],
            'redirect_url' => (string) $snapData['redirect_url'],
        ]);
    }

    // ---- PAYMENTS: CHECK STATUS ----
    if ($route === 'payments/check-status' && $method === 'POST') {
        $body = readJsonBody();
        $targetOrderId = isset($body['order_id']) && is_string($body['order_id']) ? trim($body['order_id']) : '';

        if ($targetOrderId !== '') {
            $stmt = $pdo->prepare('SELECT * FROM payment_orders WHERE user_id = ? AND order_id = ? LIMIT 1');
            $stmt->execute([$meId, $targetOrderId]);
        } else {
            $stmt = $pdo->prepare('SELECT * FROM payment_orders WHERE user_id = ? ORDER BY created_at DESC LIMIT 1');
            $stmt->execute([$meId]);
        }
        $order = $stmt->fetch();

        $midtransKey = (string) ($config['midtrans_server_key'] ?? '');
        $isProduction = !empty($config['midtrans_is_production']);

        if ($order && $order['status'] === 'pending' && $midtransKey !== '') {
            $apiBase = $isProduction ? 'https://api.midtrans.com' : 'https://api.sandbox.midtrans.com';
            $midtransAuth = 'Authorization: Basic ' . base64_encode($midtransKey . ':');
            $res = curlJsonRequest(
                'GET',
                $apiBase . '/v2/' . rawurlencode((string) $order['order_id']) . '/status',
                ['Accept: application/json', $midtransAuth]
            );

            if ($res['ok'] && is_array($res['data'])) {
                $mData = $res['data'];
                $newStatus = normalizeMidtransStatus(
                    (string) ($mData['transaction_status'] ?? 'pending'),
                    isset($mData['fraud_status']) ? (string) $mData['fraud_status'] : null
                );
                $paymentType = isset($mData['payment_type']) ? (string) $mData['payment_type'] : null;
                $rawJson = json_encode($mData, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);

                $pdo->prepare(
                    'UPDATE payment_orders
                     SET status = ?, payment_type = COALESCE(?, payment_type), raw_notification = ?, updated_at = UTC_TIMESTAMP()
                     WHERE id = ?'
                )->execute([$newStatus, $paymentType, $rawJson, $order['id']]);

                if ($newStatus === 'settlement' || $newStatus === 'capture') {
                    $pStmt = $pdo->prepare('SELECT plan_tier FROM profiles WHERE id = ? LIMIT 1');
                    $pStmt->execute([$meId]);
                    $curTier = (string) ($pStmt->fetchColumn() ?: 'free');

                    if ((TIER_RANK[(string) $order['target_tier']] ?? 0) > (TIER_RANK[$curTier] ?? 0)) {
                        $pdo->prepare('UPDATE profiles SET plan_tier = ?, updated_at = UTC_TIMESTAMP() WHERE id = ?')
                            ->execute([$order['target_tier'], $meId]);
                    }
                }
            }
        }

        $updatedProfile = fetchProfileById($pdo, $meId, true);
        respond(['profile' => $updatedProfile]);
    }

    // ---- SUPER ADMIN: DASHBOARD (SEMUA DATA PESERTA, LAPORAN & PEMBAYARAN) ----
    if ($route === 'admin/dashboard' && $method === 'GET') {
        requireSuperAdmin($pdo, $meId);

        $pStmt = $pdo->query(
            'SELECT p.*, u.email AS user_email
             FROM profiles p
             INNER JOIN users u ON u.id = p.id
             WHERE p.role = "user"
             ORDER BY p.created_at DESC'
        );
        $pRows = $pStmt->fetchAll();

        $participants = [];
        $participantEmails = new stdClass();
        $emailMap = [];
        $nameMap = [];
        foreach ($pRows as $row) {
            $pid = (string) $row['id'];
            $participants[] = formatProfileRow($row, true);
            $email = (string) ($row['user_email'] ?? '');
            $emailMap[$pid] = $email;
            $nameMap[$pid] = (string) $row['name'];
        }
        if ($emailMap !== []) {
            $participantEmails = $emailMap;
        }

        $rStmt = $pdo->query(
            'SELECT r.id, r.reporter_id, r.reported_id, r.reason, r.details, r.status, r.created_at,
                    p1.name AS reporter_name, p2.name AS reported_name
             FROM reports r
             LEFT JOIN profiles p1 ON p1.id = r.reporter_id
             LEFT JOIN profiles p2 ON p2.id = r.reported_id
             ORDER BY r.created_at DESC'
        );
        $reports = [];
        foreach ($rStmt->fetchAll() as $r) {
            $reports[] = [
                'id'            => (string) $r['id'],
                'reporter_id'   => (string) $r['reporter_id'],
                'reporter_name' => (string) ($r['reporter_name'] ?? 'Peserta'),
                'reported_id'   => (string) $r['reported_id'],
                'reported_name' => (string) ($r['reported_name'] ?? 'Peserta'),
                'reason'        => (string) $r['reason'],
                'details'       => (string) ($r['details'] ?? ''),
                'status'        => (string) ($r['status'] ?? 'pending'),
                'created_at'    => toIsoUtc($r['created_at'] ?? null),
            ];
        }

        $payStmt = $pdo->query(
            'SELECT po.*, p.name AS user_name, u.email AS user_email
             FROM payment_orders po
             LEFT JOIN profiles p ON p.id = po.user_id
             LEFT JOIN users u ON u.id = po.user_id
             ORDER BY po.created_at DESC'
        );
        $payments = [];
        foreach ($payStmt->fetchAll() as $po) {
            $uid = (string) $po['user_id'];
            $payments[] = [
                'order'      => formatPaymentOrderRow($po),
                'user_name'  => (string) ($po['user_name'] ?? ($nameMap[$uid] ?? 'Peserta')),
                'user_email' => (string) ($po['user_email'] ?? ($emailMap[$uid] ?? '')),
            ];
        }

        $mutualStmt = $pdo->query(
            'SELECT COUNT(*)
             FROM likes l1
             INNER JOIN likes l2
                ON l1.from_user_id = l2.to_user_id
               AND l1.to_user_id = l2.from_user_id
             WHERE l1.from_user_id < l1.to_user_id'
        );
        $totalMutualMatches = (int) $mutualStmt->fetchColumn();

        respond([
            'participants'         => $participants,
            'participant_emails'   => $participantEmails,
            'reports'              => $reports,
            'payments'             => $payments,
            'total_mutual_matches' => $totalMutualMatches,
        ]);
    }

    // ---- SUPER ADMIN: KELOLA STATUS PESERTA (VERIFIKASI, PAKET, AKTIF, BUKA BLOKIR CHAT) ----
    if ($route === 'admin/participants/update' && $method === 'POST') {
        requireSuperAdmin($pdo, $meId);
        $body = readJsonBody();

        $targetUserId = trim((string) ($body['user_id'] ?? ''));
        $isVerified = !empty($body['is_verified']) ? 1 : 0;
        $planTier = strtolower(trim((string) ($body['plan_tier'] ?? 'free')));
        $isActive = !empty($body['is_active']) ? 1 : 0;
        $unblockChat = !empty($body['unblock_chat']);

        if ($targetUserId === '') {
            respondError('ID peserta wajib diisi.', 400);
        }
        if (!in_array($planTier, ['free', 'member_50', 'member_100', 'member', 'vip'], true)) {
            respondError('Paket keanggotaan tidak valid.', 400);
        }

        if ($unblockChat) {
            $upd = $pdo->prepare(
                'UPDATE profiles
                 SET is_verified = ?, plan_tier = ?, is_active = ?,
                     is_chat_blocked = 0, chat_warning_count = 0, chat_blocked_reason = "",
                     updated_at = UTC_TIMESTAMP()
                 WHERE id = ? AND role = "user"'
            );
            $upd->execute([$isVerified, $planTier, $isActive, $targetUserId]);
        } else {
            $upd = $pdo->prepare(
                'UPDATE profiles
                 SET is_verified = ?, plan_tier = ?, is_active = ?, updated_at = UTC_TIMESTAMP()
                 WHERE id = ? AND role = "user"'
            );
            $upd->execute([$isVerified, $planTier, $isActive, $targetUserId]);
        }

        $updated = fetchProfileById($pdo, $targetUserId, true);
        if (!$updated || ($updated['role'] ?? 'user') !== 'user') {
            respondError('Data peserta tidak ditemukan.', 404);
        }
        respond($updated);
    }

    // ---- SUPER ADMIN: PERBARUI STATUS LAPORAN MODERASI ----
    if ($route === 'admin/reports/update' && $method === 'POST') {
        requireSuperAdmin($pdo, $meId);
        $body = readJsonBody();

        $reportId = trim((string) ($body['report_id'] ?? ''));
        $status = strtolower(trim((string) ($body['status'] ?? '')));

        if ($reportId === '' || !in_array($status, ['pending', 'reviewed', 'resolved'], true)) {
            respondError('Data status laporan tidak valid.', 400);
        }

        $pdo->prepare('UPDATE reports SET status = ? WHERE id = ?')->execute([$status, $reportId]);
        respond(['ok' => true]);
    }

    respondError('Endpoint tidak ditemukan.', 404, 'NOT_FOUND');
} catch (PDOException $e) {
    error_log('Sakinah API DB error [' . $dbStage . ']: ' . $e->getMessage());
    if ($route === '' || $route === 'health') {
        $foundSockets = array_values(array_filter(
            ['/var/lib/mysql/mysql.sock', '/tmp/mysql.sock', '/run/mysqld/mysqld.sock', '/var/run/mysqld/mysqld.sock'],
            static fn(string $p): bool => @file_exists($p)
        ));
        respond([
            'error'         => 'Terjadi kendala koneksi database pada server.',
            'code'          => 'DB_ERROR',
            'db_stage'      => $dbStage,
            'sqlstate'      => (string) ($e->errorInfo[0] ?? $e->getCode()),
            'mysql_errno'   => (int) ($e->errorInfo[1] ?? 0),
            'db_host_cfg'   => isset($config['db_host']) ? (string) $config['db_host'] : '',
            'sockets_found' => $foundSockets,
        ], 500);
    }
    respondError('Terjadi kendala koneksi database pada server.', 500, 'DB_ERROR');
} catch (Throwable $e) {
    error_log('Sakinah API error: ' . $e->getMessage());
    respondError('Terjadi kendala internal pada server Sakinah.', 500, 'SERVER_ERROR');
}
