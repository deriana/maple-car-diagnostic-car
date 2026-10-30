package com.x431pro3s.feature.vin_scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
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
import com.x431pro3s.core.designsystem.DiagnosticGreen
import com.x431pro3s.core.designsystem.DiagnosticTopBar
import com.x431pro3s.domain.usecase.ValidateVinFormatUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class VinScannerViewModel @Inject constructor(
    private val validateVin: ValidateVinFormatUseCase
) : ViewModel() {
    private val _scannedVin = MutableStateFlow<String?>(null)
    val scannedVin: StateFlow<String?> = _scannedVin.asStateFlow()

    private val _isValid = MutableStateFlow(false)
    val isValid: StateFlow<Boolean> = _isValid.asStateFlow()

    fun onVinDetected(vin: String) {
        val cleanVin = vin.uppercase().trim()
        _scannedVin.value = cleanVin
        _isValid.value = validateVin(cleanVin)
    }
}

@Composable
fun VinScannerScreen(
    onVinConfirmed: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: VinScannerViewModel = hiltViewModel()
) {
    val scannedVin by viewModel.scannedVin.collectAsState()
    val isValid by viewModel.isValid.collectAsState()
    var manualVinInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            DiagnosticTopBar(
                title = "VIN Recognition (OCR)",
                subtitle = "Vehicle Identification Number Scanner",
                onNavigationClick = onBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Camera Scan Viewfinder Simulation / Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(Color.Black, shape = RoundedCornerShape(12.dp))
                    .border(2.dp, if (isValid) DiagnosticGreen else MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Align VIN barcode or plate inside the box",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                    if (scannedVin != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = scannedVin ?: "",
                            color = if (isValid) DiagnosticGreen else Color.Yellow,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(text = "Or Enter VIN Manually:", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = manualVinInput,
                onValueChange = {
                    if (it.length <= 17) {
                        manualVinInput = it.uppercase()
                        viewModel.onVinDetected(manualVinInput)
                    }
                },
                label = { Text("17-Character VIN") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val vinToUse = scannedVin ?: manualVinInput
                    if (vinToUse.isNotBlank()) {
                        onVinConfirmed(vinToUse)
                    }
                },
                enabled = isValid,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Confirm & Decode Vehicle")
            }
        }
    }
}
