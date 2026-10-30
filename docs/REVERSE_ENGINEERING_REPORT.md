# 🔬 REVERSE ENGINEERING REPORT — X-431 PRO3S CONSOLIDATION
**Author:** Senior Automotive Diagnostic Systems & Android Architect  
**Methodology:** REA (Reverse Engineer Anything) Framework  
**Scope:** 4 Android APKs, Native Libraries, CNLAUNCH Vehicle Database, and Hardware Protocols  

---

## 1. Executive Summary
Sistem diagnostik otomotif Launch X-431 PRO3S sebelumnya terpecah menjadi 4 APK independen yang berkomunikasi melalui Android IPC (Intents, Broadcasts, dan Bound Services) serta berkas pada shared storage (`/sdcard/cnlaunch/`).

Tujuan proyek ini adalah mengkonsolidasikan keempat komponen tersebut menjadi **Satu Aplikasi Android Native Berbasis Kotlin** dengan Clean Architecture, membuang overhead IPC lintas-proses, meningkatkan kestabilan komunikasi hardware OBD2, serta mempertahankan 100% kompatibilitas dengan database kendaraan dan adaptor dongle EasyDiag/DBSCar yang sah.

---

## 2. Inventarisasi dan Karakteristik 4 APK Lama

### A. `XPRO-3S_11.027_HD_V.apk` (Main Diagnostic Application)
* **Package Name:** `com.cnlaunch.x431.pro3S`
* **Target / Min SDK:** Min SDK 14 (Android 4.0), Target SDK 22 (Android 5.1)
* **Ukuran & Kompleksitas:** 60.7 MB, 9.374 Class Java.
* **Komponen Kunci:**
  * Application: `com.cnlaunch.x431pro.activity.GDApplication`
  * Main Activities: `MainActivity`, `DiagnoseActivity`, `BluetoothActivity`, `SettingActivity`, `UpgradeActivity`
  * Diagnostic Controllers: `DiagnoseBusiness`, `DiagnoseLogicBusiness`, `DiagnoseUIDataBusiness`
  * Hardware Interface: `com.cnlaunch.physics.*`
* **Native Libraries (`lib/armeabi/`):**
  * `libStdBusiness.so`: Engine diagnostik inti, memuat library kendaraan (`loadSoList`), memproses buffer perintah diagnostik (`feedbackCommand`, `feedbackUICommand`).
  * `libSEARCHID.so`: Algoritma penentuan nomor seri hardware.
  * `libLICENSE.so`: Pembuat dan pembaca token lisensi.
  * `libserial_port.so`: Driver komunikasi serial TTY.
  * `libx431file.so`: Parser format berkas LSX / biner riwayat diagnosa.
* **Kelemahan Arsitektur Lama:**
  * Menggunakan *God Classes* (`DiagnoseBusiness` > 1.000 baris dengan ratusan switch-case string).
  * Komponen UI, thread background, dan parsing data biner tercampur dalam Activity tunggal.

### B. `DPULinkManagerServices_V1_00_019_EN.apk` (Hardware Communication HAL)
* **Package Name:** `com.cnlaunch.dpulinkmanager`
* **Target / Min SDK:** Min SDK 14, Target SDK 22
* **Ukuran:** 934 KB, 628 Class Java.
* **Komponen Kunci:**
  * Background Service: `DPULinkManagerService` (persistent background service).
  * Receiver: `BootServiceBroadcastReceiver` (`android.intent.action.BOOT_COMPLETED`).
  * Bluetooth Engine: `BluetoothManager`, `BluetoothBLEManager`, `BluetoothLeScannerManager`, `BluetoothListenerThread`.
* **Protokol Hardware (EasyDiag / DBSCar):**
  * Bluetooth Classic SPP: RFCOMM Socket UUID `00001101-0000-1000-8000-00805F9B34FB`.
  * Serial Port Driver: `/dev/ttyHS*` atau `/dev/ttyS*` dengan baud rate adaptif (115200 / 38400) via JNI `libserial_port.so`.
  * Framing Paket DPU: Header sinkronisasi biner (`0x55 0xAA` / packet length / command / payload / checksum).

