-- ============================================================================
-- Migrasi MariaDB / MySQL (cPanel): Kuota Suka per Paket & Bonus Share WA
-- Database: cph3vtb8882_sakinah
-- Catatan: Kolom ini juga dibuat otomatis oleh cpanel-backend/public/index.php
-- ============================================================================

ALTER TABLE profiles
    ADD COLUMN IF NOT EXISTS bonus_like_quota INT UNSIGNED NOT NULL DEFAULT 0 AFTER plan_tier,
    ADD COLUMN IF NOT EXISTS wa_share_progress TINYINT UNSIGNED NOT NULL DEFAULT 0 AFTER bonus_like_quota;
