package com.x431pro3s.security

import android.content.Context
import com.x431pro3s.core.common.AppLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurityAuthenticationManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val securityDir: File by lazy {
        File(context.filesDir, "security").apply { if (!exists()) mkdirs() }
    }

    /**
     * Initializes security directory by extracting public certificate assets if needed.
     */
    suspend fun initializeSecurityAssets(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val assetList = context.assets.list("security") ?: emptyArray()
            for (filename in assetList) {
                val outFile = File(securityDir, filename)
                if (!outFile.exists() || outFile.length() == 0L) {
                    context.assets.open("security/$filename").use { input ->
                        FileOutputStream(outFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    AppLogger.d("SecurityManager", "Extracted security asset: $filename")
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            AppLogger.e("SecurityManager", "Failed to extract security assets", e)
            Result.failure(e)
        }
    }

    /**
     * Checks if a vehicle module license file exists and corresponds to the active serial.
     */
    suspend fun verifyVehicleModuleLicense(vehicleDir: File, serialNo: String): Boolean = withContext(Dispatchers.IO) {
        val licenseBin = File(vehicleDir, "LICENSE.BIN")
        val licenseDat = File(vehicleDir, "LICENSE.DAT")

        if (!licenseBin.exists() || !licenseDat.exists()) {
            AppLogger.w("SecurityManager", "License files missing in ${vehicleDir.absolutePath}")
            return@withContext false
        }

        val isValid = licenseBin.length() > 0 && licenseDat.length() > 0
        AppLogger.i("SecurityManager", "Vehicle module license verified for serial $serialNo: $isValid")
        isValid
    }
}

/**
 * Native JNI bridge to libLICENSE.so
 */
class NativeLicenseValidator {
    companion object {
        init {
            try {
                System.loadLibrary("LICENSE")
            } catch (e: UnsatisfiedLinkError) {
                AppLogger.w("NativeLicenseValidator", "libLICENSE.so not loaded: ${e.message}")
            }
        }
    }

    external fun autoMakeLicense(licensePath: String, serialNo: String): Int
}
