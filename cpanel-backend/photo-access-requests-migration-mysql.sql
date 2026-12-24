-- =============================================================================
-- Sakinah: Izin Melihat Foto (photo_access_requests)
-- Aman dijalankan berulang kali (idempotent). Migrasi ini juga dijalankan otomatis
-- oleh index.php saat API pertama kali dipanggil setelah di-upload.
-- =============================================================================

CREATE TABLE IF NOT EXISTS photo_access_requests (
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
