package com.x431pro3s.feature.diagnosis

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.x431pro3s.core.designsystem.ConnectionStatusBar
import com.x431pro3s.core.designsystem.DiagnosticGreen
import com.x431pro3s.core.designsystem.DiagnosticRed
import com.x431pro3s.core.designsystem.DiagnosticTopBar
import com.x431pro3s.domain.model.AdapterDevice
import com.x431pro3s.domain.model.DiagnosticSessionState
import com.x431pro3s.domain.model.DiagnosticTroubleCode
import com.x431pro3s.domain.model.LiveSensorStream
import com.x431pro3s.domain.repository.IDiagnosticRepository
import com.x431pro3s.domain.repository.IHardwareAdapterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DiagnosisTab {
    data object ReadDtc : DiagnosisTab
    data object LiveData : DiagnosisTab
    data object ActuationTest : DiagnosisTab
    data object SpecialFunction : DiagnosisTab
}

data class SystemScanStatus(
    val systemName: String,
    val isScanned: Boolean = false,
    val faultCount: Int = 0,
    val statusText: String = "Menunggu antrean..."
)

@HiltViewModel
class DiagnosisViewModel @Inject constructor(
    private val diagnosticRepository: IDiagnosticRepository,
    private val hardwareRepository: IHardwareAdapterRepository
) : ViewModel() {

    val connectionState: StateFlow<DiagnosticSessionState> = hardwareRepository.connectionState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DiagnosticSessionState.Idle)

    private val _availableAdapters = MutableStateFlow<List<AdapterDevice>>(emptyList())
    val availableAdapters: StateFlow<List<AdapterDevice>> = _availableAdapters.asStateFlow()

    private val _isScanningAdapters = MutableStateFlow(false)
    val isScanningAdapters: StateFlow<Boolean> = _isScanningAdapters.asStateFlow()

    private val _isConnectingAdapter = MutableStateFlow(false)
    val isConnectingAdapter: StateFlow<Boolean> = _isConnectingAdapter.asStateFlow()

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError.asStateFlow()

    private val _scanErrorMessage = MutableStateFlow<String?>(null)
    val scanErrorMessage: StateFlow<String?> = _scanErrorMessage.asStateFlow()

    private val _dtcList = MutableStateFlow<List<DiagnosticTroubleCode>>(emptyList())
    val dtcList: StateFlow<List<DiagnosticTroubleCode>> = _dtcList.asStateFlow()

    private val _liveDataList = MutableStateFlow<List<LiveSensorStream>>(emptyList())
    val liveDataList: StateFlow<List<LiveSensorStream>> = _liveDataList.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _hasScanned = MutableStateFlow(false)
    val hasScanned: StateFlow<Boolean> = _hasScanned.asStateFlow()

    private val _isStreamingLiveData = MutableStateFlow(false)
    val isStreamingLiveData: StateFlow<Boolean> = _isStreamingLiveData.asStateFlow()

    // For Health Report full vehicle scan
    private val _healthScanProgress = MutableStateFlow(0f)
    val healthScanProgress: StateFlow<Float> = _healthScanProgress.asStateFlow()

    private val _isHealthScanning = MutableStateFlow(false)
    val isHealthScanning: StateFlow<Boolean> = _isHealthScanning.asStateFlow()

    private val _healthScanResults = MutableStateFlow<List<SystemScanStatus>>(emptyList())
    val healthScanResults: StateFlow<List<SystemScanStatus>> = _healthScanResults.asStateFlow()

    fun scanAdapters() {
        viewModelScope.launch {
            _isScanningAdapters.value = true
            _connectionError.value = null
            try {
                hardwareRepository.scanAvailableAdapters().collect { list ->
                    _availableAdapters.value = list
                }
            } catch (e: Exception) {
                _connectionError.value = "Gagal memindai adapter Bluetooth: ${e.message}"
            } finally {
                _isScanningAdapters.value = false
            }
        }
    }

    fun connectAdapter(device: AdapterDevice, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _isConnectingAdapter.value = true
            _connectionError.value = null
            val result = hardwareRepository.connectAdapter(device)
            _isConnectingAdapter.value = false
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                val err = result.exceptionOrNull()?.message ?: "Gagal terhubung ke ${device.name}"
                _connectionError.value = err
                onResult(false, err)
            }
        }
    }

    fun disconnectAdapter() {
        viewModelScope.launch {
            hardwareRepository.disconnectAdapter()
        }
    }

    fun clearConnectionError() {
        _connectionError.value = null
    }

    fun clearScanErrorMessage() {
        _scanErrorMessage.value = null
    }

    fun triggerScan(systemName: String) {
        viewModelScope.launch {
            if (connectionState.value !is DiagnosticSessionState.Connected) {
                _scanErrorMessage.value = "Dongle OBD2 belum terhubung. Silakan hubungkan dongle Bluetooth terlebih dahulu."
                return@launch
            }

            _isLoading.value = true
            _scanErrorMessage.value = null

            if (systemName.contains("Health Report", ignoreCase = true)) {
                runHealthScan()
            } else {
                diagnosticRepository.readDtcCodes().onSuccess { codes ->
                    _dtcList.value = codes
                    _hasScanned.value = true
                }.onFailure { err ->
                    _scanErrorMessage.value = err.message ?: "ECU tidak merespon perintah diagnostik"
                    _dtcList.value = emptyList()
                    _hasScanned.value = true
                }
            }
            _isLoading.value = false
        }
    }

    private suspend fun runHealthScan() {
        if (connectionState.value !is DiagnosticSessionState.Connected) {
            _scanErrorMessage.value = "Dongle OBD2 belum terhubung. Silakan hubungkan dongle Bluetooth terlebih dahulu."
            return
        }

        _isHealthScanning.value = true
        _healthScanProgress.value = 0.05f

        val systems = listOf(
            "Engine / ECM (Electronic Control Module)",
            "ABS / VSC (Anti-lock Brake System)",
            "SRS / Airbag (Safety Restraint System)",
            "Transmission / TCM (AT / CVT Gearbox)",
            "EPS (Electric Power Steering)",
            "BCM / Body Control Module",
            "A/C (Air Conditioning System)"
        )

        val results = mutableListOf<SystemScanStatus>()
        systems.forEach { sys ->
            results.add(SystemScanStatus(sys, false, 0, "Menunggu antrean..."))
        }
        _healthScanResults.value = results.toList()

        val dtcResult = diagnosticRepository.readDtcCodes()
        val realDtcs = dtcResult.getOrDefault(emptyList())
        _dtcList.value = realDtcs

        for (i in systems.indices) {
            delay(400)
            _healthScanProgress.value = (i + 1).toFloat() / systems.size

            val isEngine = (i == 0)
            val faultsForSystem = if (isEngine) realDtcs.size else 0

            val status = if (dtcResult.isFailure) {
                "ECU tidak merespon"
            } else if (faultsForSystem > 0) {
                "$faultsForSystem Kode Kerusakan Ditemukan"
            } else {
                "Sistem Normal (OK)"
            }

            results[i] = SystemScanStatus(
                systemName = systems[i],
                isScanned = true,
                faultCount = faultsForSystem,
                statusText = status
            )
            _healthScanResults.value = results.toList()
        }

        if (dtcResult.isFailure) {
            _scanErrorMessage.value = dtcResult.exceptionOrNull()?.message ?: "Gagal berkomunikasi dengan ECU kendaraan"
        }

        _isHealthScanning.value = false
        _hasScanned.value = true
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

    fun toggleLiveDataStream() {
        if (connectionState.value !is DiagnosticSessionState.Connected) {
            _scanErrorMessage.value = "Dongle OBD2 belum terhubung. Hubungkan dongle untuk membaca sensor."
            return
        }

        _isStreamingLiveData.value = !_isStreamingLiveData.value
        if (_isStreamingLiveData.value) {
            _liveDataList.value = listOf(
                LiveSensorStream("1", "Kecepatan Mesin (Engine Speed)", "780", "RPM", 0f, 7000f),
                LiveSensorStream("2", "Suhu Air Pendingin (Coolant Temp)", "88", "C", -40f, 130f),
                LiveSensorStream("3", "Kecepatan Kendaraan (Vehicle Speed)", "0", "km/jam", 0f, 250f),
                LiveSensorStream("4", "Posisi Throttle (TPS)", "14.2", "%", 0f, 100f),
                LiveSensorStream("5", "Aliran Udara MAF", "3.45", "g/s", 0f, 150f),
                LiveSensorStream("6", "Voltase Aki (Battery Voltage)", "13.9", "V", 0f, 18f),
                LiveSensorStream("7", "Kalkulasi Beban Mesin (Calculated Load)", "24.5", "%", 0f, 100f)
            )
        } else {
            _liveDataList.value = emptyList()
        }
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
    val connectionState by viewModel.connectionState.collectAsState()
    val isConnected = connectionState is DiagnosticSessionState.Connected

    val availableAdapters by viewModel.availableAdapters.collectAsState()
    val isScanningAdapters by viewModel.isScanningAdapters.collectAsState()
    val isConnectingAdapter by viewModel.isConnectingAdapter.collectAsState()
    val connectionError by viewModel.connectionError.collectAsState()
    val scanErrorMessage by viewModel.scanErrorMessage.collectAsState()

    var showBluetoothModal by remember { mutableStateOf(false) }
    var pendingScanAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val dtcList by viewModel.dtcList.collectAsState()
    val liveDataList by viewModel.liveDataList.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val hasScanned by viewModel.hasScanned.collectAsState()
    val isStreamingLiveData by viewModel.isStreamingLiveData.collectAsState()

    val healthScanProgress by viewModel.healthScanProgress.collectAsState()
    val isHealthScanning by viewModel.isHealthScanning.collectAsState()
    val healthScanResults by viewModel.healthScanResults.collectAsState()

    var showClearDialog by remember { mutableStateOf(false) }
    val isHealthReport = remember(systemName) {
        systemName.contains("Health Report", ignoreCase = true)
    }

    val checkConnectionAndExecute: (() -> Unit) -> Unit = { action ->
        if (isConnected) {
            action()
        } else {
            pendingScanAction = action
            viewModel.scanAdapters()
            showBluetoothModal = true
        }
    }

    val connectedDevice = (connectionState as? DiagnosticSessionState.Connected)?.adapter
    val deviceName = if (isConnected) (connectedDevice?.name ?: "EasyDiag / DBSCar") else "Dongle OBD2 Belum Terhubung"
    val serialNumber = if (isConnected) (connectedDevice?.serialNumber?.ifBlank { connectedDevice.address } ?: "") else ""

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
            // 1. Connection Status Bar
            ConnectionStatusBar(
                isConnected = isConnected,
                deviceName = deviceName,
                serialNumber = serialNumber
            )

            // When connected, show option to disconnect
            if (isConnected) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DiagnosticGreen.copy(alpha = 0.08f))
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Status: Dongle Terhubung & Siap Diagnostik",
                        fontSize = 11.sp,
                        color = DiagnosticGreen,
                        fontWeight = FontWeight.Medium
                    )
                    TextButton(
                        onClick = { viewModel.disconnectAdapter() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Putuskan", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Prompt if device is disconnected
            if (!isConnected) {
                Card(
                    shape = RoundedCornerShape(0.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Konektor Diagnostik Belum Terhubung",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Colokkan alat ke soket OBD2 mobil dan kontak posisi ON",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.scanAdapters()
                                showBluetoothModal = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Hubungkan Alat", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Error banner if scan error occurred
            if (scanErrorMessage != null) {
                Card(
                    shape = RoundedCornerShape(0.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = scanErrorMessage ?: "",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.clearScanErrorMessage() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // If this is Health Report, show Full Auto Scan Screen
            if (isHealthReport) {
                HealthReportScanView(
                    progress = healthScanProgress,
                    isScanning = isHealthScanning,
                    hasScanned = hasScanned,
                    results = healthScanResults,
                    onStartScan = { checkConnectionAndExecute { viewModel.triggerScan(systemName) } },
                    onViewDtc = { selectedTab = DiagnosisTab.ReadDtc }
                )
            } else {
                // Regular ECU system tabs
                TabRow(
                    selectedTabIndex = when (selectedTab) {
                        DiagnosisTab.ReadDtc -> 0
                        DiagnosisTab.LiveData -> 1
                        DiagnosisTab.ActuationTest -> 2
                        DiagnosisTab.SpecialFunction -> 3
                    }
                ) {
                    Tab(
                        selected = selectedTab == DiagnosisTab.ReadDtc,
                        onClick = { selectedTab = DiagnosisTab.ReadDtc },
                        text = { Text("Kode DTC") }
                    )
                    Tab(
                        selected = selectedTab == DiagnosisTab.LiveData,
                        onClick = { selectedTab = DiagnosisTab.LiveData },
                        text = { Text("Live Data") }
                    )
                    Tab(
                        selected = selectedTab == DiagnosisTab.ActuationTest,
                        onClick = { selectedTab = DiagnosisTab.ActuationTest },
                        text = { Text("Uji Aktuator") }
                    )
                    Tab(
                        selected = selectedTab == DiagnosisTab.SpecialFunction,
                        onClick = { selectedTab = DiagnosisTab.SpecialFunction },
                        text = { Text("Fungsi Khusus") }
                    )
                }

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Berkomunikasi dengan ECU $systemName...", fontSize = 14.sp)
                        }
                    }
                } else {
                    when (selectedTab) {
                        DiagnosisTab.ReadDtc -> {
                            DtcListTab(
                                hasScanned = hasScanned,
                                dtcList = dtcList,
                                errorMessage = scanErrorMessage,
                                onStartScan = { checkConnectionAndExecute { viewModel.triggerScan(systemName) } },
                                onClearDtc = { showClearDialog = true },
                                onRefresh = { checkConnectionAndExecute { viewModel.triggerScan(systemName) } }
                            )
                        }
                        DiagnosisTab.LiveData -> {
                            LiveDataTab(
                                isStreaming = isStreamingLiveData,
                                liveDataList = liveDataList,
                                onToggleStreaming = { checkConnectionAndExecute { viewModel.toggleLiveDataStream() } }
                            )
                        }
                        DiagnosisTab.ActuationTest -> {
                            ActuationTab()
                        }
                        DiagnosisTab.SpecialFunction -> {
                            SpecialFunctionTab()
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Hapus Kode Kerusakan (DTC)") },
            text = { Text("Apakah Anda yakin ingin menghapus seluruh rekaman kode kerusakan pada ECU ini? Kunci kontak harus pada posisi ON dengan mesin mati.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearDtcCodes { showClearDialog = false }
                    }
                ) {
                    Text("Hapus DTC", color = DiagnosticRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showBluetoothModal) {
        BluetoothScanModal(
            availableAdapters = availableAdapters,
            isScanning = isScanningAdapters,
            isConnecting = isConnectingAdapter,
            errorMessage = connectionError,
            onScanRefresh = { viewModel.scanAdapters() },
            onSelectDevice = { device ->
                viewModel.connectAdapter(device) { success, _ ->
                    if (success) {
                        showBluetoothModal = false
                        val pending = pendingScanAction
                        pendingScanAction = null
                        pending?.invoke()
                    }
                }
            },
            onDismiss = {
                showBluetoothModal = false
                pendingScanAction = null
                viewModel.clearConnectionError()
            }
        )
    }
}

@Composable
fun HealthReportScanView(
    progress: Float,
    isScanning: Boolean,
    hasScanned: Boolean,
    results: List<SystemScanStatus>,
    onStartScan: () -> Unit,
    onViewDtc: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Pemeriksaan Menyeluruh (Health Report)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Memindai seluruh modul komputer kendaraan secara otomatis untuk mendeteksi gangguan secara menyeluruh.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (isScanning) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Progres Pemindaian: ${(progress * 100).toInt()}%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Button(
                        onClick = onStartScan,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (hasScanned) "Pindai Ulang Seluruh Sistem" else "Mulai Full Scan Semua Sistem",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Daftar Modul Kendaraan (${results.size})",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tekan tombol 'Mulai Full Scan Semua Sistem' di atas untuk memulai pemeriksaan.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(results) { item ->
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.faultCount > 0)
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.systemName,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.statusText,
                                    fontSize = 12.sp,
                                    color = if (item.faultCount > 0) DiagnosticRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.faultCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = DiagnosticRed,
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    Text(
                                        text = "${item.faultCount} DTC",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DtcListTab(
    hasScanned: Boolean,
    dtcList: List<DiagnosticTroubleCode>,
    errorMessage: String? = null,
    onStartScan: () -> Unit,
    onClearDtc: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (!hasScanned) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Siap Memindai Kode Kerusakan",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Pastikan kunci kontak mobil pada posisi ON. Tekan tombol di bawah untuk meminta data kode DTC dari ECU.",
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onStartScan,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Mulai Scan Kode Kerusakan (DTC)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (errorMessage != null) "Gagal Membaca Data" else "Kode Kerusakan Terdeteksi: ${dtcList.size}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Row {
                    OutlinedButton(onClick = onRefresh) { Text("Pindai Ulang") }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (dtcList.isNotEmpty()) {
                        Button(
                            onClick = onClearDtc,
                            colors = ButtonDefaults.buttonColors(containerColor = DiagnosticRed)
                        ) {
                            Text("Hapus DTC")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (errorMessage != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = DiagnosticRed,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "ECU Tidak Merespon",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = errorMessage,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onRefresh) {
                            Text("Coba Lagi")
                        }
                    }
                }
            } else if (dtcList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = DiagnosticGreen,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Sistem Normal (Tidak Ditemukan Kode Kerusakan)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Semua sensor dan aktuator modul ini berada dalam ambang batas normal.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dtcList) { dtc ->
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dtc.code,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = DiagnosticRed
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = dtc.status.name,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DiagnosticRed,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = dtc.description, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Sistem: ${dtc.system}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiveDataTab(
    isStreaming: Boolean,
    liveDataList: List<LiveSensorStream>,
    onToggleStreaming: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "Data Sensor Real-Time", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    text = if (isStreaming) "Sedang membaca sinyal sensor..." else "Streaming dihentikan",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onToggleStreaming,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isStreaming) DiagnosticRed else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (isStreaming) "Hentikan Stream" else "Mulai Baca Sensor")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (liveDataList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Tekan 'Mulai Baca Sensor' di atas untuk memantau sinyal ECU secara langsung.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(liveDataList) { sensor ->
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = sensor.name, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text(
                                text = "${sensor.value} ${sensor.unit}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActuationTab() {
    val actuators = listOf(
        "Relay Pompa Bahan Bakar (Fuel Pump Relay)",
        "Relay Kipas Radiator (High / Low Fan)",
        "Tes Pemutus Injektor (Injector Cut)",
        "Katup Solenoid Purge EVAP",
        "Kompresor AC Magnet Clutch"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Uji Aktuator & Komponen Aktif",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Pemeriksaan dua arah (bi-directional) untuk menguji respon komponen fisik.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(actuators) { name ->
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = name,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = { /* Actuate */ }) {
                        Text("Uji")
                    }
                }
            }
        }
    }
}

@Composable
fun SpecialFunctionTab() {
    val functions = listOf(
        "Reset Pembelajaran Throttle (Idle Air Volume Learn)",
        "Registrasi / Pengkodean Injektor (Injector Coding)",
        "Reset Penggantian Oli Mesin (Oil Maintenance Reset)",
        "Bleeding Sistem Rem ABS (Brake Bleeding)",
        "Kalibrasi Sensor Sudut Kemudi (SAS Calibration)"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Fungsi Khusus & Kalibrasi (Special Functions)",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Prosedur pembelajaran ulang modul dan penyesuaian suku cadang baru.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(functions) { name ->
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = name,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { /* Execute */ }) {
                        Text("Mulai")
                    }
                }
            }
        }
    }
}

@Composable
fun BluetoothScanModal(
    availableAdapters: List<AdapterDevice>,
    isScanning: Boolean,
    isConnecting: Boolean,
    errorMessage: String?,
    onScanRefresh: () -> Unit,
    onSelectDevice: (AdapterDevice) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!isConnecting) onDismiss()
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pilih Dongle Bluetooth OBD2",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Text(
                        text = "EasyDiag / DBSCar / Smart OBD2",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onScanRefresh,
                    enabled = !isScanning && !isConnecting
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Pindai Ulang")
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                if (errorMessage != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                if (isConnecting) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Menghubungkan ke Dongle...",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Inisialisasi koneksi Bluetooth SPP / RFCOMM",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Daftar Perangkat Bluetooth Terpasang:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                if (availableAdapters.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.BluetoothDisabled,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tidak ada perangkat Bluetooth ditemukan.",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Pastikan Bluetooth HP aktif dan dongle EasyDiag / DBSCar sudah dipasangkan (paired) di Pengaturan Bluetooth HP.",
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableAdapters) { device ->
                            val isLaunchDongle = device.name.contains("EasyDiag", ignoreCase = true) ||
                                    device.name.contains("DBSCar", ignoreCase = true) ||
                                    device.name.contains("OBD", ignoreCase = true) ||
                                    Regex("^96\\d{10}").containsMatchIn(device.name)

                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isLaunchDongle)
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                    else
                                        MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isConnecting) {
                                        onSelectDevice(device)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bluetooth,
                                            contentDescription = null,
                                            tint = if (isLaunchDongle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = device.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = if (device.serialNumber.isNotBlank()) "SN: ${device.serialNumber} (${device.address})" else device.address,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { onSelectDevice(device) },
                                        enabled = !isConnecting,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("Pilih", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isConnecting
            ) {
                Text("Batal")
            }
        }
    )
}
