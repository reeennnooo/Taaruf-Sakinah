# Sakinah — Aplikasi Android Ta'aruf & Biro Jodoh Islami

**Sakinah** adalah aplikasi Android native (Kotlin, Jetpack Compose, Material 3, MVVM + Repository) yang dirancang dengan bahasa Indonesia yang sopan, hangat, dan rapi untuk mendampingi ikhtiar ta'aruf Islami multi-user. Aplikasi kini terhubung langsung ke backend **cPanel (MariaDB + PHP 8.1 REST API)**, tetap mendukung opsi **Supabase** maupun **Mode Demo Lokal**, serta pembayaran **Midtrans** (QRIS & Virtual Account via Chrome Custom Tabs).

---

## Ringkasan Fitur

1. **Autentikasi & Status Aktivitas Real-Time**
   - Masuk & Daftar (Email, Kata Sandi, Nama Panggilan, Ikhwan/Akhwat, Usia 15–60, Kota Domisili).
   - Heartbeat otomatis ke RPC `touch_last_active()` saat aplikasi dibuka dan setiap 2 menit sekali.
   - Status *"Baru saja aktif"* / *"Aktif X menit lalu"* (titik hijau jika ≤ 15 menit) atau *"Terakhir dilihat X jam/hari lalu"* tepat di bawah nama peserta.

2. **Tab Jelajahi (Explore)**
   - Strip kuota paket aktif di bagian atas beserta tombol **Upgrade Paket**.
   - Pencarian kata kunci menyeluruh (nama, kota, profesi, minat, serta seluruh isi 4 bagian biodata & tanya-jawab).
   - Filter dropdown **47 kota besar di Indonesia** (Ambon hingga Yogyakarta + Semua Kota), rentang usia **15–60 tahun** (auto-sinkron agar Usia Minimal tidak melebihi Usia Maksimal), serta urutan (*Aktivitas Terbaru*, *Paling Cocok*, *Terbaru Daftar*).
   - Penyaringan lawan jenis otomatis, lencana **Terverifikasi**, persentase kecocokan, 4 bagian biodata terstruktur yang dapat dilipat/dibuka (diawali *Ciri Fisik & Karakter Diri*), tombol **Lewati**, **Kembali (Undo)**, **Suka**, serta moderasi **Laporkan** & **Blokir**.

3. **Tab Cocok, Chat Real-Time & Catatan Pribadi**
   - Memisahkan daftar **Saling Cocok** dan **Menunggu Balasan**.
   - Tombol **Lihat Biodata Lengkap**, **Batal**, dan laci **Catatan Pribadi & Tahap Ta'aruf** (6 tahap: *Perkenalan, Tukar CV, Musyawarah Keluarga, Nadzor, Khitbah, Siap Akad* + catatan istikharah pribadi yang dilindungi RLS khusus pemilik).
   - Ruang **Obrolan Real-Time** (Supabase Realtime) yang hanya terbuka saat saling cocok, lengkap dengan sisa kuota pesan, Lihat Biodata, Lapor, dan Blokir.

4. **Tab Profil Saya & CV Ta'aruf**
   - Formulir lengkap untuk mengisi/mengedit seluruh 4 bagian biodata.
   - Pengaturan privasi: *"Sembunyikan nama lengkap sebelum saling cocok"* (tampil inisial saja hingga cocok) dan *"Tampilkan profil saya di daftar Jelajahi"*.
   - Daftar akun yang diblokir dengan tombol **Buka Blokir**.
   - **Salin & Bagikan CV Ta'aruf** (salin teks rapi, bagikan via Android Share Sheet ke wali/keluarga, atau simpan sebagai file `.txt`).

