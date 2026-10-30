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
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VehicleDatabaseLoader @Inject constructor() {
    companion object {
        const val DEFAULT_SERIAL = "966890039465"
    }

    /**
     * Finds the vehicle database directory on primary internal storage, SD card, or Scoped Storage.
     * Prioritizes Maple Car directory paths, with full fallback compatibility for legacy cnlaunch paths.
     */
    fun getVehiclesRootDirectory(serialNo: String = DEFAULT_SERIAL): File {
        val candidateRoots = listOf(
            Environment.getExternalStorageDirectory(),
            File("/storage/emulated/0"),
            File("/sdcard")
        )

        val folderNames = listOf(
            "maplecar",
            "MapleCar",
            "cnlaunch/maplecar",
            "cnlaunch/MapleCar",
            "cnlaunch/X431Pro3S",
            "cnlaunch/X430",
            "cnlaunch"
        )

        for (base in candidateRoots) {
            for (sub in folderNames) {
                // 1. Direct path with specified serial
                val direct = File(base, "$sub/$serialNo/DIAGNOSTIC/VEHICLES")
                if (direct.exists() && direct.isDirectory) {
                    AppLogger.i("VehicleDatabaseLoader", "Found vehicle database at: ${direct.absolutePath}")
                    return direct
                }

                // 2. Direct path without serial (flat structure)
                val flat = File(base, "$sub/DIAGNOSTIC/VEHICLES")
                if (flat.exists() && flat.isDirectory) {
                    AppLogger.i("VehicleDatabaseLoader", "Found flat vehicle database at: ${flat.absolutePath}")
                    return flat
                }

                // 3. Auto-discovery of any serial subfolder
                val parentDir = File(base, sub)
                if (parentDir.exists() && parentDir.isDirectory) {
                    val subDirs = parentDir.listFiles { f -> f.isDirectory } ?: emptyArray()
                    for (sDir in subDirs) {
                        val candidate = File(sDir, "DIAGNOSTIC/VEHICLES")
                        if (candidate.exists() && candidate.isDirectory) {
                            AppLogger.i("VehicleDatabaseLoader", "Auto-discovered vehicle database at: ${candidate.absolutePath}")
                            return candidate
                        }
                    }
                }
            }
        }

        // Fallback to local workspace cnlaunch folder if testing in dev environment
        val devLocalMaple = File("/home/deryana/Dokumen/REVERSE ENGINERING/cnlaunch_hemat/cnlaunch/X431Pro3S/$serialNo/DIAGNOSTIC/VEHICLES")
        if (devLocalMaple.exists()) return devLocalMaple

        val devLocalLegacy = File("/home/deryana/Dokumen/REVERSE ENGINERING/cnlaunch/X431Pro3S/$serialNo/DIAGNOSTIC/VEHICLES")
        if (devLocalLegacy.exists()) return devLocalLegacy

        return File(Environment.getExternalStorageDirectory(), "maplecar/$serialNo/DIAGNOSTIC/VEHICLES")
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
                val iconPath = findBrandIcon(dir)
                val region = mapRegion(brandName)
                brands.add(
                    VehicleBrand(
                        id = brandName,
                        name = brandName,
                        region = region,
                        iconPath = iconPath,
                        installedVersions = versions,
                        latestVersion = versions.firstOrNull()
                    )
                )
            }
        }
        AppLogger.i("VehicleDatabaseLoader", "Loaded ${brands.size} vehicle brands from ${rootDir.absolutePath}")
        brands.sortedBy { it.name }
    }

    private fun findBrandIcon(dir: File): String? {
        val candidateNames = listOf(
            "ICON.PNG", "ICON.png", "icon.png",
            "ICON_CN.PNG", "ICONCN.PNG",
            "ICON_GZHONDA.PNG", "ICON_DFHONDA.PNG", "ICON_ACURA.PNG",
            "${dir.name}.PNG", "${dir.name}.png"
        )
        for (c in candidateNames) {
            val f = File(dir, c)
            if (f.exists() && f.isFile) return f.absolutePath
        }
        val anyPng = dir.listFiles { f -> f.isFile && f.name.endsWith(".png", ignoreCase = true) }
            ?.firstOrNull()
        if (anyPng != null) return anyPng.absolutePath

        val versions = dir.listFiles { f -> f.isDirectory && f.name.startsWith("V", ignoreCase = true) }
        if (versions != null) {
            for (v in versions) {
                val vPng = v.listFiles { f -> f.isFile && f.name.endsWith(".png", ignoreCase = true) }
                    ?.firstOrNull()
                if (vPng != null) return vPng.absolutePath
            }
        }
        return null
    }

    private fun mapRegion(brandName: String): VehicleRegion {
        val upper = brandName.uppercase()
        return when {
            upper in listOf(
                "TOYOTA", "HONDA", "NISSAN", "MAZDA", "SUZUKI", "DAIHATSU",
                "INDONESIADAIHATSU", "MITSUBISHI", "ISUZU", "HYUNDAI", "KIA",
                "SUBARU", "PROTON", "PERODUA", "SGMW", "AUTOSEARCH", "DEMO", "EOBD2"
            ) -> VehicleRegion.ASIA
            upper in listOf(
                "BENZ", "BMW", "AUDI", "VW", "PORSCHE", "VOLVO", "FIAT",
                "CITROEN", "PEUGEOT", "RENAULT", "SKODA", "EUROFORD", "SEAT",
                "LANDROVER", "JAGUAR", "OPEL", "VAUXHALL"
            ) -> VehicleRegion.EUROPE
            upper in listOf(
                "GM", "CHRYSLER", "FORD", "USAFORD", "CHEVROLET", "DODGE",
                "JEEP", "BUICK", "CADILLAC", "LINCOLN"
            ) -> VehicleRegion.AMERICA
            upper.startsWith("HD_") || upper == "HEAVYDUTY" -> VehicleRegion.HEAVY_DUTY
            upper.startsWith("RESET") -> VehicleRegion.ASIA // Display on main workshop list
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
        val connState = hardwareChannel.connectionState.value
        if (connState !is DiagnosticSessionState.Connected) {
            return@withContext Result.failure(IllegalStateException("Dongle OBD2 belum terhubung. Silakan hubungkan dongle via Bluetooth terlebih dahulu."))
        }

        // Kirim perintah Mode 03 (Request Stored DTCs)
        val result = hardwareChannel.sendCommand("03", timeoutMs = 2000)
        if (result.isFailure) {
            return@withContext Result.failure(
                result.exceptionOrNull() ?: IOException("Tidak ada respon dari ECU kendaraan. Pastikan kunci kontak mobil posisi ON.")
            )
        }

        val raw = result.getOrNull() ?: ""
        AppLogger.i("DiagnosticEngine", "Raw DTC response dari ECU: $raw")

        val dtcs = parseDtcResponse(raw)
        Result.success(dtcs)
    }

    suspend fun clearDtcs(): Result<Boolean> = withContext(Dispatchers.IO) {
        val connState = hardwareChannel.connectionState.value
        if (connState !is DiagnosticSessionState.Connected) {
            return@withContext Result.failure(IllegalStateException("Dongle OBD2 belum terhubung. Silakan hubungkan dongle via Bluetooth terlebih dahulu."))
        }
        val result = hardwareChannel.sendCommand("04", timeoutMs = 2000)
        if (result.isFailure) {
            return@withContext Result.failure(
                result.exceptionOrNull() ?: IOException("Gagal menghapus DTC pada ECU. Pastikan kunci kontak posisi ON.")
            )
        }
        Result.success(true)
    }

    private fun parseDtcResponse(raw: String): List<DiagnosticTroubleCode> {
        val clean = raw.replace("\r", " ").replace("\n", " ").replace(">", "").trim()
        if (clean.contains("NO DATA", ignoreCase = true) || clean.contains("43 00") || clean.contains("4300") || clean.isBlank()) {
            return emptyList()
        }

        val tokens = clean.split("\\s+".toRegex()).filter { it.length == 2 }
        val dtcs = mutableListOf<DiagnosticTroubleCode>()

        val startIndex = tokens.indexOfFirst { it.equals("43", ignoreCase = true) }
        if (startIndex >= 0 && startIndex + 2 < tokens.size) {
            var i = startIndex + 2
            while (i + 1 < tokens.size) {
                val b1 = tokens[i].toIntOrNull(16) ?: break
                val b2 = tokens[i + 1].toIntOrNull(16) ?: break
                if (b1 == 0 && b2 == 0) {
                    i += 2
                    continue
                }
                val prefix = when ((b1 and 0xC0) ushr 6) {
                    0 -> "P"
                    1 -> "C"
                    2 -> "B"
                    3 -> "U"
                    else -> "P"
                }
                val d1 = (b1 and 0x3F).toString(16).uppercase()
                val d2 = b2.toString(16).padStart(2, '0').uppercase()
                val code = "$prefix$d1$d2"
                dtcs.add(DiagnosticTroubleCode(code, "Kode kerusakan terdeteksi oleh sistem komputer kendaraan", "Engine / Vehicle ECU", DtcStatus.ACTIVE))
                i += 2
            }
        }
        return dtcs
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
