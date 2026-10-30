package com.x431pro3s.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.x431pro3s.core.designsystem.DiagnosticTopBar

@Composable
fun SettingsScreen(
    onNavigateToDataMover: () -> Unit = {},
    onBack: () -> Unit
) {
    var isMetricUnit by remember { mutableStateOf(true) }
    var expirationReminderEnabled by remember { mutableStateOf(false) } // Default unchecked per docx
    var selectedLanguage by remember { mutableStateOf("English / Indonesia") }

    Scaffold(
        topBar = {
            DiagnosticTopBar(
                title = "Workshop Settings",
                subtitle = "Diagnostic Units & Storage Configuration",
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
            // Mascot Header Info
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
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
                            text = "MAPLE CAR System Info",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Versi: 11.027-KOTLIN (Offline Diagnostic Edition)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(text = "Measurement & Display", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Unit of Measurement", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (isMetricUnit) "Metric (km/h, °C, kPa, bar)" else "English (mph, °F, psi)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Switch(
                    checked = isMetricUnit,
                    onCheckedChange = { isMetricUnit = it }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Subscription Expiry Check", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = "Show subscription expiration warnings (Disabled for offline mode)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Switch(
                    checked = expirationReminderEnabled,
                    onCheckedChange = { expirationReminderEnabled = it }
                )
            }

            Divider(modifier = Modifier.padding(vertical = 16.dp))

            Text(text = "Diagnostic Storage Path", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Primary Path (Maple Car):",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "maplecar/966890039465/DIAGNOSTIC/VEHICLES/",
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Fallback Paths (Compatible):",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Text(
                text = "cnlaunch/maplecar/...\ncnlaunch/X431Pro3S/966890039465/DIAGNOSTIC/VEHICLES/",
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Alat Pemindah Data Mobil (Data Mover)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Salin data kendaraan dari Flashdisk OTG atau folder Download langsung ke penyimpanan aplikasi tanpa repot atur folder manual.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onNavigateToDataMover,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Buka Alat Pindah Data Mobil")
                    }
                }
            }
        }
    }
}
