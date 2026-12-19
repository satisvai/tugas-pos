# KasirKu POS

Aplikasi Point of Sale (POS) dan Mini Inventory berbasis Android Native (Kotlin) untuk studi kasus E-Business UMKM.

## Fitur Utama

- **Kasir (POS):** Katalog produk dengan foto, pencarian nama/SKU, filter kategori dinamis, kontrol jumlah item, Bottom Sheet detail keranjang, dan diskon per item.
- **Checkout & Struk:** Diskon per transaksi dari master promo, perhitungan pajak & biaya otomatis (default PBJT/PB1 Restoran 10%, mendukung pajak eksklusif/inklusif dan Service Charge), metode pembayaran (Tunai, QRIS, Transfer), serta bagikan struk via Implicit Intent (`ACTION_SEND`).
- **Mini Inventory:** Manajemen produk (SKU, kategori, HPP, harga jual, estimasi margin otomatis, foto dari Galeri/Kamera), pencatatan barang masuk (restock), barang keluar (penyesuaian), dan riwayat mutasi stok.
- **Backoffice (Kelola):** Pengelolaan master Kategori Produk, Diskon & Promo, Pajak & Biaya Layanan, ringkasan omzet/laba, produk terlaris, peringatan stok menipis, profil toko, serta dukungan Light & Dark Mode.
- **Riwayat Transaksi:** Rekap transaksi tersimpan di SQLite lokal lengkap dengan filter metode pembayaran dan rincian struk.

## Teknologi & Library

- Kotlin & AndroidX (`AppCompat`, `Fragment`, `ConstraintLayout`, `RecyclerView`, `CoordinatorLayout`, `Material Components`)
- SQLite (`SQLiteOpenHelper`) untuk penyimpanan lokal offline-first
- JUnit 4 untuk Unit Testing (`app/src/test`)
- Espresso untuk UI Testing (`app/src/androidTest`)

## Cara Menjalankan

1. Buka folder project ini menggunakan **Android Studio**.
2. Tunggu proses Gradle Sync selesai.
3. Jalankan aplikasi di Emulator atau perangkat Android (`Run`).
4. Menjalankan Unit Test:
   ```bash
   ./gradlew testDebugUnitTest
   ```
5. Menjalankan UI Test (dengan perangkat/emulator terhubung):
   ```bash
   ./gradlew connectedDebugAndroidTest
   ```
