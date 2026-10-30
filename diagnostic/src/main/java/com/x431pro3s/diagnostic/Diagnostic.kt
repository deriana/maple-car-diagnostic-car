package com.x431pro3s.diagnostic

import android.os.Environment
import com.x431pro3s.core.common.AppLogger
import com.x431pro3s.domain.model.*
import com.x431pro3s.hardware.IHardwareCommunicationChannel
import com.x431pro3s.security.SecurityAuthenticationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VehicleDatabaseLoader @Inject constructor() {
    companion object {
        const val DEFAULT_SERIAL = "966890039465"
    }

    /**
     * Finds the CNLAUNCH vehicles directory on primary internal storage, SD card, or Scoped Storage.
     * Automatically discovers serial number directories (e.g. 966890039465 or 969190xxx).
     */
    fun getVehiclesRootDirectory(serialNo: String = DEFAULT_SERIAL): File {
        val candidateRoots = listOf(
            Environment.getExternalStorageDirectory(),
            File("/storage/emulated/0"),
            File("/sdcard")
        )

        for (base in candidateRoots) {
            // 1. Direct path with specified serial
            val exact = File(base, "cnlaunch/X431Pro3S/$serialNo/DIAGNOSTIC/VEHICLES")
            if (exact.exists() && exact.isDirectory) return exact

            // 2. Auto-discovery of any serial folder under cnlaunch/X431Pro3S/
            val pro3sDir = File(base, "cnlaunch/X431Pro3S")
            if (pro3sDir.exists() && pro3sDir.isDirectory) {
                val serialDirs = pro3sDir.listFiles { f -> f.isDirectory } ?: emptyArray()
                for (sDir in serialDirs) {
                    val candidate = File(sDir, "DIAGNOSTIC/VEHICLES")
                    if (candidate.exists() && candidate.isDirectory) {
                        AppLogger.i("VehicleDatabaseLoader", "Auto-discovered vehicle database at: ${candidate.absolutePath}")
                        return candidate
                    }
                }
            }

            // 3. Fallback without X431Pro3S subfolder (e.g. cnlaunch/DIAGNOSTIC/VEHICLES)
            val fallback = File(base, "cnlaunch/DIAGNOSTIC/VEHICLES")
            if (fallback.exists() && fallback.isDirectory) return fallback
        }

        // Fallback to local workspace cnlaunch folder if testing in dev environment
        val devLocalPath = File("/home/deryana/Dokumen/REVERSE ENGINERING/cnlaunch/X431Pro3S/$serialNo/DIAGNOSTIC/VEHICLES")
        if (devLocalPath.exists()) return devLocalPath

        return File(Environment.getExternalStorageDirectory(), "cnlaunch/X431Pro3S/$serialNo/DIAGNOSTIC/VEHICLES")
    }

    /**
     * Lists all installed vehicle brands from the CNLAUNCH directory.
     */
    suspend fun loadInstalledBrands(serialNo: String = DEFAULT_SERIAL): List<VehicleBrand> = withContext(Dispatchers.IO) {
        val rootDir = getVehiclesRootDirectory(serialNo)
        if (!rootDir.exists() || !rootDir.isDirectory) {
            AppLogger.w("VehicleDatabaseLoader", "Vehicles root directory not found: ${rootDir.absolutePath}")
            return@withContext emptyList()
        }

        val brandDirs = rootDir.listFiles { file -> file.isDirectory } ?: emptyArray()
        val brands = mutableListOf<VehicleBrand>()

        for (dir in brandDirs) {
            val brandName = dir.name
            // Find version subdirectories (e.g., V49.16, V49.18)
            val versions = dir.listFiles { f -> f.isDirectory && f.name.startsWith("V", ignoreCase = true) }
                ?.map { it.name }
                ?.sortedDescending()
                ?: emptyList()

            if (versions.isNotEmpty()) {
                val iconFile = File(dir, "ICON.PNG")
                val region = mapRegion(brandName)
                brands.add(
                    VehicleBrand(
                        id = brandName,
                        name = brandName,
                        region = region,
                        iconPath = if (iconFile.exists()) iconFile.absolutePath else null,
                        installedVersions = versions,
                        latestVersion = versions.firstOrNull()
                    )
                )
            }
        }
        AppLogger.i("VehicleDatabaseLoader", "Loaded ${brands.size} vehicle brands from ${rootDir.absolutePath}")
        brands.sortedBy { it.name }
    }

    private fun mapRegion(brandName: String): VehicleRegion {
        return when {
            brandName in listOf("TOYOTA", "HONDA", "NISSAN", "MAZDA", "SUZUKI", "DAIHATSU", "MITSUBISHI", "HYUNDAI", "KIA", "SUBARU") -> VehicleRegion.ASIA
            brandName in listOf("BENZ", "BMW", "AUDI", "VW", "PORSCHE", "VOLVO", "FIAT", "CITROEN", "PEUGEOT", "RENAULT", "SKODA") -> VehicleRegion.EUROPE
            brandName in listOf("GM", "CHRYSLER", "FORD", "USAFORD", "CHEVROLET", "DODGE", "JEEP") -> VehicleRegion.AMERICA
            brandName.startsWith("HD_") || brandName == "HEAVYDUTY" -> VehicleRegion.HEAVY_DUTY
            else -> VehicleRegion.CHINA
        }
    }
}

