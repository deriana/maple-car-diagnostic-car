# 📑 API & REPOSITORY CONTRACT DOCUMENTATION

Dokumen ini mendokumentasikan antarmuka pemrograman (API) dan kontrak Use Case yang digunakan oleh lapisan Presentasi dan Domain.

---

## 1. Domain Use Cases

### `ReadDtcUseCase`
* **Package:** `com.x431pro3s.domain.usecase`
* **Deskripsi:** Membaca kode kerusakan diagnostik (*DTC - Diagnostic Trouble Codes*) dari modul kontrol kendaraan yang sedang aktif.
* **Signature:** `suspend operator fun invoke(): Result<List<DiagnosticTroubleCode>>`

### `ClearDtcUseCase`
* **Package:** `com.x431pro3s.domain.usecase`
* **Deskripsi:** Mengirimkan perintah penghapusan DTC (UDS Service 0x14 / 0x04) ke ECU mobil untuk mereset lampu indikator kerusakan mesin (*Check Engine*).
* **Signature:** `suspend operator fun invoke(): Result<Boolean>`

### `ObserveLiveDataUseCase`
* **Package:** `com.x431pro3s.domain.usecase`
* **Deskripsi:** Mengalirkan data sensor parameter (*PID*) secara real-time melalui Kotlin Flow.
* **Signature:** `operator fun invoke(): Flow<List<LiveSensorStream>>`

### `ConnectAdapterUseCase`
* **Package:** `com.x431pro3s.domain.usecase`
* **Deskripsi:** Menginisialisasi koneksi nirkabel Bluetooth SPP ke adaptor EasyDiag OBD2 berdasarkan alamat MAC.
* **Signature:** `suspend operator fun invoke(device: AdapterDevice): Result<Boolean>`

### `ValidateVinFormatUseCase`
* **Package:** `com.x431pro3s.domain.usecase`
* **Deskripsi:** Memverifikasi format Nomor Rangka Kendaraan (VIN) 17 karakter menurut standar ISO 3779 (mengecualikan karakter ilegal I, O, Q).
* **Signature:** `operator fun invoke(vin: String): Boolean`

---

## 2. Repository Interfaces

### `IVehicleRepository`
```kotlin
interface IVehicleRepository {
    fun getInstalledBrands(): Flow<List<VehicleBrand>>
    suspend fun getModelsForBrand(brandId: String, version: String): List<VehicleModel>
    suspend fun getSystemsForModel(modelId: String): List<EcuSystemInfo>
    suspend fun loadBrandMetadata(brandId: String, version: String): Result<Boolean>
}
```

### `IDiagnosticRepository`
```kotlin
interface IDiagnosticRepository {
    val sessionState: Flow<DiagnosticSessionState>
    suspend fun startDiagnosticSession(brand: VehicleBrand, version: String, systemId: String): Result<Boolean>
    suspend fun readDtcCodes(): Result<List<DiagnosticTroubleCode>>
    suspend fun clearDtcCodes(): Result<Boolean>
    fun observeLiveSensorStream(): Flow<List<LiveSensorStream>>
    suspend fun executeActuationTest(itemId: String, action: String): Result<Boolean>
    suspend fun executeSpecialFunction(itemId: String, parameters: Map<String, String>): Result<String>
    suspend fun stopDiagnosticSession()
}
```
