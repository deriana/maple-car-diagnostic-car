package com.x431pro3s.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.x431pro3s.core.designsystem.X431ProTheme
import com.x431pro3s.feature.bluetooth.BluetoothScreen
import com.x431pro3s.feature.dashboard.DashboardScreen
import com.x431pro3s.feature.diagnosis.DiagnosisScreen
import com.x431pro3s.feature.settings.SettingsScreen
import com.x431pro3s.feature.vehicle.VehicleScreen
import com.x431pro3s.feature.vin_scanner.VinScannerScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
        composable("vehicle") {
            VehicleScreen(
                onSelectBrand = { brandId ->
                    navController.navigate("diagnosis")
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable("diagnosis") {
            DiagnosisScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable("vin_scanner") {
            VinScannerScreen(
                onVinConfirmed = { vin ->
                    navController.navigate("diagnosis")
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
                onBack = { navController.popBackStack() }
            )
        }
    }
}