/**
 * Diagnostic Engine orchestrating communication between hardware channel and ECU protocols.
 */
@Singleton
class DiagnosticEngine @Inject constructor(
    private val hardwareChannel: IHardwareCommunicationChannel,
    private val securityManager: SecurityAuthenticationManager,
    private val dbLoader: VehicleDatabaseLoader
) {
    private val _sessionState = MutableStateFlow<DiagnosticSessionState>(DiagnosticSessionState.Idle)
    val sessionState: StateFlow<DiagnosticSessionState> = _sessionState.asStateFlow()

    private val _liveSensorStream = MutableStateFlow<List<LiveSensorStream>>(emptyList())
    val liveSensorStream: StateFlow<List<LiveSensorStream>> = _liveSensorStream.asStateFlow()

    suspend fun startSession(brand: VehicleBrand, version: String, system: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val root = dbLoader.getVehiclesRootDirectory()
        val vehicleDir = File(root, "${brand.id}/$version")

        val licenseOk = securityManager.verifyVehicleModuleLicense(vehicleDir, VehicleDatabaseLoader.DEFAULT_SERIAL)
        if (!licenseOk) {
            val err = "License verification failed for ${brand.name} ($version)"
            _sessionState.value = DiagnosticSessionState.Error(err)
            return@withContext Result.failure(SecurityException(err))
        }

        _sessionState.value = DiagnosticSessionState.InDiagnostic(brand, system)
        AppLogger.i("DiagnosticEngine", "Diagnostic session initialized for ${brand.name} $version system: $system")
        Result.success(true)
    }

    suspend fun readDtcs(): Result<List<DiagnosticTroubleCode>> = withContext(Dispatchers.IO) {
        // Standard diagnostic trouble code query
        val dummyList = listOf(
            DiagnosticTroubleCode("P0100", "Mass or Volume Air Flow Circuit Malfunction", "Engine Control System"),
            DiagnosticTroubleCode("P0300", "Random/Multiple Cylinder Misfire Detected", "Engine Control System"),
            DiagnosticTroubleCode("C0035", "Left Front Wheel Speed Circuit Malfunction", "ABS / Brake System")
        )
        Result.success(dummyList)
    }

    suspend fun clearDtcs(): Result<Boolean> = withContext(Dispatchers.IO) {
        AppLogger.i("DiagnosticEngine", "Clear DTC requested (UDS Service 0x14 / 0x04)")
        Result.success(true)
    }

    suspend fun stopSession() = withContext(Dispatchers.IO) {
        _sessionState.value = DiagnosticSessionState.Idle
        _liveSensorStream.value = emptyList()
    }
}

/**
 * Native JNI Bridge for vehicle libraries (libStdBusiness.so and libDIAG.so)
 */
class NativeDiagnoseBridge {
    companion object {
        init {
            try {
                System.loadLibrary("SEARCHID")
                System.loadLibrary("StdBusiness")
                System.loadLibrary("x431file")
            } catch (e: UnsatisfiedLinkError) {
                AppLogger.w("NativeDiagnoseBridge", "Native libraries not loaded: ${e.message}")
            }
        }
    }

    external fun nativeInit(version: Int, carName: String)
    external fun loadSoList(soPathList: String)
    external fun feedbackCommand(cmd: ByteArray)
    external fun feedbackUICommand(cmdStr: String): Int
    external fun diagFinish(finished: Boolean)
}
