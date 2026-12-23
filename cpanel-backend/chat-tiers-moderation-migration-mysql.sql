-- =============================================================================
-- MIGRASI 5 PAKET KEANGGOTAAN & MODERASI CHAT ANTI NOMOR HP/WA (MariaDB / MySQL)
-- Jalankan melalui phpMyAdmin pada database Sakinah yang sudah ada.
-- =============================================================================

ALTER TABLE profiles
    MODIFY COLUMN plan_tier ENUM('free', 'member_50', 'member_100', 'member', 'vip') NOT NULL DEFAULT 'free';

ALTER TABLE profiles
    ADD COLUMN IF NOT EXISTS chat_warning_count TINYINT UNSIGNED NOT NULL DEFAULT 0 AFTER plan_tier,
    ADD COLUMN IF NOT EXISTS is_chat_blocked TINYINT(1) NOT NULL DEFAULT 0 AFTER chat_warning_count,
    ADD COLUMN IF NOT EXISTS chat_blocked_reason VARCHAR(255) NOT NULL DEFAULT '' AFTER is_chat_blocked;

ALTER TABLE payment_orders
    MODIFY COLUMN target_tier ENUM('member_50', 'member_100', 'member', 'vip') NOT NULL;
