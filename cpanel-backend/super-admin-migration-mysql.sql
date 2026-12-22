-- =============================================================================
-- MIGRASI SUPER ADMIN SAKINAH (MariaDB / MySQL cPanel)
-- Jalankan melalui phpMyAdmin bila database sudah dibuat sebelumnya.
-- =============================================================================

ALTER TABLE profiles
    ADD COLUMN IF NOT EXISTS role ENUM('user', 'super_admin') NOT NULL DEFAULT 'user' AFTER name;

-- Jadikan akun yang sudah didaftarkan melalui aplikasi sebagai Super Admin:
-- UPDATE profiles p
-- INNER JOIN users u ON u.id = p.id
-- SET p.role = 'super_admin', p.is_verified = 1, p.is_active = 0
-- WHERE u.email = 'admin@sakinah.id';
