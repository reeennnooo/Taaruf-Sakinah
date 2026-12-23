-- =============================================================================
-- SAKINAH — Migrasi Foto Profil, Nomor WA Wali & Jadwal Nadzor (MariaDB/MySQL)
-- Jalankan skrip ini melalui phpMyAdmin pada database MariaDB cPanel Anda
-- jika database sudah dibuat sebelumnya. Aman dijalankan berulang (idempoten).
-- =============================================================================

SET NAMES utf8mb4;

ALTER TABLE profiles
    ADD COLUMN IF NOT EXISTS photo_url MEDIUMTEXT NULL AFTER chat_blocked_reason,
    ADD COLUMN IF NOT EXISTS wali_name VARCHAR(100) NOT NULL DEFAULT '' AFTER photo_url,
    ADD COLUMN IF NOT EXISTS wali_whatsapp VARCHAR(30) NOT NULL DEFAULT '' AFTER wali_name;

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
