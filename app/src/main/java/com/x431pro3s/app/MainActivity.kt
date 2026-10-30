package com.x431pro3s.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.x431pro3s.core.common.AppLogger
import com.x431pro3s.core.designsystem.X431ProTheme
import com.x431pro3s.feature.bluetooth.BluetoothScreen
import com.x431pro3s.feature.dashboard.DashboardScreen
import com.x431pro3s.feature.diagnosis.DiagnosisScreen
import com.x431pro3s.feature.ecu.EcuSelectionScreen
import com.x431pro3s.feature.ecu.VehicleModelScreen
import com.x431pro3s.feature.settings.AboutScreen
import com.x431pro3s.feature.settings.DataMoverScreen
import com.x431pro3s.feature.settings.SettingsScreen
import com.x431pro3s.feature.vehicle.VehicleScreen
import com.x431pro3s.feature.vin_scanner.VinScannerScreen
import dagger.hilt.android.AndroidEntryPoint
import android.util.Base64
import java.net.URLDecoder
import java.net.URLEncoder

private fun safeRouteEncode(value: String): String {
    return Base64.encodeToString(
        value.toByteArray(Charsets.UTF_8),
        Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
    )
}

private fun safeRouteDecode(value: String): String {
    return try {
        val bytes = Base64.decode(
            value,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        String(bytes, Charsets.UTF_8)
    } catch (e: Exception) {
        value
    }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        permissions.forEach { (perm, isGranted) ->
            AppLogger.i("MainActivity", "Permission $perm -> granted=$isGranted")
        }
        checkAndRequestManageStorage()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestAllStartupPermissions()

        setContent {
            X431ProTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    X431ProAppNavHost()
                }
            }
        }
    }

    private fun requestAllStartupPermissions() {
        val permissionsToRequest = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        // Storage permissions for Android 10 and below
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            permissionsToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }

        // Bluetooth runtime permissions for Android 12+ (API 31+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionsToRequest.add(Manifest.permission.BLUETOOTH_SCAN)
            permissionsToRequest.add(Manifest.permission.BLUETOOTH_CONNECT)
        }

        val missing = permissionsToRequest.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            AppLogger.i("MainActivity", "Requesting missing startup permissions: $missing")
            permissionLauncher.launch(missing.toTypedArray())
        } else {
            checkAndRequestManageStorage()
        }
    }

    private fun checkAndRequestManageStorage() {
        // For Android 11+ (API 30+), Scoped Storage requires MANAGE_EXTERNAL_STORAGE for reading external offline databases
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                AppLogger.i("MainActivity", "Prompting MANAGE_EXTERNAL_STORAGE permission for Android 11+")
                try {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                        data = Uri.parse("package:$packageName")
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    val fallbackIntent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    startActivity(fallbackIntent)
                }
            }
        }
    }
}

@Composable
fun X431ProAppNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "dashboard"
    ) {
        composable("dashboard") {
            DashboardScreen(
                onNavigate = { route ->
                    navController.navigate(route)
                }
            )
        }

        // 1. Brand Selection Screen (Toyota, Honda, Daihatsu, etc.)
        composable("vehicle") {
            VehicleScreen(
                onSelectBrand = { brandId ->
                    val encodedBrand = safeRouteEncode(brandId)
                    navController.navigate("model_selection/$encodedBrand")
                },
                onBack = { navController.popBackStack() }
            )
        }

        // 2. Vehicle Model / Type Selection Screen (Avanza, Innova, Brio, Xenia, etc.)
        composable(
            route = "model_selection/{brandId}",
            arguments = listOf(navArgument("brandId") { type = NavType.StringType })
        ) { backStackEntry ->
            val rawBrand = backStackEntry.arguments?.getString("brandId") ?: "TOYOTA"
            val brandId = safeRouteDecode(rawBrand)
            VehicleModelScreen(
                brandName = brandId,
                onSelectModel = { modelName ->
                    val encodedBrand = safeRouteEncode(brandId)
                    val encodedModel = safeRouteEncode(modelName)
                    navController.navigate("ecu_selection/$encodedBrand/$encodedModel")
                },
                onBack = { navController.popBackStack() }
            )
        }

        // 3. ECU System Selection Screen (Engine/ECM, ABS, Airbag, TCM, EPS, BCM)
        composable(
            route = "ecu_selection/{brandId}/{modelName}",
            arguments = listOf(
                navArgument("brandId") { type = NavType.StringType },
                navArgument("modelName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val rawBrand = backStackEntry.arguments?.getString("brandId") ?: "TOYOTA"
            val rawModel = backStackEntry.arguments?.getString("modelName") ?: "General"
            val brandId = safeRouteDecode(rawBrand)
            val modelName = safeRouteDecode(rawModel)

            EcuSelectionScreen(
                brandName = brandId,
                modelName = modelName,
                onSelectEcu = { ecuId, ecuName ->
                    val encodedBrand = safeRouteEncode(brandId)
                    val encodedModel = safeRouteEncode(modelName)
                    val encodedEcu = safeRouteEncode(ecuName)
                    navController.navigate("diagnosis_session/$encodedBrand/$encodedModel/$encodedEcu")
                },
                onBack = { navController.popBackStack() }
            )
        }

        // 4. Diagnostic Session (Read DTC, Clear DTC, Live Data, Actuation Test, Special Functions)
        composable(
            route = "diagnosis_session/{brandId}/{modelName}/{ecuName}",
            arguments = listOf(
                navArgument("brandId") { type = NavType.StringType },
                navArgument("modelName") { type = NavType.StringType },
                navArgument("ecuName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val rawBrand = backStackEntry.arguments?.getString("brandId") ?: "TOYOTA"
            val rawModel = backStackEntry.arguments?.getString("modelName") ?: "Vehicle"
            val rawEcu = backStackEntry.arguments?.getString("ecuName") ?: "ECM"
            val brandId = safeRouteDecode(rawBrand)
            val modelName = safeRouteDecode(rawModel)
            val ecuName = safeRouteDecode(rawEcu)

            DiagnosisScreen(
                brandName = brandId,
                modelName = modelName,
                systemName = ecuName,
                onBack = { navController.popBackStack() }
            )
        }

        // Fallback generic diagnosis route
        composable("diagnosis") {
            DiagnosisScreen(
                brandName = "Vehicle",
                modelName = "Universal Scan",
                systemName = "Engine Management System (ECM)",
                onBack = { navController.popBackStack() }
            )
        }

        composable("vin_scanner") {
            VinScannerScreen(
                onVinConfirmed = { vin ->
                    navController.navigate("vehicle")
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable("bluetooth") {
            BluetoothScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable("settings") {
            SettingsScreen(
                onNavigateToDataMover = { navController.navigate("data_mover") },
                onBack = { navController.popBackStack() }
            )
        }

        composable("data_mover") {
            DataMoverScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable("special_functions") {
            VehicleScreen(
                onSelectBrand = { brandId ->
                    val encodedBrand = safeRouteEncode(brandId)
                    navController.navigate("model_selection/$encodedBrand")
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable("history") {
            DiagnosisScreen(
                brandName = "Diagnostic History",
                modelName = "Archived Scan",
                systemName = "Historical Inspection Records",
                onBack = { navController.popBackStack() }
            )
        }

        composable("about") {
            AboutScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
