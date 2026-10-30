package com.x431pro3s.feature.settings

import android.os.Environment
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.x431pro3s.core.designsystem.DiagnosticGreen
import com.x431pro3s.core.designsystem.DiagnosticRed
import com.x431pro3s.core.designsystem.DiagnosticTopBar
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class DiscoveredSource(
    val name: String,
    val path: String,
    val brandCount: Int,
    val totalSizeMb: Long
)

@HiltViewModel
class DataMoverViewModel @Inject constructor() : ViewModel() {

    private val _installedBrands = MutableStateFlow<List<String>>(emptyList())
    val installedBrands: StateFlow<List<String>> = _installedBrands.asStateFlow()

    private val _discoveredSources = MutableStateFlow<List<DiscoveredSource>>(emptyList())
    val discoveredSources: StateFlow<List<DiscoveredSource>> = _discoveredSources.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isCopying = MutableStateFlow(false)
    val isCopying: StateFlow<Boolean> = _isCopying.asStateFlow()

    private val _copyProgress = MutableStateFlow(0f)
    val copyProgress: StateFlow<Float> = _copyProgress.asStateFlow()

    private val _currentCopyFile = MutableStateFlow("")
    val currentCopyFile: StateFlow<String> = _currentCopyFile.asStateFlow()

    private val _statusMessage = MutableStateFlow("")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    val targetDirectory: File = File(
        Environment.getExternalStorageDirectory(),
        "maplecar/966890039465/DIAGNOSTIC/VEHICLES"
    )

    init {
        refreshInstalledStatus()
    }

    fun refreshInstalledStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            if (targetDirectory.exists() && targetDirectory.isDirectory) {
                val brands = targetDirectory.listFiles { f -> f.isDirectory }
                    ?.map { it.name }
                    ?.sorted() ?: emptyList()
                _installedBrands.value = brands
            } else {
                _installedBrands.value = emptyList()
            }
        }
    }

    fun scanForDatabases() {
        viewModelScope.launch(Dispatchers.IO) {
            _isScanning.value = true
            _statusMessage.value = "Memindai Flashdisk OTG dan folder penyimpanan..."

            val candidates = mutableListOf<File>()

            // 1. Scan /storage for mounted USB OTG drives
            val storageRoot = File("/storage")
            if (storageRoot.exists() && storageRoot.isDirectory) {
                val mounts = storageRoot.listFiles { f -> f.isDirectory && f.name != "emulated" && f.name != "self" } ?: emptyArray()
                for (mount in mounts) {
                    candidates.add(File(mount, "cnlaunch"))
                    candidates.add(File(mount, "maplecar"))
                    candidates.add(mount)
                }
            }

            // 2. Scan internal storage common download folders
            val extStorage = Environment.getExternalStorageDirectory()
            candidates.add(File(extStorage, "Download/cnlaunch"))
            candidates.add(File(extStorage, "Download/maplecar"))
            candidates.add(File(extStorage, "Download"))
            candidates.add(File(extStorage, "cnlaunch"))
            candidates.add(File(extStorage, "cnlaunch/X431Pro3S"))

            val results = mutableListOf<DiscoveredSource>()

            for (cand in candidates) {
                if (cand.exists() && cand.isDirectory) {
                    val vehiclesDir = findVehiclesDir(cand)
                    if (vehiclesDir != null && vehiclesDir.absolutePath != targetDirectory.absolutePath) {
                        val brands = vehiclesDir.listFiles { f -> f.isDirectory } ?: emptyArray()
                        if (brands.isNotEmpty()) {
                            val sizeMb = calculateDirSize(vehiclesDir) / (1024 * 1024)
                            results.add(
                                DiscoveredSource(
                                    name = "Database: " + cand.name + " (" + vehiclesDir.name + ")",
                                    path = vehiclesDir.absolutePath,
                                    brandCount = brands.size,
                                    totalSizeMb = sizeMb
                                )
                            )
                        }
                    }
                }
            }

            _discoveredSources.value = results.distinctBy { it.path }
            _isScanning.value = false
            _statusMessage.value = if (results.isEmpty()) {
                "Tidak ditemukan folder database di Flashdisk/Download. Pastikan Flashdisk terhubung atau folder bernama 'cnlaunch'/'maplecar'."
            } else {
                "Ditemukan ${results.size} sumber database mobil yang siap dipindahkan."
            }
        }
    }

    private fun findVehiclesDir(dir: File): File? {
        if (dir.name.equals("VEHICLES", ignoreCase = true)) return dir
        val v1 = File(dir, "966890039465/DIAGNOSTIC/VEHICLES")
        if (v1.exists() && v1.isDirectory) return v1
        val v2 = File(dir, "X431Pro3S/966890039465/DIAGNOSTIC/VEHICLES")
        if (v2.exists() && v2.isDirectory) return v2
        val v3 = File(dir, "DIAGNOSTIC/VEHICLES")
        if (v3.exists() && v3.isDirectory) return v3

        // Deep 2-level search
        val subDirs = dir.listFiles { f -> f.isDirectory } ?: emptyArray()
        for (sub in subDirs) {
            val nested = findVehiclesDir(sub)
            if (nested != null) return nested
        }
        return null
    }

    private fun calculateDirSize(dir: File): Long {
        var size = 0L
        val files = dir.listFiles() ?: return 0L
        for (f in files) {
            size += if (f.isDirectory) calculateDirSize(f) else f.length()
        }
        return size
    }

    fun startTransfer(source: DiscoveredSource) {
        viewModelScope.launch(Dispatchers.IO) {
            _isCopying.value = true
            _copyProgress.value = 0.01f
            _statusMessage.value = "Menyiapkan pemindahan file dari ${source.path}..."

            try {
                val srcDir = File(source.path)
                if (!targetDirectory.exists()) {
                    targetDirectory.mkdirs()
                }

                // Also make cnlaunch compatibility symlink/folder
                val cnlaunchDir = File(
                    Environment.getExternalStorageDirectory(),
                    "cnlaunch/X431Pro3S/966890039465/DIAGNOSTIC"
                )
                cnlaunchDir.mkdirs()

                val allFiles = mutableListOf<File>()
                collectFiles(srcDir, allFiles)
                val totalCount = allFiles.size

                var copied = 0
                for (file in allFiles) {
                    val relativePath = file.relativeTo(srcDir).path
                    val destFile = File(targetDirectory, relativePath)

                    _currentCopyFile.value = file.name
                    if (file.isDirectory) {
                        destFile.mkdirs()
                    } else {
                        destFile.parentFile?.mkdirs()
                        file.copyTo(destFile, overwrite = true)
                    }
                    copied++
                    _copyProgress.value = copied.toFloat() / totalCount
                }

                _statusMessage.value = "Pemindahan berhasil! Seluruh data kendaraan telah masuk ke aplikasi MAPLE CAR."
                refreshInstalledStatus()
            } catch (e: Exception) {
                _statusMessage.value = "Gagal memindahkan data: ${e.message}"
            } finally {
                _isCopying.value = false
            }
        }
    }

    private fun collectFiles(dir: File, list: MutableList<File>) {
        val files = dir.listFiles() ?: return
        for (f in files) {
            list.add(f)
            if (f.isDirectory) {
                collectFiles(f, list)
            }
        }
    }
}

