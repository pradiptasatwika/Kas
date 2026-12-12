# Changelog

Semua perubahan penting pada aplikasi **KasFlo** dicatat pada file ini.

Format mengikuti [Keep a Changelog](https://keepachangelog.com/id-ID/1.1.0/) dan penomoran versi mengikuti [Semantic Versioning](https://semver.org/).

## [1.10] - 2026-12-11

### Diubah & Ditingkatkan
- **Halaman Catat Cepat 1 Layar Tanpa Scroll**:
  - Merapikan seluruh tata letak **Catat Cepat** agar tampil utuh dalam 1 halaman tanpa perlu scroll (pilihan *Uang Keluar/Masuk*, nominal & kalkulator cepat, daftar kategori **2 baris geser horizontal** dengan tombol **+ Baru** & **Edit** di baris judul, tanggal/buku/struk ringkas, catatan singkat, dan tombol Simpan).
- **Pengelompokan Pengaturan & Data Berdasarkan Fungsi**:
  - Membagi layar **Pengaturan & Data** ke dalam 4 tab fungsional di bagian atas (**Tampilan**, **Data**, **Widget & Tur**, dan **Aplikasi**) dengan grid aksi 2 kolom untuk Ekspor CSV, Backup JSON, dan Impor Excel agar seluruh pengaturan cepat diakses tanpa scroll panjang.
  - Menyelaraskan **Tur Interaktif Pengaturan** agar otomatis berpindah tab saat menyorot tiap fitur.

### Diperbaiki
- **Penempatan Kartu Tur Sorotan (Spotlight)**:
  - Memperbaiki posisi kartu tooltip *Spotlight* serta menambahkan area gulir internal untuk deskripsi panjang agar tombol **Kembali**, **Lanjut**, dan **Selesai** tidak pernah terpotong oleh batas layar atau *navigation bar*.

## [1.9] - 2026-12-11

### Ditambahkan
- **Tutorial Interaktif di Layar Input (Catat Cepat) & Pengaturan (Data)**:
  - **Tur Sorotan Form Input**: otomatis muncul pada penggunaan pertama Catat Cepat dan dapat diputar ulang lewat ikon **`(?)`** di header, lengkap dengan auto-scroll ke setiap elemen (*Scan Nota*, *Uang Keluar/Masuk*, *Kalkulator Belanja*, *Kategori & Edit*, *Tanggal/Buku/Struk*, *Catatan*, hingga *Simpan*) serta tombol coba langsung (*Coba Ubah Tipe*, *Coba Hitung*, *Coba Ganti Kategori*, *Buka Scanner*).
  - **Tur Sorotan Pengaturan & Data**: otomatis berjalan saat kunjungan pertama ke tab Pengaturan/Data (dan dapat dibuka ulang dari ikon **`(?)`** atau kartu **Panduan & Tutorial Fitur**), otomatis menggulir daftar ke setiap kartu (*Bahasa*, *Tema & Tipografi*, *Widget*, *Panduan*, *Ekspor/Backup/Excel*, *Pembaruan In-App*, *Reset Data*) beserta pratinjau langsung ganti bahasa/tema.
  - **Panduan Simulasi Dwibahasa (`ID / EN`)**: seluruh tur sorotan dan simulasi fitur kini mendukung bahasa Indonesia & English secara otomatis.

### Diperbaiki
- **Ekstraksi Nota & Rincian Struk Lebih Lengkap di Beragam Format Toko**:
  - Peningkatan parser struk offline agar akurat mengenali **nama toko/merchant**, **alamat**, **nomor telepon**, **nomor resi / faktur / kode kasir**, **jumlah (qty)**, **harga satuan**, **subtotal**, **diskon/pajak**, dan **total bayar** pada beragam tata letak struk (struk thermal kasir *Kasir Pintar*, minimarket, toko pakaian/retail, hingga resi ekspedisi).
  - Pemisahan baris nomor resi/NPWP/telepon agar tidak terbaca sebagai nominal barang, serta dukungan baris produk multi-kolom.
- **Percepatan Build GitHub Actions & Pembaruan Gradle 9.9.4**:
  - Memperbarui Gradle Wrapper ke **Gradle 9.9.4** serta menambahkan caching Android SDK 36.1 & runtime Robolectric di workflow rilis agar waktu build CI jauh lebih cepat dan bebas peringatan Gradle usang.

## [1.8] - 2026-12-11

### Ditambahkan
- **Deteksi Nota Otomatis & Auto-Jepret Real-Time**:
  - Integrasi `CameraX ImageAnalysis` 100% offline yang menganalisis bingkai kamera secara langsung untuk mengenali keberadaan teks nota atau catatan tulisan tangan, memeriksa pencahayaan, serta memastikan kamera stabil sebelum menjepret otomatis.
  - Umpan balik visual langsung pada bingkai viewfinder (warna status *Mencari*, *Cahaya Kurang*, *Tahan Sebentar*, hingga *Terkunci* hijau mint dengan bilah progres penguncian), getar halus saat auto-jepret, jeda pengaman pasca-*Foto Ulang*, serta tombol pengalih **Auto / Manual**.
- **Pengenalan Kategori Pintar & Pemisahan Makanan vs Minuman**:
  - Memisahkan kategori **Makanan** dan **Minuman** serta menambahkan kategori baru **Pakaian & Fashion**, **Pendidikan & Buku**, **Elektronik & Hobi**, dan **Perawatan Diri** lengkap dengan ikon khusus (*Minuman*, *Pakaian*, *Buku/ATK*, *Perawatan Diri*).
  - Migrasi kategori non-destruktif satu kali untuk pengguna lama tanpa mengubah atau menghapus kategori dan riwayat yang sudah ada, sekaligus mendukung pencocokan ke kategori kustom buatan pengguna.
  - Kamus penerjemah **singkatan struk kasir minimarket dan resto** (`NG`, `AYM`, `BKSO`, `INDM`, `AMDK`, `THP`, `KOPSU`, `KMJ`, `ATK`, `CBL`, `TWS`, `FWASH`, `SUNSC`, `MYK GRG`, dll.) dengan pembobotan berbasis spesifikasi produk per item.

## [1.7] - 2026-12-11

### Ditambahkan
- **Scan Banyak Item Sekaligus (Multi-Item Receipt & Note Batch Save)**:
  - Pengurai nota kini mengekstrak banyak baris belanja/catatan sekaligus beserta **Auto Kategori per item** dan deteksi otomatis tipe arus **Uang Masuk / Uang Keluar** per baris.
  - Dukungan baris produk dua-baris pada struk thermal (nama barang di atas, `qty x harga` di baris berikutnya) serta pemisahan cerdas baris tagihan/topup/transfer (`Tagihan Listrik`, `Topup GoPay`) dari ringkasan total pembayaran.
  - Layar preview kini memiliki pengalih mode **Banyak Item (Checklist)** vs **1 Total Nota**, ringkasan jumlah item terpilih, tombol **Pilih Semua / Hapus Pilihan**, pill kategori interaktif per item, dan penyimpanan atomik ke database tanpa lampiran foto.

### Diperbaiki
- **Workflow Unit Test & Zero-Warning Cleanup**: memperbaiki konfigurasi Robolectric unit test (`compileSdk` / SDK 34), memperbarui `actions/cache@v5` di workflow GitHub Actions, serta membersihkan seluruh warning kompilasi Kotlin (ikon `AutoMirrored`, `Locale.forLanguageTag`, dan assertion non-null).

## [1.6] - 2026-12-10

### Diperbaiki
- **Widget Layar Utama Lebih Fleksibel di Ukuran Kecil**: memperbaiki tata letak widget mini, kotak kompak, dan lebar kompak agar saldo, label buku, serta tombol `+` / `−` tetap proporsional dan terbaca rapi tanpa terpotong di grid layar kecil.

## [1.5] - 2026-12-10

### Ditambahkan
- **OCR 100% FOSS Ramah F-Droid (Tesseract 5)**: menggantikan modul pengenalan teks non-FOSS dengan `tesseract4android` offline penuh yang kompatibel dengan F-Droid sambil mempertahankan akurasi baca nota dan tulisan tangan.
- **Pengaturan Bahasa (Bahasa Indonesia / English)**: tambah opsi ganti bahasa langsung di menu **Data → Bahasa Aplikasi** yang memperbarui seluruh tampilan UI, format tanggal, dan widget home screen secara instan.

## [1.4] - 2026-12-10

### Ditambahkan
- **Scan Nota & Tulisan 100% Offline & FOSS (Tesseract 5 + CameraX)**:
  - Akses cepat dari tombol scan di atas FAB **Catat** dan tombol **Scan Nota** di dalam Catat Cepat.
  - Kamera langsung dengan bingkai pemindai, ketuk-untuk-fokus, lampu flash, mode **Struk Pudar / Kontras Tinggi**, serta dukungan pilih foto/screenshot dari **Galeri** (Photo Picker tanpa izin penyimpanan).
  - Pengurai nota Indonesia offline dengan pengelompokan baris spasial kiri-kanan, perbaikan salah baca angka OCR (`O→0`, `l/I→1`), singkatan tulisan tangan (`rb`, `k`, `jt`), deduksi otomatis `Tunai − Kembali`, deteksi tanggal, nama toko, dan rincian item.
- **Preview Hasil Scan Editable, Auto Kategori, & Editor Kategori Inline**:
  - Pratinjau foto nota layar penuh, tab **Teks Bacaan** yang bisa diedit dan dianalisis ulang offline, serta tab **Rincian Item** dengan edit/tambah/hapus item dan penjumlahan item terpilih.
  - **Auto Kategori** otomatis secara real-time dengan lencana `Auto`, ditambah mode **Edit Kategori** dan chip **+ Kategori Baru** langsung di layar preview, serta pilihan **Simpan Langsung** atau **Edit di Form**.
- **Pembaruan In-App di Latar Belakang & Notifikasi Pasca-Update (`MY_PACKAGE_REPLACED`)**:
  - Opsi **Lanjut di Latar Belakang** saat mengunduh pembaruan dengan banner status mengambang di atas layar hingga tombol **Pasang & Restart** saat file siap dipasang, plus tombol **Restart Aplikasi** saat selesai.
  - Penerima sistem `MY_PACKAGE_REPLACED` yang otomatis membersihkan sisa file installer, menyegarkan widget home screen, dan menampilkan notifikasi 1-ketuk untuk membuka kembali KasFlo segera setelah pemasangan selesai.

## [1.3] - 2026-12-09

### Ditambahkan
- **Kalkulator Nominal di Catat Cepat & Widget**: dukung perhitungan langsung di kolom nominal (`+`, `−`, `×`, `÷`, tanda kurung, pemisah ribuan otomatis) beserta tombol operator cepat (`+ − × ÷ = C`) dan pratinjau hasil hitung real-time.
- **Restore & Impor dari Excel (`.xlsx` & `.csv`)**: parser `.xlsx` & `.csv` native tanpa library eksternal yang mengenali header otomatis (termasuk multi-sheet, tanggal serial Excel, dan kolom Pemasukan/Pengeluaran terpisah), dengan dialog pratinjau serta pilihan mode **Gabungkan** atau **Ganti Semua Data**.
- **Widget Layar Utama Responsif & Jendela Melayang**: widget kaca semi-transparan 80% yang bebas diubah ukurannya (5 tingkat tata letak adaptif dari mini hingga penuh dengan 3 transaksi terbaru), pemilih cakupan saldo (buku tertentu / buku aktif / semua buku), dan jendela melayang catat cepat tanpa membuka aplikasi penuh.
- **Privasi Sembunyikan Saldo (Ikon Mata)**: sembunyikan saldo menjadi titik-titik (`Rp •••••••`) di Dashboard, daftar Buku Kas, dan Widget Home Screen dengan sinkronisasi dua arah.
- **Pengaturan Preset Tema, Font, & Ukuran Font**: 6 preset warna tema, 5 font bawaan (Plus Jakarta Sans, Inter, Outfit, Space Grotesk, JetBrains Mono), 4 skala ukuran font, badge versi aplikasi di sebelah tulisan KasFlo, dan kartu Analitik yang dapat dibuka/tutup (*expand/collapse*).
- **Saran & Lapor Bug di Pengaturan**: formulir masukan & laporan bug gratis tanpa login Google dengan pilihan kirim via **WhatsApp**, **Email**, atau **GitHub Issue** beserta opsi menyertakan versi aplikasi & model perangkat.

### Diperbaiki
- **Tombol Simpan Transaksi Tetap Terlihat Saat Keyboard Muncul**: struktur layout Catat Cepat & jendela melayang widget kini menyematkan tombol Simpan di footer bawah di atas keyboard (`adjustResize` + `imePadding`).
- **Pembaruan GitHub Actions ke Node.js 24**: meningkatkan `actions/checkout@v6`, `actions/setup-java@v5`, `gradle/actions/setup-gradle@v6`, `actions/upload-artifact@v7`, dan `softprops/action-gh-release@v3` untuk menghilangkan warning depresiasi Node 20 & `setup-java@v4`.

## [1.2] - 2026-12-09

### Ditambahkan
- **Tur Sorotan Tombol (Spotlight Highlight Tutorial)**: panduan interaktif 9 langkah langsung di atas layar aplikasi yang meredupkan area sekitar, menyorot tombol & menu asli dengan cincin glow animasi (*Pilih Buku Kas*, *Kartu Saldo Fixed*, *Filter Periode*, *Analitik Bertab*, tombol *+ Catat*, tab *Riwayat*, *Buku*, *Data*, dan *Tema*), serta menampilkan kartu penjelasan otomatis di atas/bawah sorotan.
- **Simulasi Interaktif Fitur**: panduan 5 langkah bergaya sandbox untuk langsung mencoba simulasi ganti buku kas, catat cepat + shortcut nominal, tab analitik/anggaran, pratinjau widget home screen (termasuk tombol pasang widget), dan fitur ekspor/backup offline.
- **Akses Ulang Panduan Kapan Saja**: tampil otomatis sekali bagi pengguna baru (tersimpan di DataStore) dan bisa dibuka ulang lewat ikon **`?`** di pojok kanan atas Ringkasan atau lewat tab **Data → Panduan & Tutorial Fitur**.

## [1.1] - 2026-12-09

### Ditambahkan
- **Widget Home Screen (KasFlo Catat Cepat)**: menampilkan buku kas aktif, saldo terkini, ringkasan uang masuk/keluar bulan ini yang otomatis tersinkronisasi, tombol segarkan manual, serta tombol instan **+ Masuk** dan **- Keluar** untuk langsung membuka form Catat Cepat (melewati splash screen).
- **Tombol Pasang Widget 1-Sentuhan**: tersedia di menu *Data → Widget Layar Utama* untuk langsung memasang widget ke home screen Android.
- **Indikator Status Build Release/Debug di CI**: workflow GitHub Actions kini menampilkan tabel ringkasan status tanda tangan APK (`RELEASE` vs `DEBUG`), SHA-256, dan detail sertifikat di Job Summary serta catatan rilis GitHub.

### Diubah
- **Card Saldo Saat Ini Fixed di Atas**: header dan kartu Saldo Saat Ini kini tetap menempel saat halaman Ringkasan digulir ke bawah.
- **Tata Letak Ringkasan Lebih Padat & Ringkas**: metrik Uang Masuk, Uang Keluar, dan Arus Kas Bersih digabung ke dalam 1 kartu ringkas; bagian **Tren**, **Komposisi**, dan **Anggaran** disatukan menjadi 1 kartu bertab dengan opsi *Lihat Semua / Ringkas*; serta daftar Transaksi Terbaru diringkas menjadi 4 entri terakhir.

### Diperbaiki
- Menyesuaikan konfigurasi unit test Robolectric (`@Config(sdk = [34])`, nama aplikasi `"KasFlo"`) dan menaikkan JDK workflow GitHub Actions ke **JDK 21** agar pipeline build & auto-release berjalan lancar.

## [1.0] - 2026-12-08

### Ditambahkan
- **Tampilan Loading (Splash Screen)** animasi dengan logo pita-K KasFlo sebelum masuk ke aplikasi.
- **Dashboard Ringkasan 3 Detik**: kartu Saldo Saat Ini, Total Uang Masuk (IN), Total Uang Keluar (OUT), dan Arus Kas Bersih (Net Cashflow).
- **Filter Periode Cepat**: Hari Ini, Minggu Ini, Bulan Ini, Pilih Bulan, dan Rentang Tanggal Kustom.
- **Visualisasi Cashflow**: bar perbandingan Masuk vs Keluar, grafik pergerakan harian, diagram donat komposisi kategori, dan progres anggaran bulanan.
- **Catat Cepat (Quick Add)**: input bilangan bulat tanpa floating-point, shortcut nominal (`+10rb` hingga `+500rb`), pemilih kategori visual yang **editable langsung** (tambah/ubah/hapus kategori), pilih tanggal, catatan, dan lampiran foto struk via Android Photo Picker.
- **Riwayat & Pencarian Instan**: dikelompokkan per tanggal dengan total harian, pencarian real-time, filter tipe/kategori/periode, detail transaksi dengan pratinjau struk layar penuh, serta edit & hapus aman.
- **Multi-Buku Kas & Pengaturan Kategori**: dukungan beberapa buku kas (*Kas Harian*, *Tabungan*, *Project*) dengan saldo awal, arsip buku, kustomisasi ikon/warna kategori, dan target anggaran bulanan.
- **Penyimpanan Offline-First, Ekspor, Backup & Restore**: database lokal Room SQLite, ekspor CSV (buku aktif atau semua buku), backup penuh JSON, restore tervalidasi secara atomik, serta opsi muat ulang atau reset data contoh.
- **Pipeline Pembaruan In-App**: cek rilis terbaru langsung dari GitHub Releases, animasi unduh & instal APK di dalam aplikasi, serta pembersihan otomatis file installer APK setelah pemasangan.
- **Dukungan Tema**: Ikuti Sistem, Mode Terang (Light), dan Mode Gelap (Dark).
