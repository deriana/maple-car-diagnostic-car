# 📐 CLEAN ARCHITECTURE & SYSTEM DESIGN SPECIFICATION
**Project:** X431Pro3S (Unified Android Diagnostic Platform)  
**Package:** `com.x431pro3s`  
**Pattern:** Clean Architecture + MVVM + Modular Gradle  

---

## 1. Modular Hierarchy & Dependency Graph

```mermaid
graph TD
    App[":app"] --> FeatureDash[":feature:dashboard"]
    App --> FeatureDiag[":feature:diagnosis"]
    App --> FeatureVeh[":feature:vehicle"]
    App --> FeatureEcu[":feature:ecu"]
    App --> FeatureDtc[":feature:dtc"]
    App --> FeatureLive[":feature:livedata"]
    App --> FeatureFreeze[":feature:freeze_frame"]
    App --> FeatureAct[":feature:actuation"]
    App --> FeatureSpec[":feature:special_functions"]
    App --> FeatureVin[":feature:vin_scanner"]
    App --> FeatureBt[":feature:bluetooth"]
    App --> FeatureRep[":feature:reports"]
    App --> FeatureHist[":feature:history"]
    App --> FeatureSet[":feature:settings"]

    FeatureDash --> Domain[":domain"]
    FeatureDiag --> Domain
    FeatureVeh --> Domain
    FeatureEcu --> Domain
    FeatureDtc --> Domain
    FeatureLive --> Domain
    FeatureVin --> Domain
    FeatureBt --> Domain
    FeatureRep --> Domain

    FeatureDash --> DesignSystem[":core:designsystem"]
    FeatureDiag --> DesignSystem
    FeatureVeh --> DesignSystem

    Data[":data"] --> Domain
    Data --> Diagnostic[":diagnostic"]
    Data --> Hardware[":hardware"]
    Data --> Security[":security"]
    Data --> Database[":core:database"]
    Data --> Common[":core:common"]

    Diagnostic --> Hardware
    Diagnostic --> Security
    Hardware --> Common
    Security --> Common

    App --> Data
```

---

## 2. Layer Responsibilities

### A. Presentation Layer (`:feature:*` & `:app`)
* **Framework:** Jetpack Compose UI with Material 3.
* **Component:** `Screen`, `ViewModel`, `UiState` (sealed interface), `UiEvent` (sealed interface).
* **State Management:** `StateFlow` dan Coroutines `viewModelScope`.
* **Tablet Adaptive UI:** Mendukung mode layar lebar (Master-Detail layout) untuk memudahkan teknisi melihat list DTC di sebelah kiri dan detail/freeze-frame di sebelah kanan secara simultan.

### B. Domain Layer (`:domain`)
* **Karakteristik:** Murni Kotlin (Pure Kotlin), bebas dari dependency Android framework apa pun.
* **Komponen:**
  * **Entities / Models:** `DiagnosticTroubleCode`, `LiveSensorStream`, `VehicleBrand`, `VehicleModel`, `EcuSystemInfo`, `DiagnosticReport`, `AdapterDevice`.
  * **Use Cases:**
    * `ConnectAdapterUseCase`
    * `ScanDtcUseCase`
    * `ClearDtcUseCase`
    * `StreamLiveDataUseCase`
    * `ExecuteActuationTestUseCase`
    * `ScanVinFromCameraUseCase`
    * `ExportDiagnosticReportPdfUseCase`
  * **Repository Interfaces:**
    * `VehicleRepository`
    * `DiagnosticRepository`
    * `HardwareAdapterRepository`
    * `SecurityLicenseRepository`
    * `DiagnosticReportRepository`

### C. Data Layer (`:data`, `:core:database`, `:core:network`)
* Mengimplementasikan repository interface yang didefinisikan di domain.
* Mengelola sumber data lokal (Room database untuk riwayat scan dan laporan) dan database file kendaraan (`cnlaunch/X431Pro3S/...`).
* Menghubungkan engine diagnostik native dengan domain model menggunakan Mapper.

### D. Diagnostic Engine Layer (`:diagnostic`)
* Bertindak sebagai pengendali protokol diagnostik kendaraan (ISO 15765-4 CAN, ISO 14230 KWP2000, ISO 9141-2).
* Mengelola sesi diagnostik aktif (`DiagnosticSessionManager`).
* Mengontrol JNI native bridge (`NativeDynamicDepot`, `NativeStdJni`, `NativeDiagnoseBridge`).

### E. Hardware Communication HAL (`:hardware`)
* Mengintegrasikan fungsi lama `DPULinkManagerServices`.
* Mendukung Bluetooth Classic SPP (RFCOMM) dan Bluetooth Low Energy (BLE).
* Menyediakan buffer streaming asinkron (`Flow<ByteArray>`).
* Mendeteksi disconnect nirkabel, timeout transmisi, dan auto-reconnect.

### F. Security & Licensing Layer (`:security`)
* Mengintegrasikan fungsi lama `DiagBaseService`.
* Memverifikasi lisensi offline (`LICENSE.BIN`) terhadap serial number adaptor (`966890039465`).
* Menyimpan sertifikat publik RSA dan kunci keamanan diagnostik.
