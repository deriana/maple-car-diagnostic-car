package com.x431pro3s.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.x431pro3s.core.designsystem.DiagnosticTopBar

@Composable
fun SettingsScreen(
    onBack: () -> Unit
) {
    var isMetricUnit by remember { mutableStateOf(true) }
    var expirationReminderEnabled by remember { mutableStateOf(false) } // Default unchecked per docx
    var selectedLanguage by remember { mutableStateOf("English") }

    Scaffold(
        topBar = {
            DiagnosticTopBar(
                title = "Workshop Settings",
                subtitle = "Diagnostic Units & Offline Behavior",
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

            Divider(modifier = Modifier.padding(vertical = 16.dp))

            Text(text = "License & Notifications", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Expiration Reminder", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = "Show subscription expiration warnings (Disabled for offline database mode)",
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
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "cnlaunch/X431Pro3S/966890039465/DIAGNOSTIC/VEHICLES/",
                fontSize = 13.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
