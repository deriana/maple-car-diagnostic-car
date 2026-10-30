package com.x431pro3s.domain.repository

import com.x431pro3s.domain.model.*
import kotlinx.coroutines.flow.Flow

interface IVehicleRepository {
    fun getInstalledBrands(): Flow<List<VehicleBrand>>
    suspend fun getModelsForBrand(brandId: String, version: String): List<VehicleModel>
    suspend fun getSystemsForModel(modelId: String): List<EcuSystemInfo>
    suspend fun loadBrandMetadata(brandId: String, version: String): Result<Boolean>
}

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

interface IHardwareAdapterRepository {
    val connectionState: Flow<DiagnosticSessionState>
    fun scanAvailableAdapters(): Flow<List<AdapterDevice>>
    suspend fun connectAdapter(device: AdapterDevice): Result<Boolean>
    suspend fun disconnectAdapter()
    suspend fun getActiveAdapter(): AdapterDevice?
}

interface ISecurityLicenseRepository {
    suspend fun validateHardwareLicense(serialNumber: String, brandId: String): Result<Boolean>
    suspend fun getDeviceSerialNumber(): String
    suspend fun isOfflineLicenseValid(serialNumber: String): Boolean
}

interface IDiagnosticReportRepository {
    fun getAllReports(): Flow<List<DiagnosticReport>>
    suspend fun getReportById(id: String): DiagnosticReport?
    suspend fun saveReport(report: DiagnosticReport): Result<Unit>
    suspend fun exportPdf(report: DiagnosticReport, targetPath: String): Result<String>
}
