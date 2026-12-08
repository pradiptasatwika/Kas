# Changelog

Semua perubahan penting pada aplikasi **KasFlo** dicatat pada file ini.

Format mengikuti [Keep a Changelog](https://keepachangelog.com/id-ID/1.1.0/) dan penomoran versi mengikuti [Semantic Versioning](https://semver.org/).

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
