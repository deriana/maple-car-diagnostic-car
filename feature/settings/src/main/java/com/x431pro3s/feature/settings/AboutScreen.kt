package com.x431pro3s.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.x431pro3s.core.designsystem.DiagnosticTopBar

@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            DiagnosticTopBar(
                title = "Tentang Aplikasi",
                subtitle = "Informasi Pengembang & Spesifikasi Sistem",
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
            // Header Card with Mascot
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = com.x431pro3s.core.designsystem.R.drawable.mascot_maple),
                        contentDescription = "Maple Mascot",
                        modifier = Modifier.size(90.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "MAPLE CAR",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Automotive Diagnostic Workstation",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "Versi 11.027-KOTLIN",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Developer Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Pengembang Aplikasi (Developer)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    DetailRow(label = "Developer Utama", value = "Hideri")
                    DetailRow(label = "Peran", value = "Lead Developer & Automotive Systems Engineer")
                    DetailRow(label = "Proyek", value = "Modernisasi & Rekonstruksi Ekosistem Diagnostik X-431")
                }
            }

            // System Specifications Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Spesifikasi & Rincian Aplikasi",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    DetailRow(label = "Nama Aplikasi", value = "MAPLE CAR Diagnostic Workstation")
                    DetailRow(label = "Package ID", value = "com.x431pro3s.app")
                    DetailRow(label = "Basis Arsitektur", value = "Kotlin Native, Jetpack Compose, Clean Architecture, Hilt DI")
                    DetailRow(label = "Protokol Diagnostik", value = "UDS, ISO 15765-4 (CAN Bus), ISO 9141-2, KWP2000 (K-Line)")
                    DetailRow(label = "Perangkat Komunikasi", value = "Bluetooth SPP (DBSCar / EasyDiag Dongle)")
                    DetailRow(label = "Nomor Seri Alat", value = "966890039465")
                    DetailRow(label = "Kompatibilitas OS", value = "Android 7.0 hingga Android 14+ (Target SDK 34)")
                    DetailRow(label = "Akses Penyimpanan", value = "Scoped Storage & MANAGE_EXTERNAL_STORAGE Ready")
                }
            }

            // Storage & Database Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Basis Data Diagnostik (Offline Database)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    DetailRow(label = "Status Database", value = "Offline Tanpa Membutuhkan Internet")
                    DetailRow(label = "Kapasitas Terpasang", value = "2.06 GB (Paket Hemat Mobil Populer & Modul Reset)")
                    DetailRow(label = "Jalur Utama", value = "/storage/emulated/0/maplecar/966890039465/DIAGNOSTIC/VEHICLES/")
                    DetailRow(label = "Jalur Kompatibilitas", value = "/storage/emulated/0/cnlaunch/X431Pro3S/...")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
