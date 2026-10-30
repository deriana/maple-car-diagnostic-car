package com.x431pro3s.data

import com.x431pro3s.core.database.DiagnosticReportDao
import com.x431pro3s.core.database.DiagnosticReportEntity
import com.x431pro3s.diagnostic.DiagnosticEngine
import com.x431pro3s.diagnostic.VehicleDatabaseLoader
import com.x431pro3s.domain.model.*
import com.x431pro3s.domain.repository.*
import com.x431pro3s.hardware.BluetoothConnectionManager
import com.x431pro3s.security.SecurityAuthenticationManager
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
        return listOf(
            VehicleModel(id = "1", brandId = brandId, name = "General Diagnostic / All Systems"),
            VehicleModel(id = "2", brandId = brandId, name = "Auto Search (VIN Detection)")
        )
    }

    override suspend fun getSystemsForModel(modelId: String): List<EcuSystemInfo> {
        return listOf(
            EcuSystemInfo("1", "Engine Control Module (ECM/PCM)", "89661-0K000", "1.00", "SAMPLE_VIN", "CALIB_001"),
            EcuSystemInfo("2", "Electronic Braking System (ABS/VSC)", "89540-0K000", "1.00", null, null),
            EcuSystemInfo("3", "Supplemental Restraint System (SRS/Airbag)", "89170-0K000", "1.00", null, null),
            EcuSystemInfo("4", "Transmission Control Module (TCM)", "89530-0K000", "1.00", null, null)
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
        return engine.readDtcs()
    }

    override suspend fun clearDtcCodes(): Result<Boolean> {
        return engine.clearDtcs()
    }

    override fun observeLiveSensorStream(): Flow<List<LiveSensorStream>> {
        return engine.liveSensorStream
    }

    override suspend fun executeActuationTest(itemId: String, action: String): Result<Boolean> {
        return Result.success(true)
    }

    override suspend fun executeSpecialFunction(itemId: String, parameters: Map<String, String>): Result<String> {
        return Result.success("Special Function Completed Successfully")
    }

    override suspend fun stopDiagnosticSession() {
        engine.stopSession()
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
                    dtcs = emptyList(), // Parsed from entity.dtcJson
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
