-- =============================================================================
-- SAKINAH — Aplikasi Ta'aruf & Biro Jodoh Islami Multi-User
-- Skema Database MariaDB / MySQL untuk Hosting cPanel
-- =============================================================================

SET NAMES utf8mb4;
SET time_zone = '+00:00';

-- -----------------------------------------------------------------------------
-- 1. AUTENTIKASI & SESI (pengganti Supabase Auth)
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS users (
    id CHAR(36) NOT NULL,
    email VARCHAR(191) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sessions (
    token_hash CHAR(64) NOT NULL,
    user_id CHAR(36) NOT NULL,
    expires_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (token_hash),
    KEY idx_sessions_user (user_id),
    KEY idx_sessions_expires (expires_at),
    CONSTRAINT fk_sessions_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 2. PROFIL PESERTA
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS profiles (
    id CHAR(36) NOT NULL,
    name VARCHAR(80) NOT NULL,
    role ENUM('user', 'super_admin') NOT NULL DEFAULT 'user',
    gender ENUM('ikhwan', 'akhwat') NOT NULL,
    age TINYINT UNSIGNED NOT NULL,
    city VARCHAR(100) NOT NULL,
    job VARCHAR(160) NOT NULL DEFAULT '',
    bio TEXT NOT NULL,
    interests LONGTEXT NOT NULL,
    ciri_karakter LONGTEXT NOT NULL,
    quran_detail LONGTEXT NOT NULL,
    biodata LONGTEXT NOT NULL,
    qa_agama LONGTEXT NOT NULL,
    qa_nikah LONGTEXT NOT NULL,
    last_active_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_verified TINYINT(1) NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    hide_full_name_until_match TINYINT(1) NOT NULL DEFAULT 0,
    plan_tier ENUM('free', 'member_50', 'member_100', 'member', 'vip') NOT NULL DEFAULT 'free',
    bonus_like_quota INT UNSIGNED NOT NULL DEFAULT 0,
    wa_share_progress TINYINT UNSIGNED NOT NULL DEFAULT 0,
    chat_warning_count TINYINT UNSIGNED NOT NULL DEFAULT 0,
    is_chat_blocked TINYINT(1) NOT NULL DEFAULT 0,
    chat_blocked_reason VARCHAR(255) NOT NULL DEFAULT '',
    photo_url MEDIUMTEXT NULL,
    wali_name VARCHAR(100) NOT NULL DEFAULT '',
    wali_whatsapp VARCHAR(30) NOT NULL DEFAULT '',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_profiles_explore (role, gender, is_active, last_active_at),
    KEY idx_profiles_city_age (city, age),
    CONSTRAINT fk_profiles_user
        FOREIGN KEY (id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_profiles_age CHECK (age >= 15 AND age <= 60)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 3. PILIHAN CALON (LIKES)
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS likes (
    id CHAR(36) NOT NULL,
    from_user_id CHAR(36) NOT NULL,
    to_user_id CHAR(36) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_likes_pair (from_user_id, to_user_id),
    KEY idx_likes_from_user (from_user_id),
    KEY idx_likes_to_user (to_user_id),
    CONSTRAINT fk_likes_from_user
        FOREIGN KEY (from_user_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_likes_to_user
        FOREIGN KEY (to_user_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_likes_no_self CHECK (from_user_id <> to_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 4. PESAN OBROLAN TA'ARUF
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS messages (
    id CHAR(36) NOT NULL,
    sender_id CHAR(36) NOT NULL,
    receiver_id CHAR(36) NOT NULL,
    content TEXT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_messages_conversation (sender_id, receiver_id, created_at),
    KEY idx_messages_receiver (receiver_id, created_at),
    CONSTRAINT fk_messages_sender
        FOREIGN KEY (sender_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_messages_receiver
        FOREIGN KEY (receiver_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_messages_no_self CHECK (sender_id <> receiver_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 5. CATATAN PRIBADI & TAHAP TA'ARUF
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS private_notes (
    id CHAR(36) NOT NULL,
    owner_id CHAR(36) NOT NULL,
    target_user_id CHAR(36) NOT NULL,
    stage ENUM(
        'Perkenalan',
        'Tukar CV',
        'Musyawarah Keluarga',
        'Nadzor',
        'Khitbah',
        'Siap Akad'
    ) NOT NULL DEFAULT 'Perkenalan',
    note TEXT NOT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_private_notes_owner_target (owner_id, target_user_id),
    KEY idx_private_notes_owner (owner_id, target_user_id),
    CONSTRAINT fk_private_notes_owner
        FOREIGN KEY (owner_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_private_notes_target
        FOREIGN KEY (target_user_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_private_notes_no_self CHECK (owner_id <> target_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 6. PEMBLOKIRAN & PELAPORAN MODERASI
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS blocks (
    id CHAR(36) NOT NULL,
    blocker_id CHAR(36) NOT NULL,
    blocked_id CHAR(36) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_blocks_pair (blocker_id, blocked_id),
    KEY idx_blocks_blocker (blocker_id),
    KEY idx_blocks_blocked (blocked_id),
    CONSTRAINT fk_blocks_blocker
        FOREIGN KEY (blocker_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_blocks_blocked
        FOREIGN KEY (blocked_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_blocks_no_self CHECK (blocker_id <> blocked_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS reports (
    id CHAR(36) NOT NULL,
    reporter_id CHAR(36) NOT NULL,
    reported_id CHAR(36) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    details TEXT NOT NULL,
    status ENUM('pending', 'reviewed', 'resolved') NOT NULL DEFAULT 'pending',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_reports_reporter (reporter_id),
    KEY idx_reports_reported (reported_id),
    CONSTRAINT fk_reports_reporter
        FOREIGN KEY (reporter_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_reports_reported
        FOREIGN KEY (reported_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_reports_no_self CHECK (reporter_id <> reported_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 7. PESANAN PEMBAYARAN MIDTRANS
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS payment_orders (
    id CHAR(36) NOT NULL,
    order_id VARCHAR(120) NOT NULL,
    user_id CHAR(36) NOT NULL,
    target_tier ENUM('member_50', 'member_100', 'member', 'vip') NOT NULL,
    amount INT UNSIGNED NOT NULL,
    status ENUM('pending', 'settlement', 'capture', 'deny', 'cancel', 'expire', 'failure') NOT NULL DEFAULT 'pending',
    payment_type VARCHAR(64) DEFAULT NULL,
    snap_token VARCHAR(255) DEFAULT NULL,
    snap_redirect_url TEXT DEFAULT NULL,
    raw_notification LONGTEXT DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_payment_orders_order_id (order_id),
    KEY idx_payment_orders_user (user_id, created_at),
    CONSTRAINT fk_payment_orders_user
        FOREIGN KEY (user_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_payment_orders_amount CHECK (amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 8. PERMINTAAN KONTAK WALI & PENJADWALAN NADZOR (KHUSUS PASANGAN SALING COCOK)
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS nadzor_requests (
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
        FOREIGN KEY (akhwat_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_nadzor_no_self CHECK (ikhwan_id <> akhwat_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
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
        FOREIGN KEY (owner_id) REFERENCES profiles (id) ON DELETE CASCADE,
    CONSTRAINT chk_photo_access_no_self CHECK (requester_id <> owner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


CREATE TABLE IF NOT EXISTS activity_notifications (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