5. **3 Paket Keanggotaan & Pembayaran Midtrans (QRIS / VA)**
   - **Paket Gratis (Rp 0)**: maks. 2 pilihan calon & 2 pesan/calon.
   - **Daftar Member (Rp 200.000)**: maks. 5 pilihan calon & 10 pesan/calon.
   - **Daftar VIP (Rp 500.000)**: pilihan calon & obrolan tanpa batas.
   - Pembayaran melalui Edge Function `create-midtrans-payment` → Chrome Custom Tabs (Midtrans Snap QRIS/VA), verifikasi otomatis melalui `midtrans-webhook`, riwayat `payment_orders`, serta tombol **Cek Status Bayar**.

6. **Akun & Panel Super Admin**
   - Melihat **seluruh data peserta ta'aruf** (Ikhwan & Akhwat, aktif maupun nonaktif, nama lengkap asli, email, dan seluruh 4 bagian biodata + fitur salin CV).
   - Filter cepat berdasarkan pencarian kata kunci, jenis kelamin, 47 kota, paket keanggotaan, dan status verifikasi.
   - Mengelola status peserta secara aman lewat RPC server (`Terverifikasi`, paket `Gratis/Member/VIP`, dan status aktif di Jelajahi).
   - Memantau & menindaklanjuti **Laporan Moderasi** serta **Riwayat Pembayaran** lintas peserta (sementara catatan istikharah pribadi `private_notes` tetap terjaga rahasia khusus pemiliknya).

---

## Panduan Konfigurasi Backend cPanel (Aktif Bawaan)

Seluruh data aplikasi Sakinah tersimpan di database **MariaDB cPanel** melalui PHP REST API aman (kredensial database tidak pernah disimpan di dalam APK Android):

- **Endpoint API Aktif:** `https://tokobukusahabatnabi.web-id.id/sakinah-api`
- **Health Check:** `https://tokobukusahabatnabi.web-id.id/sakinah-api/health`
- **Database MariaDB cPanel:** `cph3vtb8882_sakinah` (9 tabel: `users`, `sessions`, `profiles`, `likes`, `messages`, `private_notes`, `blocks`, `reports`, `payment_orders`)
- **Kode Backend di Repo:**
  - Skema SQL MariaDB/MySQL: [`cpanel-backend/schema-mysql.sql`](cpanel-backend/schema-mysql.sql)
  - Migrasi Super Admin MariaDB/MySQL: [`cpanel-backend/super-admin-migration-mysql.sql`](cpanel-backend/super-admin-migration-mysql.sql)
  - REST API PHP 8.1: [`cpanel-backend/public/index.php`](cpanel-backend/public/index.php) & [`cpanel-backend/public/.htaccess`](cpanel-backend/public/.htaccess)
  - Contoh konfigurasi privat server: [`cpanel-backend/config.example.php`](cpanel-backend/config.example.php)
- **Konfigurasi Privat di Server cPanel:** `/home/cph3vtb8882/sakinah_config.php` (`chmod 600`, berada di luar `public_html`).
  - Untuk mengaktifkan pembayaran Midtrans (QRIS & VA), isi `midtrans_server_key` dan `midtrans_is_production` pada `/home/cph3vtb8882/sakinah_config.php`, lalu atur **Payment Notification URL** di Midtrans Dashboard ke:
    ```
    https://tokobukusahabatnabi.web-id.id/sakinah-api/payments/midtrans-webhook
    ```

### Mengaktifkan Akun Super Admin di cPanel (MariaDB + PHP)
1. Unggah berkas [`cpanel-backend/public/index.php`](cpanel-backend/public/index.php) terbaru ke folder `sakinah-api` di hosting cPanel Anda.
2. Jalankan migrasi [`cpanel-backend/super-admin-migration-mysql.sql`](cpanel-backend/super-admin-migration-mysql.sql) melalui **phpMyAdmin** pada database `cph3vtb8882_sakinah` (untuk menambahkan kolom `role`).
3. Daftarkan akun admin melalui layar **Daftar Baru** di aplikasi Sakinah (misalnya `admin@sakinah.id`), lalu jalankan perintah SQL berikut di **phpMyAdmin**:
   ```sql
   UPDATE profiles p
   INNER JOIN users u ON u.id = p.id
   SET p.role = 'super_admin', p.is_verified = 1, p.is_active = 0
   WHERE u.email = 'admin@sakinah.id';
   ```
