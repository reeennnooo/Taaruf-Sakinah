# Panduan Unggah Aplikasi Sakinah ke Google Play Store

Aplikasi **Sakinah** (`id.sakinah.taaruf`) kini sudah dipisahkan menjadi **2 build resmi**:
- **`direct`** → menghasilkan `.apk` untuk distribusi langsung & auto-update via GitHub Releases (tetap bisa update tanpa uninstall).
- **`playstore`** → menghasilkan **`.aab` (Android App Bundle)** khusus Google Play Console:
  - Bebas izin terlarang `REQUEST_INSTALL_PACKAGES` (update ditangani Google Play)
  - Tautan bagikan 5 grup WhatsApp otomatis mengarah ke `https://play.google.com/store/apps/details?id=id.sakinah.taaruf`
  - Tidak menampilkan pembayaran eksternal Midtrans di dalam versi Play Store (aman dari penolakan *Google Play Payments Policy*)
  - Dilengkapi fitur **Hapus Akun Permanen** & tombol **Kebijakan Privasi** di halaman Profil

---

## Langkah 1 — Deploy API & 3 Halaman Legal ke Hosting cPanel
**Cara Cepat (Otomatis 1 Klik lewat cPanel Git Version Control):**
- Skrip [`cpanel-backend/deploy-cpanel.sh`](cpanel-backend/deploy-cpanel.sh) sudah diperbarui otomatis! Cukup buka **cPanel → Git™ Version Control → Manage → Pull or Deploy**, klik **Update from Remote** lalu **Deploy HEAD Commit**.
- Skrip akan otomatis mengunggah `index.php` terbaru ke `public_html/sakinah-api/` **sekaligus** menyalin 3 halaman legal HTML ke `public_html/sakinah-legal/` dan memicu auto-migrasi database!

*(Atau cara manual lewat File Manager: buat folder `public_html/sakinah-legal/`, lalu unggah 3 file dari `cpanel-backend/legal-pages/` ke sana dan `cpanel-backend/public/index.php` ke `public_html/sakinah-api/`.)*
- `privacy-policy.html` → `https://tokobukusahabatnabi.web-id.id/sakinah-legal/privacy-policy.html`
- `delete-account.html` → `https://tokobukusahabatnabi.web-id.id/sakinah-legal/delete-account.html`
- `child-safety.html` → `https://tokobukusahabatnabi.web-id.id/sakinah-legal/child-safety.html`

## Aset Grafis Play Store Siap Unggah (`playstore-assets/`)
- **Ikon Aplikasi (512 × 512 px, PNG):** `playstore-assets/icon-512x512.png`
- **Feature Graphic / Banner (1024 × 500 px, PNG):** `playstore-assets/feature-graphic-1024x500.png`

---

## Langkah 2 — (Sangat Disarankan) Buat Upload Keystore Rahasia untuk Play Store
Karena `app/signing/sakinah-update.keystore` ada di repositori publik GitHub, buatlah keystore khusus Play Store yang **disimpan rahasia** (jangan di-commit ke GitHub):

```bash
keytool -genkeypair -v \
  -keystore sakinah-playstore-upload.keystore \
  -alias sakinah-playstore \
  -keyalg RSA -keysize 2048 -validity 10000
```

Lalu konversi ke Base64 dan simpan di **GitHub Repo → Settings → Secrets and variables → Actions**:
- `PLAYSTORE_KEYSTORE_BASE64` → hasil `base64 -w 0 sakinah-playstore-upload.keystore`
- `PLAYSTORE_STORE_PASSWORD` → password keystore
- `PLAYSTORE_KEY_ALIAS` → `sakinah-playstore`
- `PLAYSTORE_KEY_PASSWORD` → password key

Setelah itu jalankan ulang workflow GitHub Actions (atau push commit baru), lalu unduh **`Sakinah-PlayStore-latest.aab`** dari halaman **Releases** atau **Actions → Artifacts**.

---

