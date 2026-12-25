-- ============================================================================
-- Migrasi MariaDB / MySQL (cPanel): Notifikasi Aktivitas Peserta
-- Database: cph3vtb8882_sakinah
-- Catatan: Tabel ini juga dibuat otomatis oleh cpanel-backend/public/index.php
-- ============================================================================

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