4. Masuk kembali dengan akun tersebut di aplikasi Sakinah — aplikasi akan otomatis menampilkan **Panel Super Admin** berisi seluruh data peserta ta'aruf, biodata 4 bagian lengkap, laporan moderasi, dan riwayat pembayaran.

### Override URL di Proyek Android (`local.properties`)
Secara bawaan `app/build.gradle.kts` otomatis mengarah ke `https://tokobukusahabatnabi.web-id.id/sakinah-api`. Jika ingin mengganti URL backend atau mencoba Mode Demo Lokal, salin [`local.properties.example`](local.properties.example) menjadi `local.properties`:

```properties
CPANEL_API_URL=https://tokobukusahabatnabi.web-id.id/sakinah-api
```

> **Mode Demo Lokal**: Isi `CPANEL_API_URL=` (kosong) dan biarkan `SUPABASE_URL=` kosong di `local.properties` agar aplikasi berjalan dalam Mode Demo Lokal lengkap dengan tombol masuk cepat **Ikhwan**, **Akhwat**, dan **Super Admin** (`admin@sakinah.id` / `admin123`).

---

## Panduan Konfigurasi Supabase & Midtrans (Opsional Alternatif)

### 1. Menyiapkan Database Supabase
1. Buat proyek baru di [Supabase Dashboard](https://supabase.com/dashboard).
2. Buka menu **SQL Editor**, salin seluruh isi berkas [`supabase/sakinah-schema.sql`](supabase/sakinah-schema.sql), lalu klik **Run**.
   *(Jika Anda sebelumnya sudah menjalankan skema versi awal, cukup jalankan [`supabase/sakinah-super-admin-migration.sql`](supabase/sakinah-super-admin-migration.sql) untuk menambahkan peran Super Admin.)*
3. Skrip tersebut otomatis membuat 7 tabel (`profiles` dengan kolom `role`, `likes`, `messages`, `private_notes`, `blocks`, `reports`, `payment_orders`), mengaktifkan **RLS**, membuat trigger keamanan server (proteksi `role`/`plan_tier`/`is_verified`, kuota pilihan & pesan, pemblokiran), RPC `touch_last_active()`, `get_my_blocked_users()`, serta RPC khusus Super Admin (`admin_get_participant_emails`, `admin_update_participant`, `admin_resolve_report`), dan mengaktifkan **Supabase Realtime** untuk tabel `messages`.

### 1b. Menjadikan Akun sebagai Super Admin (Supabase)
1. Daftarkan akun admin terlebih dahulu melalui layar **Daftar Baru** di aplikasi Sakinah (misalnya `admin@sakinah.id`).
2. Jalankan perintah berikut di **Supabase SQL Editor**:
   ```sql
   update public.profiles
   set role = 'super_admin', is_verified = true, is_active = false
   where id = (select id from auth.users where email = 'admin@sakinah.id');
   ```
3. Masuk kembali menggunakan akun tersebut di aplikasi Sakinah — aplikasi akan otomatis membuka **Panel Super Admin**.

### 2. Deploy Edge Functions & Kredensial Midtrans
1. Dapatkan **Server Key** dari [Midtrans Dashboard](https://dashboard.midtrans.com/) (Sandbox atau Production).
2. Pasang Supabase CLI lalu hubungkan ke proyek Anda:
   ```bash
   supabase login
   supabase link --project-ref <PROJECT_REF_ANDA>
   ```
3. Atur environment secrets pada Supabase Edge Functions:
   ```bash
   supabase secrets set \
     MIDTRANS_SERVER_KEY="SB-Mid-server-xxxxxxxxxxxx" \
     MIDTRANS_IS_PRODUCTION="false"
   ```
   *(Ubah `MIDTRANS_IS_PRODUCTION="true"` dan gunakan Production Server Key saat siap rilis.)*
4. Deploy kedua Edge Functions:
   ```bash
   supabase functions deploy create-midtrans-payment
   supabase functions deploy midtrans-webhook --no-verify-jwt
   ```
5. Pada **Midtrans Dashboard → Settings → Configuration → Payment Notification URL**, masukkan URL webhook:
   ```
   https://<PROJECT_REF_ANDA>.supabase.co/functions/v1/midtrans-webhook
   ```

### 3. Mengisi Kredensial di Proyek Android (`local.properties`)
Salin [`local.properties.example`](local.properties.example) menjadi `local.properties` di direktori root proyek, lalu isi kredensial proyek Supabase Anda:

```properties
sdk.dir=/path/ke/Android/Sdk
SUPABASE_URL=https://<PROJECT_REF_ANDA>.supabase.co
SUPABASE_ANON_KEY=<SUPABASE_ANON_KEY_ANDA>
```

> **Mode Demo Lokal**: Jika `SUPABASE_URL` atau `SUPABASE_ANON_KEY` dibiarkan kosong, aplikasi otomatis berjalan dalam **Mode Demo Lokal** lengkap dengan tombol masuk cepat **Ikhwan**, **Akhwat**, dan **Super Admin** (`admin@sakinah.id` / `admin123`) agar seluruh fitur peserta maupun dasbor Super Admin dapat langsung diuji di emulator/HP Android.

---

## Update Tanpa Uninstall & Notifikasi Pembaruan Otomatis

Aplikasi Sakinah mendukung **pembaruan langsung di atas aplikasi terpasang (tanpa perlu uninstall dan tanpa kehilangan data/sesi login)** serta **notifikasi update otomatis** (baik melalui notifikasi sistem Android maupun banner & dialog di dalam aplikasi):

- **Tanda Tangan Konsisten (`app/signing/sakinah-update.keystore`)**: Setiap build lokal maupun GitHub Actions memakai sertifikat tanda tangan yang sama dan `versionCode` yang otomatis terus bertambah (`GITHUB_RUN_NUMBER + 10`), sehingga Android selalu mengizinkan pemasangan menimpa versi lama.
  *(Catatan: jika di perangkat Anda sebelumnya terpasang APK lama sebelum fitur ini dibuat, lakukan pemasangan ulang satu kali; untuk seluruh pembaruan berikutnya cukup ketuk **Unduh & Pasang** langsung dari aplikasi tanpa uninstall.)*
- **Notifikasi Update di Aplikasi**: Saat aplikasi dibuka (atau saat mengetuk **Profil Saya → Cek Update** / ikon update di Panel Super Admin), aplikasi memeriksa `version.json` dari **GitHub Releases** terbaru, menampilkan notifikasi di bilah status Android & banner di dalam aplikasi, mengunduh APK dengan progres, lalu membuka installer Android secara langsung.
- **Mengunduh APK Terbaru**: Buka halaman **Releases** (`https://github.com/reeennnooo/Taaruf-Sakinah/releases/latest`) untuk langsung mengunduh `Sakinah-latest.apk` tanpa perlu login GitHub, atau melalui tab **Actions → Build Sakinah Android APK → Artifacts**.
- **Opsional Custom Keystore & Secrets di GitHub**: Tambahkan Repository Secrets `CPANEL_API_URL`, `SUPABASE_URL`, `SUPABASE_ANON_KEY`, atau `SIGNING_KEYSTORE_BASE64` (`SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`) di **Settings → Secrets and variables → Actions** bila ingin memakai keystore privat khusus produksi.

---

## Menjalankan & Memvalidasi Build Lokal

```bash
# Jalankan unit test
./gradlew testDebugUnitTest

# Bangun APK debug & release bertanda tangan konsisten
./gradlew assembleDebug assembleRelease
```

Hasil APK tersedia di `app/build/outputs/apk/debug/app-debug.apk` dan `app/build/outputs/apk/release/app-release.apk`.
