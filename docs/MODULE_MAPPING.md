# 📦 MODULE MAPPING & ARCHITECTURAL INVENTORY

Dokumen ini memetakan seluruh modul Gradle, paket, dan dependensi dalam proyek `X431Pro3S`.

---

| Gradle Module | Tanggung Jawab / Fitur | Dependensi Internal |
| :--- | :--- | :--- |
| **`:app`** | Launcher Activity, NavHost, Injeksi Aplikasi Terkonsolidasi | Semua `:feature:*`, `:core:*`, `:data`, `:domain` |
| **`:core:common`** | Dispatchers, Logger, Extension functions, Base classes | Tidak ada |
| **`:core:designsystem`**| Jetpack Compose Material 3 Theme, Dark Mode, Palette, Components | Tidak ada |
| **`:core:database`** | Room Database, DAO, Riwayat Diagnosa & Laporan | `:domain` |
| **`:core:network`** | OkHttp & Retrofit configuration | Tidak ada |
| **`:domain`** | Pure Kotlin Domain Models, Use Cases, Repository Contracts | Tidak ada |
| **`:data`** | Implementasi Repository, Room Dao Mappers, Hilt DI Modules | `:domain`, `:core:database`, `:hardware`, `:diagnostic` |
| **`:hardware`** | Driver Bluetooth Classic SPP, BLE GATT, Serial TTY JNI | `:domain`, `:core:common` |
| **`:diagnostic`** | Diagnostic Engine, Vehicle Database Loader, JNI Bridge | `:domain`, `:core:common`, `:hardware`, `:security` |
| **`:security`** | Lisensi Offline, Sertifikat RSA, Validasi Serial Number | `:domain`, `:core:common` |
| **`:feature:dashboard`**| Tampilan Beranda Workshop Tablet, Status Adaptor, Menu Cepat | `:domain`, `:core:designsystem`, `:core:common` |
| **`:feature:vehicle`** | Pemilihan Brand & Database Kendaraan (Asia, Eropa, Amerika) | `:domain`, `:core:designsystem`, `:core:common` |
| **`:feature:diagnosis`**| Tab Diagnosa: Baca DTC, Hapus DTC, Live Data Sensor Stream | `:domain`, `:core:designsystem`, `:core:common` |
| **`:feature:vin_scanner`**| CameraX Viewfinder & OCR Scanner Nomor Rangka Kendaraan | `:domain`, `:core:designsystem`, `:core:common` |
| **`:feature:bluetooth`**| Antarmuka Pemindaian & Pemasangan Adaptor EasyDiag | `:domain`, `:core:designsystem`, `:core:common` |
| **`:feature:settings`** | Pengaturan Unit Metrik, Nonaktifkan Reminder, Path Storage | `:domain`, `:core:designsystem`, `:core:common` |
| **`:feature:reports`** | Manajemen & Ekspor Laporan Diagnosa PDF | `:domain`, `:core:designsystem`, `:core:common` |
| **`:feature:history`** | Pencarian Riwayat Servis & Hasil Pengecekan Kendaraan | `:domain`, `:core:designsystem`, `:core:common` |
