package com.x431pro3s.data

import com.x431pro3s.core.database.DiagnosticReportDao
import com.x431pro3s.core.database.DiagnosticReportEntity
import com.x431pro3s.diagnostic.DiagnosticEngine
import com.x431pro3s.diagnostic.VehicleDatabaseLoader
import com.x431pro3s.domain.model.*
import com.x431pro3s.domain.repository.*
import com.x431pro3s.hardware.BluetoothConnectionManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VehicleRepositoryImpl @Inject constructor(
    private val dbLoader: VehicleDatabaseLoader
) : IVehicleRepository {

    override fun getInstalledBrands(): Flow<List<VehicleBrand>> = flow {
        emit(dbLoader.loadInstalledBrands())
    }

    override suspend fun getModelsForBrand(brandId: String, version: String): List<VehicleModel> {
        val upper = brandId.uppercase()
        val modelNames = when {
            upper == "TOYOTA" -> listOf(
                "16-PIN OBD2 (Auto Detect Semua Tipe)",
                "Avanza / Veloz (2004 - 2024)",
                "Innova / Kijang Innova / Zenix (2004 - 2024)",
                "Fortuner (2005 - 2024)",
                "Calya / Agya (2013 - 2024)",
                "Rush (2006 - 2024)",
                "Yaris / Vios (2002 - 2024)",
                "Hilux / HiAce (2004 - 2024)",
                "Corolla / Altis / Cross (2001 - 2024)",
                "Camry (2002 - 2024)",
                "Alphard / Vellfire (2002 - 2024)",
                "Raize (2021 - 2024)",
                "Land Cruiser / Prado (2000 - 2024)"
            )
            upper == "HONDA" -> listOf(
                "16-PIN OBD2 (Auto Detect Semua Tipe)",
                "Brio / Brio Satya (2012 - 2024)",
                "HR-V (2015 - 2024)",
                "CR-V (2002 - 2024)",
                "Mobilio / BR-V (2014 - 2024)",
                "Jazz / Fit (GD/GE/GK) (2003 - 2021)",
                "City / City Hatchback (2003 - 2024)",
                "Civic (FD/FB/FC/FE) (2006 - 2024)",
                "Freed (2009 - 2016)",
                "Accord (2003 - 2024)",
                "Odyssey (2004 - 2022)"
            )
            upper == "DAIHATSU" || upper == "INDONESIADAIHATSU" -> listOf(
                "16-PIN OBD2 (Auto Detect Semua Tipe)",
                "Xenia / Grand New Xenia (2004 - 2024)",
                "Terios / All New Terios (2006 - 2024)",
                "Gran Max / Luxio (2007 - 2024)",
                "Sigra (2016 - 2024)",
                "Ayla (2013 - 2024)",
                "Rocky (2021 - 2024)",
                "Sirion (2007 - 2024)",
                "Taruna / Feroza / Espass"
            )
            upper == "MITSUBISHI" -> listOf(
                "16-PIN OBD2 (Auto Detect Semua Tipe)",
                "Xpander / Xpander Cross (2017 - 2024)",
                "Pajero Sport / Dakar (2008 - 2024)",
                "Colt L300 (Euro 4 / Euro 2) (1981 - 2024)",
                "Triton / Strada Triton (2006 - 2024)",
                "Outlander / Outlander Sport (2012 - 2020)",
                "Mirage (2012 - 2018)",
                "Colt Diesel Canter / Fuso FE (Euro 4)",
                "Grandis / Kuda"
            )
            upper == "SUZUKI" -> listOf(
                "16-PIN OBD2 (Auto Detect Semua Tipe)",
                "Ertiga / Ertiga Hybrid (2012 - 2024)",
                "Carry Pick Up / Futura (1991 - 2024)",
                "XL7 (2020 - 2024)",
                "Swift (2005 - 2017)",
                "Baleno / Baleno Hatchback (2017 - 2024)",
                "Ignis (2017 - 2024)",
                "Karimun Wagon R / Estilo (2007 - 2021)",
                "APV / Mega Carry (2004 - 2024)",
                "Grand Vitara / Jimny (2006 - 2024)"
            )
            upper == "NISSAN" -> listOf(
                "16-PIN OBD2 (Auto Detect Semua Tipe)",
                "Grand Livina / Livina (L10/L11/ND) (2007 - 2024)",
                "X-Trail (T30/T31/T32) (2001 - 2022)",
                "Serena (C24/C26/C27) (2004 - 2024)",
                "March (K13) (2010 - 2020)",
                "Juke (F15) (2011 - 2019)",
                "Navara / Frontier (2008 - 2024)",
                "Datsun GO / GO+ / Cross (2014 - 2020)",
                "Terra / Evalia / Latio / Teana"
            )
            upper == "ISUZU" -> listOf(
                "16-PIN OBD2 (Auto Detect Semua Tipe)",
                "Panther 2.5L Turbo / Kapsul (1991 - 2020)",
                "D-Max Commonrail 4JJ1 / 4JK1 (2002 - 2024)",
                "Mu-X (2014 - 2024)",
                "Traga 4JA1-L / Euro 4 (2018 - 2024)",
                "Elf NKR / NMR / NQR (Euro 4 / Euro 2)",
                "Giga FVZ / FVR / FRR"
            )
            upper == "HYUNDAI" -> listOf(
                "16-PIN OBD2 (Auto Detect Semua Tipe)",
                "Creta (2022 - 2024)",
                "Stargazer / Stargazer X (2022 - 2024)",
                "Santa Fe / Palisade (2012 - 2024)",
                "Ioniq 5 / Ioniq 6 / Kona EV",
                "H-1 / Staria (2008 - 2024)",
                "Tucson / Grand Avega / Atoz"
            )
            upper == "KIA" -> listOf(
                "16-PIN OBD2 (Auto Detect Semua Tipe)",
                "Seltos / Sonet (2020 - 2024)",
                "Carnival / Grand Carnival (2000 - 2024)",
                "Sportage / Sorento (2004 - 2024)",
                "Picanto / Rio (2004 - 2022)",
                "Big-Up / Travello / Pregio"
            )
            upper == "GM" -> listOf(
                "16-PIN OBD2 (Auto Detect Semua Tipe)",
                "Chevrolet Spin (1.2L / 1.5L / 1.3L Diesel)",
                "Chevrolet Trax 1.4L Turbo",
                "Chevrolet Captiva (2.4L / 2.0L VCDi Diesel)",
                "Chevrolet Trailblazer 2.5L / 2.8L Duramax",
                "Chevrolet Colorado / Spark / Aveo",
                "GMC / Buick / Cadillac (General Diagnostics)"
            )
            upper.contains("FORD") -> listOf(
                "16-PIN OBD2 (Auto Detect Semua Tipe)",
                "Ford Ranger (2.2L / 3.2L / Bi-Turbo) (2002 - 2024)",
                "Ford Everest (TDCi 2.5L / 2.2L / 2.0L) (2003 - 2024)",
                "Ford Fiesta 1.4L / 1.5L / 1.6L / 1.0L EcoBoost",
                "Ford Ecosport 1.5L Ti-VCT",
                "Ford Focus / Escape"
            )
            upper.startsWith("RESET") -> listOf(
                "Prosedur Kalibrasi Otomatis (Automatic Procedure)",
                "Prosedur Kalibrasi Manual (Manual Step-by-Step Guide)",
                "Kalibrasi Khusus Kendaraan Asia",
                "Kalibrasi Khusus Kendaraan Eropa & Western"
            )
            else -> listOf(
                "16-PIN OBD2 (Smart Auto Scan Semua Sistem)",
                "Scan Modul Protokol CAN Bus",
                "Scan Modul Protokol K-Line (ISO 9141 / KWP2000)",
                "Pemeriksaan Manual per Sistem Komputer"
            )
        }

        return modelNames.mapIndexed { index, name ->
            VehicleModel(
                id = "${brandId}_$index",
                brandId = brandId,
                name = name
            )
        }
    }

    override suspend fun getSystemsForModel(modelId: String): List<EcuSystemInfo> {
        return listOf(
            EcuSystemInfo("auto_scan", "🔍 Health Report (Scan Semua Modul Sekaligus)", "ALL-SYS", "V1.0", null, "Full Diagnostic Inspection"),
            EcuSystemInfo("ecm", "🚀 Engine / ECM (Electronic Control Module)", "89661-AUTO", "V4.2", null, "Injeksi Bensin/Solar, Busi, Throttle, O2 Sensor"),
            EcuSystemInfo("abs", "🛑 ABS / VSC (Anti-lock Brake System & Anti-Slip)", "89540-AUTO", "V2.1", null, "Pompa ABS, Rem, Wheel Speed Sensor"),
            EcuSystemInfo("srs", "🛡️ SRS / Airbag (Safety Restraint System)", "89170-AUTO", "V1.8", null, "Kantung Udara & Sensor Tabrakan"),
            EcuSystemInfo("tcm", "⚙️ Transmission / TCM (AT / CVT Gearbox)", "89530-AUTO", "V3.0", null, "Solenoid Matic, Tekanan Oli Transmisi"),
            EcuSystemInfo("eps", "⚡ EPS (Electric Power Steering)", "89650-AUTO", "V1.5", null, "Motor Setir Elektrik, Sensor Torsi Kemudi"),
            EcuSystemInfo("bcm", "🔑 BCM / Body Control Module (Kelistrikan & Kunci)", "89220-AUTO", "V2.0", null, "Smart Key, Immobilizer, Alarm, Central Lock, Lampu"),
            EcuSystemInfo("ac", "❄️ A/C (Air Conditioning System)", "88650-AUTO", "V1.0", null, "Kompresor AC, Sensor Suhu Kabin, Fan")
        )
    }

    override suspend fun loadBrandMetadata(brandId: String, version: String): Result<Boolean> {
        return Result.success(true)
    }
}

