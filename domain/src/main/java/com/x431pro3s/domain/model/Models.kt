package com.x431pro3s.domain.model

/**
 * Diagnostic Trouble Code (DTC) representation.
 */
data class DiagnosticTroubleCode(
    val code: String,
    val description: String,
    val system: String,
    val status: DtcStatus = DtcStatus.ACTIVE,
    val freezeFrameAvailable: Boolean = false
)

enum class DtcStatus {
    ACTIVE,
    PENDING,
    HISTORICAL,
    PERMANENT
}

/**
 * Live sensor telemetry parameter stream.
 */
data class LiveSensorStream(
    val id: String,
    val name: String,
    val value: String,
    val unit: String,
    val minValue: Float? = null,
    val maxValue: Float? = null,
    val isSelectedForGraph: Boolean = false
)

/**
 * Vehicle Brand catalog entity (e.g., Toyota, Honda, BMW).
 */
data class VehicleBrand(
    val id: String,
    val name: String,
    val region: VehicleRegion,
    val iconPath: String? = null,
    val installedVersions: List<String> = emptyList(),
    val latestVersion: String? = null
)

enum class VehicleRegion {
    ASIA,
    EUROPE,
    AMERICA,
    CHINA,
    HEAVY_DUTY
}

/**
 * Vehicle Model entity.
 */
data class VehicleModel(
    val id: String,
    val brandId: String,
    val name: String,
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val systemIds: List<String> = emptyList()
)

/**
 * Electronic Control Unit (ECU) system information.
 */
data class EcuSystemInfo(
    val id: String,
    val systemName: String,
    val ecuHardwareNumber: String,
    val ecuSoftwareNumber: String,
    val vin: String? = null,
    val calibrationId: String? = null
)

/**
 * Actuator test command item.
 */
data class ActuationTestItem(
    val id: String,
    val name: String,
    val status: ActuationStatus = ActuationStatus.IDLE,
    val availableActions: List<String> = listOf("START", "STOP")
)

enum class ActuationStatus {
    IDLE,
    RUNNING,
    COMPLETED,
    FAILED
}

/**
 * Special Function (Reset/Adaptation) item.
 */
data class SpecialFunctionItem(
    val id: String,
    val name: String,
    val category: SpecialFunctionCategory,
    val description: String
)

enum class SpecialFunctionCategory {
    OIL_RESET,
    EPB_BRAKE,
    SAS_STEERING,
    BMS_BATTERY,
    DPF_REGENERATION,
    THROTTLE_RELEARN,
    TPMS_RESET,
    INJECTOR_CODING,
    OTHER
}

/**
 * Physical Diagnostic Hardware Adapter (EasyDiag / DBSCar / SmartBox).
 */
data class AdapterDevice(
    val address: String,
    val name: String,
    val serialNumber: String,
    val connectionType: AdapterConnectionType = AdapterConnectionType.BLUETOOTH_SPP,
    val isPaired: Boolean = false,
    val isConnected: Boolean = false,
    val signalStrengthRssi: Int = 0
)

enum class AdapterConnectionType {
    BLUETOOTH_SPP,
    BLUETOOTH_LE,
    USB_SERIAL
}

/**
 * Diagnostic Session State.
 */
sealed interface DiagnosticSessionState {
    data object Idle : DiagnosticSessionState
    data class Connecting(val message: String) : DiagnosticSessionState
    data class Connected(val adapter: AdapterDevice) : DiagnosticSessionState
    data class InDiagnostic(val brand: VehicleBrand, val system: String) : DiagnosticSessionState
    data class Error(val errorMessage: String, val errorCode: Int? = null) : DiagnosticSessionState
}

/**
 * Diagnostic Report.
 */
data class DiagnosticReport(
    val id: String,
    val timestamp: Long,
    val vehicleVin: String,
    val vehicleBrand: String,
    val vehicleModel: String,
    val odometerKm: Int? = null,
    val dtcs: List<DiagnosticTroubleCode>,
    val notes: String = "",
    val pdfExportPath: String? = null
)
