# KasFlo — Aplikasi Pencatat Keuangan In-Out Flow (Offline-First)

**KasFlo** adalah aplikasi Android pencatat arus kas (**Uang Masuk & Uang Keluar**) yang ringan, cepat digunakan, 100% **offline-first** (SQLite lokal), dan hadir dengan tampilan visual modern (Light Mode & Dark Mode) yang nyaman dibaca dalam 3 detik.

---

## Fitur Utama

- **Ringkasan Cashflow 3 Detik**: Pantau **Saldo Saat Ini**, **Total Uang Masuk (IN)**, **Total Uang Keluar (OUT)**, dan **Arus Kas Bersih (Net)** secara instan dengan filter periode (*Hari Ini*, *Minggu Ini*, *Bulan Ini*, *Pilih Bulan*, atau *Rentang Tanggal*).
- **Visualisasi Jelas**: Grafik perbandingan In vs Out, grafik batang pergerakan harian, diagram donat komposisi pengeluaran/pemasukan per kategori, dan bar progres anggaran bulanan.
- **Catat Cepat (3–4 Ketukan)**: Input nominal bilangan bulat (bebas bug floating-point) lengkap dengan tombol nominal cepat (`+10rb` s.d. `+500rb`), pemilih kategori visual yang bisa **diedit & ditambah langsung** di layar catat cepat, tanggal transaksi, catatan singkat, serta lampiran foto struk via Android Photo Picker (tanpa izin penyimpanan).
- **Riwayat & Pencarian Instan**: Dikelompokkan per tanggal beserta total pergerakan harian, pencarian catatan/kategori/nominal secara real-time, filter IN/OUT, filter kategori, detail struk layar penuh, serta edit/hapus dengan konfirmasi aman.
- **Multi-Buku Kas & Anggaran Bulanan**: Kelola banyak pos terpisah (*Kas Harian*, *Tabungan*, *Project*, dll.) dengan saldo awal masing-masing, fitur arsip buku, serta batas anggaran bulanan per kategori pengeluaran.
- **Ekspor, Backup & Restore Tervalidasi**: Ekspor laporan ke **CSV** (siap buka di Excel/Sheets), **Backup Penuh JSON**, dan **Restore JSON** dengan validasi skema & transaksi atomik agar data tidak rusak.
- **Pipeline Update In-App (GitHub Releases)**: Cek versi terbaru langsung dari dalam aplikasi, unduh APK dengan animasi progres & kecepatan real-time, pasang via Android PackageInstaller dengan animasi instalasi, dan **hapus otomatis file APK unduhan** segera setelah pemasangan selesai atau saat aplikasi dibuka ulang.

---

## Teknologi

- **Kotlin** & **Jetpack Compose** (Material Design 3, adaptive Compact/Tablet layout)
- **Room Database** (SQLite lokal + KSP) & **DataStore Preferences**
- **Coil** untuk pratinjau lampiran foto struk lokal
- **Android Photo Picker** & **Storage Access Framework (SAF)** (zero broad storage permissions)
- **Android PackageInstaller** + **FileProvider** untuk pembaruan in-app berbasis GitHub Releases

---

## Persiapan Push ke GitHub & Auto Release APK

Repository ini sudah dilengkapi GitHub Actions workflow di `.github/workflows/release-apk.yml`.

### 1. Konfigurasi GitHub Secrets (Signing Key)

Agar APK rilis dari GitHub Actions memiliki fingerprint signing key resmi yang sama:

- **SHA-256 (Certificate)**: `07:A2:25:01:01:E4:70:EB:0A:1D:56:A5:9E:FC:E9:61:50:FC:85:55:B5:9E:AE:84:B3:95:9D:EA:95:27:B9:51`
- **SHA-256 (apksigner hex)**: `07a2250101e470eb0a1d56a59efce96150fc8555b59eae84b3959dea9527b951`

Encode file `my-upload-key.jks` ke Base64 di komputer lokal:

```bash
base64 -w 0 my-upload-key.jks
```

Lalu buka **GitHub Repository → Settings → Secrets and variables → Actions → New repository secret** dan tambahkan:

| Secret Name | Keterangan |
|---|---|
| `SIGNING_KEY_BASE64` | Isi hasil base64 dari `my-upload-key.jks` |
| `KEYSTORE_PASSWORD` | Password keystore |
| `KEY_ALIAS` | Alias key di dalam keystore (otomatis disesuaikan saat build) |
| `KEY_PASSWORD` | Password key signing |

> **Catatan**: File `*.jks`, `*.keystore`, dan `.env` sudah masuk `.gitignore` agar tidak pernah ter-commit ke repository.

### 2. Cara Trigger Auto Release APK

Workflow berjalan **otomatis setiap kali Anda `git push` ke branch `main`/`master`** (atau saat push tag `v*`):

```bash
git add .
git commit -m "release: KasFlo v1.0"
git push origin main
```

Saat ingin merilis versi baru, cukup perbarui `versionCode` & `versionName` di `app/build.gradle.kts`, update `CHANGELOG.md` & `WHATSNEW.md`, lalu `git push`. GitHub Actions akan otomatis:
- Menjalankan unit test (`testDebugUnitTest`).
- Membangun Release APK bertanda tangan (`KasFlo-v1.0.apk`) dan menghasilkan `SHA256SUMS.txt`.
- Membuat **GitHub Release** dengan catatan rilis dari `WHATSNEW.md` serta melampirkan file `.apk`.

Anda juga bisa memicu rilis secara manual melalui tab **Actions → Release KasFlo APK → Run workflow**.

---

## Cara Menggunakan Pembaruan In-App

- Aplikasi **otomatis mengecek pembaruan** setiap kali dibuka dari GitHub Releases repository `https://github.com/pradiptasatwika/Kas`.
- Anda juga dapat mengecek secara manual kapan saja melalui tab **Data → Pembaruan Aplikasi (In-App) → Cek Pembaruan Sekarang**.
- Jika versi terbaru dengan lampiran `.apk` terdeteksi, aplikasi langsung menampilkan catatan **Apa yang Baru**, mengunduh APK dengan animasi progres & kecepatan, memasang via Android PackageInstaller, lalu menghapus otomatis file APK unduhan setelah pemasangan selesai.

> *Catatan distribusi*: Fitur pembaruan APK langsung menggunakan izin `REQUEST_INSTALL_PACKAGES` khusus untuk distribusi mandiri lewat GitHub Releases. Jika suatu saat ingin mempublikasikan ke Google Play Store, hapus izin tersebut dan gunakan pembaruan melalui Play Store.

---

## Build Lokal

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```