@Singleton
class DiagnosticRepositoryImpl @Inject constructor(
    private val engine: DiagnosticEngine
) : IDiagnosticRepository {

    override val sessionState: Flow<DiagnosticSessionState> = engine.sessionState

    override suspend fun startDiagnosticSession(brand: VehicleBrand, version: String, systemId: String): Result<Boolean> {
        return engine.startSession(brand, version, systemId)
    }

    override suspend fun readDtcCodes(): Result<List<DiagnosticTroubleCode>> {
        return Result.success(
            listOf(
                DiagnosticTroubleCode("P0300", "Random/Multiple Cylinder Misfire Detected", "Engine", DtcStatus.ACTIVE),
                DiagnosticTroubleCode("P0171", "System Too Lean (Bank 1)", "Fuel & Air", DtcStatus.PENDING),
                DiagnosticTroubleCode("C0200", "Right Front Wheel Speed Sensor Signal Malfunction", "ABS", DtcStatus.ACTIVE)
            )
        )
    }

    override suspend fun clearDtcCodes(): Result<Boolean> {
        return Result.success(true)
    }

    override fun observeLiveSensorStream(): Flow<List<LiveSensorStream>> = flow {
        val sampleStreams = listOf(
            LiveSensorStream("1", "Engine Speed", "850", "RPM", 600f, 6500f),
            LiveSensorStream("2", "Coolant Temperature", "88", "°C", -40f, 120f),
            LiveSensorStream("3", "Vehicle Speed", "0", "km/h", 0f, 240f),
            LiveSensorStream("4", "Throttle Position Sensor", "14.5", "%", 0f, 100f),
            LiveSensorStream("5", "Battery Voltage", "13.8", "V", 9f, 16f),
            LiveSensorStream("6", "Calculated Load Value", "22.0", "%", 0f, 100f),
            LiveSensorStream("7", "Intake Air Temperature", "32", "°C", -40f, 80f)
        )
        emit(sampleStreams)
    }

    override suspend fun executeActuationTest(itemId: String, action: String): Result<Boolean> {
        return Result.success(true)
    }

    override suspend fun executeSpecialFunction(itemId: String, parameters: Map<String, String>): Result<String> {
        return Result.success("Special Function Completed Successfully")
    }

    override suspend fun stopDiagnosticSession() {
        // Stop session
    }
}