### C. `DiagBaseService_App_V1_00_006_EN.apk` (Security & License Core)
* **Package Name:** `com.cnlaunch.DiagBaseService`
* **Target / Min SDK:** Min SDK 14, Target SDK 22
* **Ukuran:** 1.8 MB, 807 Class Java.
* **Komponen Kunci:**
  * Service: `com.cnlaunch.Service.DIAGBASESERVICE`
  * Security Assets: `sec_auth_l3.xml`, `sec_security.lic`, `sec_certificates.pem`, `sec_ncdkeys.xml`.
  * Provider Kriptografi: Menggunakan IAIK Crypto Toolkit (X.509, RSA FIPS).
* **Fungsi Otorisasi:**
  * Memvalidasi keabsahan token diagnosa terhadap kunci publik Launch.
  * Memberikan izin eksekusi ke `libDIAG.so` di folder kendaraan.

### D. `VIN_RECOGNITION_APP_V1_01_005_EN.apk` (VIN Scanner OCR)
* **Package Name:** `com.cnlaunch.x431pro.scanner.vin`
* **Ukuran:** 6.4 MB, 860 Class Java.
* **Komponen Kunci:**
  * Activity: `CaptureActivity` (Camera preview & ROI bounding box).
  * Native OCR Engine: `libAndroidSmartVisionOcr.so` dan `libVinParseEngine.so`.
  * Validasi VIN: Format 17 karakter ISO 3779 (WMI, VDS, VIS, Checksum mod-11).

---

## 3. Analisis Database Kendaraan (`cnlaunch`)
Struktur basis data di `/sdcard/cnlaunch/X431Pro3S/<SERIAL_NO>/DIAGNOSTIC/VEHICLES/<BRAND>/<VERSION>/`:
* **`MENU.BIN` & `CARNAME.BIN`**: Menyimpan pohon hierarki sistem mobil (Mesin, Transmisi, ABS, Body, Infotainment).
* **`libDIAG.so` & `libSTD.so`**: Kode native compiled C/C++ yang di-load secara dinamis via `dlopen()` oleh `libStdBusiness.so`. Berisi state machine protokol diagnostik (ISO 15765 CAN, ISO 14230 KWP2000, ISO 9141-2, SAE J1850).
* **`LICENSE.BIN` & `LICENSE.DAT`**: Berkas tanda tangan digital yang diverifikasi oleh `libLICENSE.so` menggunakan hardware serial number dongle (`966890039465`).

---

## 4. Matriks Komunikasi Inter-APK vs Arsitektur Konsolidasi Baru

| Fungsi | Sistem Lama (4 APK) | Sistem Baru Terkonsolidasi (1 APK) |
| :--- | :--- | :--- |
| **Koneksi Dongle OBD2** | IPC Intent/Binder ke `com.cnlaunch.dpulinkmanager` | Modul internal `:hardware:bluetooth` via Coroutines & Kotlin Flow |
| **Validasi Lisensi** | Bound Service IPC ke `com.cnlaunch.DiagBaseService` | Modul internal `:security:license` dengan injeksi Hilt Singleton |
| **Scan VIN Mobil** | Implicit Intent `startActivityForResult` ke package VIN scanner | Modul internal `:feature:vin_scanner` menggunakan Jetpack CameraX |
| **Diagnosa & Live Data** | UI monolith Activity memanggil `libStdBusiness.so` | Clean Architecture: UI (Compose) -> ViewModel -> UseCase -> Repository -> NativeBridge |

---

## 5. Keputusan Teknis untuk Rewrite Kotlin
1. **Minimum SDK dinaikkan dari API 14 ke API 24 (Android 7.0)**:
   * Menjamin dukungan penuh Java 8+ desugaring, Kotlin Coroutines, Jetpack Compose, CameraX, dan BLE modern.
   * Tetap mendukung tablet-tablet bengkel yang beroperasi pada Android 7 hingga Android 14+.
2. **Kompilasi Multi-Module Gradle Kotlin DSL (`build.gradle.kts`)**:
   * Memisahkan `core`, `domain`, `data`, `feature`, `hardware`, `diagnostic`, dan `security` tanpa circular dependency.
3. **Penyimpanan Native Library**:
   * Menempatkan library armeabi / arm64-v8a di folder `jniLibs/` yang terpusat dengan wrapper JNI Kotlin yang aman (*null-safety* dan exception handling).