## Langkah 3 — Isi Formulir di Google Play Console
Buka [play.google.com/console](https://play.google.com/console) → **Create app**:
- **App name:** `Sakinah — Ta'aruf Islami`
- **Default language:** Indonesian (`id`)
- **App or game:** App
- **Free or paid:** Free

### A. Teks Store Listing Siap Salin
- **Deskripsi Singkat (maks. 80 karakter):**
  `Aplikasi ta'aruf Islami aman: privasi foto & nama, obrolan adab, & Nadzor Wali.`
- **Deskripsi Lengkap:**
  ```
  Sakinah adalah aplikasi ta'aruf dan ikhtiar mencari pasangan hidup Islami secara syar'i, sopan, dan menjaga kehormatan setiap peserta (khusus dewasa 18+).

  Fitur Utama Sakinah:
  • Privasi Nama & Foto Ketat: Nama peserta otomatis tampil sebagai inisial "Sakinah <Inisial>" dengan siluet sopan. Foto dan nama asli baru tampil setelah pemilik memberikan izin khusus (dan dapat dicabut kapan saja).
  • Biodata Ta'aruf 4 Bagian: Ciri karakter, biodata mendalam & hafalan Al-Qur'an, prinsip agama, serta visi pernikahan.
  • Obrolan Terawasi Adab: Dilengkapi filter otomatis anti nomor telepon/WA agar komunikasi tetap terjaga.
  • Panel Hubungi Wali & Jadwal Nadzor: Nomor WhatsApp Wali Akhwat dirahasiakan server dan hanya terbuka setelah kedua pihak saling cocok dan Ikhwan mengajukan jadwal Nadzor resmi.
  • Notifikasi Aktivitas & 10 Pilihan Tema Bunga yang indah dan nyaman dipandang.
  • Fitur Moderasi Lengkap: Blokir, Laporkan Peserta, dan Hapus Akun permanen kapan saja.
  ```

### B. Tautan & Deklarasi Wajib di Menu *App Content*
1. **Privacy Policy URL:**
   `https://tokobukusahabatnabi.web-id.id/sakinah-legal/privacy-policy.html`
2. **Data Safety (Keamanan Data):**
   - *Does your app collect or share any of the required user data types?* → **Yes** (Collect only, **tidak** share ke pihak ketiga).
   - *Is all of the user data collected by your app encrypted in transit?* → **Yes** (HTTPS).
   - *Provide a way for users to request that their data is deleted* → **Yes**, isi **Delete Account URL**:
     `https://tokobukusahabatnabi.web-id.id/sakinah-legal/delete-account.html`
   - Data yang dikumpulkan: Name, Email address, Photos (opsional), Messages (in-app chat), Other personal info (biodata ta'aruf). Tujuan: *App functionality* & *Account management*.
3. **Child Safety Standards (CSAE — wajib untuk aplikasi sosial/ta'aruf):**
   - Isi tautan standar keamanan anak:
     `https://tokobukusahabatnabi.web-id.id/sakinah-legal/child-safety.html`
   - Kontak CSAE: `admin@sakinah.id`
4. **Target Audience & Content Rating:**
   - Pilih khusus **18 tahun ke atas (18+)** dan isi kuesioner IARC (ada interaksi antar pengguna dewasa, ada fitur lapor & blokir).
5. **App Access (Akun Demo untuk Reviewer Google):**
   - Pilih *"All or some functionality is restricted"*, lalu tambahkan 1 akun peserta aktif (email & kata sandi yang sudah Anda daftarkan di server cPanel) agar tim Google dapat menguji aplikasi tanpa hambatan.

---

## Langkah 4 — Unggah `.aab` & Jalankan Pengujian
1. Untuk **akun Play Console Personal baru**: masuk ke **Testing → Closed testing**, tambahkan minimal **12 alamat email Gmail penguji** (teman/keluarga yang bersedia memasang & membuka aplikasi selama **14 hari berturut-turut**), lalu unggah **`Sakinah-PlayStore-latest.aab`**.
2. Untuk **akun Organisasi** (atau setelah 14 hari Closed Testing selesai): masuk ke **Production → Create new release**, unggah **`Sakinah-PlayStore-latest.aab`**, lalu klik **Send for review**.
3. Setelah aplikasi aktif di Play Store dan Anda ingin mengaktifkan pembelian paket berbayar di versi Play Store, kita dapat menambahkan **Google Play Billing** (`com.android.billingclient:billing-ktx`) dengan 4 produk in-app (`sakinah_member_50`, `sakinah_member_100`, `sakinah_member_200`, `sakinah_vip_500`).