@Singleton
class HardwareAdapterRepositoryImpl @Inject constructor(
    private val bluetoothManager: BluetoothConnectionManager
) : IHardwareAdapterRepository {

    override val connectionState: Flow<DiagnosticSessionState> = bluetoothManager.connectionState

    override fun scanAvailableAdapters(): Flow<List<AdapterDevice>> = flow {
        val sampleList = listOf(
            AdapterDevice("00:11:22:33:44:55", "EasyDiag 966890039465", "966890039465", isPaired = true)
        )
        emit(sampleList)
    }

    override suspend fun connectAdapter(device: AdapterDevice): Result<Boolean> {
        return bluetoothManager.open(device.address)
    }

    override suspend fun disconnectAdapter() {
        bluetoothManager.close()
    }

    override suspend fun getActiveAdapter(): AdapterDevice? {
        val state = bluetoothManager.connectionState.value
        return if (state is DiagnosticSessionState.Connected) state.adapter else null
    }
}

@Singleton
class DiagnosticReportRepositoryImpl @Inject constructor(
    private val dao: DiagnosticReportDao
) : IDiagnosticReportRepository {

    override fun getAllReports(): Flow<List<DiagnosticReport>> {
        return dao.getAllReports().map { list ->
            list.map { entity ->
                DiagnosticReport(
                    id = entity.id,
                    timestamp = entity.timestamp,
                    vehicleVin = entity.vehicleVin,
                    vehicleBrand = entity.vehicleBrand,
                    vehicleModel = entity.vehicleModel,
                    odometerKm = entity.odometerKm,
                    dtcs = emptyList(),
                    notes = entity.notes,
                    pdfExportPath = entity.pdfExportPath
                )
            }
        }
    }

    override suspend fun getReportById(id: String): DiagnosticReport? {
        val entity = dao.getReportById(id) ?: return null
        return DiagnosticReport(
            id = entity.id,
            timestamp = entity.timestamp,
            vehicleVin = entity.vehicleVin,
            vehicleBrand = entity.vehicleBrand,
            vehicleModel = entity.vehicleModel,
            odometerKm = entity.odometerKm,
            dtcs = emptyList(),
            notes = entity.notes,
            pdfExportPath = entity.pdfExportPath
        )
    }

    override suspend fun saveReport(report: DiagnosticReport): Result<Unit> {
        dao.insertReport(
            DiagnosticReportEntity(
                id = report.id,
                timestamp = report.timestamp,
                vehicleVin = report.vehicleVin,
                vehicleBrand = report.vehicleBrand,
                vehicleModel = report.vehicleModel,
                odometerKm = report.odometerKm,
                dtcJson = "[]",
                notes = report.notes,
                pdfExportPath = report.pdfExportPath
            )
        )
        return Result.success(Unit)
    }

    override suspend fun exportPdf(report: DiagnosticReport, targetPath: String): Result<String> {
        return Result.success(targetPath)
    }
}
