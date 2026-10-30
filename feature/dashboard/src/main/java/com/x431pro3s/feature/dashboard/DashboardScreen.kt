package com.x431pro3s.feature.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.x431pro3s.core.designsystem.ConnectionStatusBar
import com.x431pro3s.core.designsystem.DiagnosticTopBar
import com.x431pro3s.domain.model.DiagnosticSessionState
import com.x431pro3s.domain.repository.IHardwareAdapterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DashboardMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val badge: String? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    hardwareRepository: IHardwareAdapterRepository
) : ViewModel() {
    val connectionState: StateFlow<DiagnosticSessionState> = hardwareRepository.connectionState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DiagnosticSessionState.Idle)
}

@Composable
fun DashboardScreen(
    onNavigate: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val connectionState by viewModel.connectionState.collectAsState()
    val isConnected = connectionState is DiagnosticSessionState.Connected

    val menuItems = listOf(
        DashboardMenuItem("Local Diagnose", "Scan Vehicle by Brand & Protocol", Icons.Default.DirectionsCar, "vehicle"),
        DashboardMenuItem("VIN Scan / OCR", "Camera OCR Barcode Detection", Icons.Default.CameraAlt, "vin_scanner"),
        DashboardMenuItem("Special Function", "Oil, EPB, SAS, Battery, Throttle", Icons.Default.Build, "special_functions"),
        DashboardMenuItem("Bluetooth Adapter", "EasyDiag / DBSCar Pairing", Icons.Default.Bluetooth, "bluetooth"),
        DashboardMenuItem("Diagnostic History", "Saved Scans & Records", Icons.Default.History, "history"),
        DashboardMenuItem("Settings", "Units (Metric), Storage Path, Logger", Icons.Default.Settings, "settings"),
        DashboardMenuItem("About", "Developer & System Information", Icons.Default.Info, "about")
    )

    Scaffold(
        topBar = {
            DiagnosticTopBar(
                title = "MAPLE CAR",
                subtitle = "Automotive Diagnostic Workstation"
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            ConnectionStatusBar(
                isConnected = isConnected,
                deviceName = if (isConnected) "EasyDiag 966890039465" else "No Adapter",
                serialNumber = "966890039465"
            )

            // Maple Mascot Greeting Banner Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = com.x431pro3s.core.designsystem.R.drawable.mascot_maple),
                        contentDescription = "Maple Mascot",
                        modifier = Modifier
                            .size(72.dp)
                            .padding(end = 8.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MAPLE CAR Workstation",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Offline OBD2 Diagnostic Scanner Ready. Pilih menu di bawah untuk mulai scan kendaraan.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = "Diagnostic Operations",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(menuItems) { item ->
                    DashboardCard(item = item, onClick = { onNavigate(item.route) })
                }
            }
        }
    }
}

@Composable
fun DashboardCard(
    item: DashboardMenuItem,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                if (item.badge != null) {
                    Badge { Text(text = item.badge) }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = item.title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