@Composable
fun DataMoverScreen(
    onBack: () -> Unit,
    viewModel: DataMoverViewModel = hiltViewModel()
) {
    val installedBrands by viewModel.installedBrands.collectAsState()
    val discoveredSources by viewModel.discoveredSources.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val isCopying by viewModel.isCopying.collectAsState()
    val copyProgress by viewModel.copyProgress.collectAsState()
    val currentCopyFile by viewModel.currentCopyFile.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            DiagnosticTopBar(
                title = "Pindah Data Mobil (Data Mover)",
                subtitle = "Salin Data dari Flashdisk OTG / Download ke Aplikasi",
                onNavigationClick = onBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Document Guide Context Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = com.x431pro3s.core.designsystem.R.drawable.mascot_maple),
                        contentDescription = "Maple Mascot",
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Penata Data Otomatis",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Tidak perlu memindahkan folder secara manual. Fitur ini otomatis menata jalur data sesuai standar Launch X-431 ke folder MAPLE CAR.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Target Storage Status Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Status Penyimpanan Aplikasi",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        TextButton(onClick = { viewModel.refreshInstalledStatus() }) {
                            Text("Segarkan")
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Jalur Target Utama:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = viewModel.targetDirectory.absolutePath,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Merek Terpasang: ${installedBrands.size} Merek",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (installedBrands.isNotEmpty()) DiagnosticGreen else DiagnosticRed
                    )

                    if (installedBrands.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = installedBrands.joinToString(", "),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Transfer in progress box
            if (isCopying) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Sedang Memindahkan Data Mobil...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { copyProgress },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Progres: ${(copyProgress * 100).toInt()}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = currentCopyFile,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Actions & Scanner
            Button(
                onClick = { viewModel.scanForDatabases() },
                enabled = !isScanning && !isCopying,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isScanning) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Memindai...")
                } else {
                    Icon(Icons.Default.Usb, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pindai Flashdisk OTG / Folder Download")
                }
            }

            if (statusMessage.isNotBlank()) {
                Text(
                    text = statusMessage,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Discovered Sources List
            if (discoveredSources.isNotEmpty()) {
                Text(
                    text = "Sumber Database yang Ditemukan:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                discoveredSources.forEach { source ->
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = source.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = source.path,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Isi: ${source.brandCount} Merek Mobil (~${source.totalSizeMb} MB)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.startTransfer(source) },
                                enabled = !isCopying,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Pindahkan ke Aplikasi MAPLE CAR Sekarang")
                            }
                        }
                    }
                }
            }
        }
    }
}
