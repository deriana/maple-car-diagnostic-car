package com.x431pro3s.feature.diagnosis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.x431pro3s.core.designsystem.DiagnosticRed
import com.x431pro3s.core.designsystem.DiagnosticTopBar
import com.x431pro3s.domain.model.DiagnosticTroubleCode
import com.x431pro3s.domain.model.LiveSensorStream
import com.x431pro3s.domain.repository.IDiagnosticRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DiagnosisTab {
    data object ReadDtc : DiagnosisTab
    data object LiveData : DiagnosisTab
    data object ActuationTest : DiagnosisTab
    data object SpecialFunction : DiagnosisTab
}

@HiltViewModel
class DiagnosisViewModel @Inject constructor(
    private val diagnosticRepository: IDiagnosticRepository
) : ViewModel() {

    private val _dtcList = MutableStateFlow<List<DiagnosticTroubleCode>>(emptyList())
    val dtcList: StateFlow<List<DiagnosticTroubleCode>> = _dtcList.asStateFlow()

    private val _liveDataList = MutableStateFlow<List<LiveSensorStream>>(emptyList())
    val liveDataList: StateFlow<List<LiveSensorStream>> = _liveDataList.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadDtcCodes()
        initLiveData()
    }

    fun loadDtcCodes() {
        viewModelScope.launch {
            _isLoading.value = true
            diagnosticRepository.readDtcCodes().onSuccess { codes ->
                _dtcList.value = codes
            }
            _isLoading.value = false
        }
    }

    fun clearDtcCodes(onComplete: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            diagnosticRepository.clearDtcCodes().onSuccess {
                _dtcList.value = emptyList()
                onComplete()
            }
            _isLoading.value = false
        }
    }

    private fun initLiveData() {
        _liveDataList.value = listOf(
            LiveSensorStream("1", "Engine Speed (RPM)", "780", "RPM", 0f, 7000f),
            LiveSensorStream("2", "Coolant Temperature", "88", "°C", -40f, 130f),
            LiveSensorStream("3", "Vehicle Speed", "0", "km/h", 0f, 250f),
            LiveSensorStream("4", "Throttle Position Sensor", "14.2", "%", 0f, 100f),
            LiveSensorStream("5", "Mass Air Flow (MAF)", "3.45", "g/s", 0f, 150f),
            LiveSensorStream("6", "Calculated Load Value", "24.5", "%", 0f, 100f)
        )
    }
}

@Composable
fun DiagnosisScreen(
    brandName: String = "Vehicle",
    modelName: String = "Diagnostics",
    systemName: String = "Engine Management System (ECM)",
    onBack: () -> Unit,
    viewModel: DiagnosisViewModel = hiltViewModel()
) {
    var selectedTab by remember { mutableStateOf<DiagnosisTab>(DiagnosisTab.ReadDtc) }
    val dtcList by viewModel.dtcList.collectAsState()
    val liveDataList by viewModel.liveDataList.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            DiagnosticTopBar(
                title = "$brandName $modelName",
                subtitle = systemName,
                onNavigationClick = onBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            TabRow(
                selectedTabIndex = when (selectedTab) {
                    DiagnosisTab.ReadDtc -> 0
                    DiagnosisTab.LiveData -> 1
                    DiagnosisTab.ActuationTest -> 2
                    DiagnosisTab.SpecialFunction -> 3
                }
            ) {
                Tab(selected = selectedTab == DiagnosisTab.ReadDtc, onClick = { selectedTab = DiagnosisTab.ReadDtc }, text = { Text("Fault Codes (DTC)") })
                Tab(selected = selectedTab == DiagnosisTab.LiveData, onClick = { selectedTab = DiagnosisTab.LiveData }, text = { Text("Live Data") })
                Tab(selected = selectedTab == DiagnosisTab.ActuationTest, onClick = { selectedTab = DiagnosisTab.ActuationTest }, text = { Text("Actuation") })
                Tab(selected = selectedTab == DiagnosisTab.SpecialFunction, onClick = { selectedTab = DiagnosisTab.SpecialFunction }, text = { Text("Special Func") })
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                when (selectedTab) {
                    DiagnosisTab.ReadDtc -> {
                        DtcListTab(
                            dtcList = dtcList,
                            onClearDtc = { showClearDialog = true },
                            onRefresh = { viewModel.loadDtcCodes() }
                        )
                    }
                    DiagnosisTab.LiveData -> {
                        LiveDataTab(liveDataList = liveDataList)
                    }
                    DiagnosisTab.ActuationTest -> {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                            Text("Actuator Test Functions Ready (Fuel Pump, Injector Cut, Fan Relay)")
                        }
                    }
                    DiagnosisTab.SpecialFunction -> {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                            Text("Special Functions (Throttle Relearn, Oil Reset, Injector Registration)")
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Fault Codes (DTC)") },
            text = { Text("Are you sure you want to clear all stored trouble codes from the ECU? Ignition must be ON with engine OFF.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearDtcCodes { showClearDialog = false }
                    }
                ) {
                    Text("Clear Codes", color = DiagnosticRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun DtcListTab(
    dtcList: List<DiagnosticTroubleCode>,
    onClearDtc: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Detected Faults: ${dtcList.size}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Row {
                OutlinedButton(onClick = onRefresh) { Text("Refresh") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onClearDtc, colors = ButtonDefaults.buttonColors(containerColor = DiagnosticRed)) {
                    Text("Clear DTC")
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (dtcList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No Diagnostic Trouble Codes Found. System OK.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dtcList) { dtc ->
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = dtc.code, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = DiagnosticRed)
                                Text(text = dtc.status.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = dtc.description, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = dtc.system, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiveDataTab(liveDataList: List<LiveSensorStream>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(liveDataList) { sensor ->
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = sensor.name, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    Text(
                        text = "${sensor.value} ${sensor.unit}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
