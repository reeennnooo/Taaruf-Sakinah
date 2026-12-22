<?php
/**
 * Contoh konfigurasi privat untuk backend Sakinah di cPanel.
 * Simpan salinan file ini DI LUAR public_html, yaitu:
 *   /home/<username_cpanel>/sakinah_config.php
 * dengan permission 0600 agar tidak dapat diakses dari web.
 */
return [
    'db_host' => '127.0.0.1',
    'db_port' => 3306,
    'db_name' => 'cpaneluser_sakinah',
    'db_user' => 'cpaneluser_sakinah',
    'db_pass' => 'GANTI_DENGAN_PASSWORD_KUAT',

    // Opsional: isi Server Key Midtrans untuk mengaktifkan pembayaran QRIS / VA
    'midtrans_server_key' => '',
    'midtrans_is_production' => false,

    // Masa berlaku token sesi login (dalam hari)
    'session_ttl_days' => 90,
];
