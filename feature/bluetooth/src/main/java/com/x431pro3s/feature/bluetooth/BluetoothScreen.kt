package com.x431pro3s.feature.bluetooth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.x431pro3s.core.designsystem.DiagnosticGreen
import com.x431pro3s.core.designsystem.DiagnosticTopBar
import com.x431pro3s.domain.model.AdapterDevice
import com.x431pro3s.domain.model.DiagnosticSessionState
import com.x431pro3s.domain.repository.IHardwareAdapterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BluetoothViewModel @Inject constructor(
    private val adapterRepository: IHardwareAdapterRepository
) : ViewModel() {
    val connectionState: StateFlow<DiagnosticSessionState> = adapterRepository.connectionState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DiagnosticSessionState.Idle)

    val adapters: StateFlow<List<AdapterDevice>> = adapterRepository.scanAvailableAdapters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun connect(device: AdapterDevice) {
        viewModelScope.launch {
            adapterRepository.connectAdapter(device)
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            adapterRepository.disconnectAdapter()
        }
    }
}

@Composable
fun BluetoothScreen(
    onBack: () -> Unit,
    viewModel: BluetoothViewModel = hiltViewModel()
) {
    val connectionState by viewModel.connectionState.collectAsState()
    val adapters by viewModel.adapters.collectAsState()

    Scaffold(
        topBar = {
            DiagnosticTopBar(
                title = "Diagnostic Adapters",
                subtitle = "EasyDiag & DBSCar Bluetooth Setup",
                onNavigationClick = onBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Paired & Discovered Devices", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                IconButton(onClick = { /* Refresh scan */ }) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Scan")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(adapters) { adapter ->
                    val isConnected = connectionState is DiagnosticSessionState.Connected &&
                            (connectionState as DiagnosticSessionState.Connected).adapter.address == adapter.address

                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isConnected) viewModel.disconnect() else viewModel.connect(adapter)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isConnected) Icons.Default.BluetoothConnected else Icons.Default.Bluetooth,
                                    contentDescription = null,
                                    tint = if (isConnected) DiagnosticGreen else MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = adapter.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(text = "SN: ${adapter.serialNumber} • ${adapter.address}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                }
                            }
                            Button(
                                onClick = {
                                    if (isConnected) viewModel.disconnect() else viewModel.connect(adapter)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isConnected) DiagnosticGreen else MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Text(if (isConnected) "Connected" else "Connect")
                            }
                        }
                    }
                }
            }
        }
    }
}
