package com.x431pro3s.feature.vehicle

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.x431pro3s.core.designsystem.DiagnosticTopBar
import com.x431pro3s.domain.model.VehicleBrand
import com.x431pro3s.domain.model.VehicleRegion
import com.x431pro3s.domain.repository.IVehicleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.io.File
import javax.inject.Inject

@HiltViewModel
class VehicleViewModel @Inject constructor(
    vehicleRepository: IVehicleRepository
) : ViewModel() {
    val brands: StateFlow<List<VehicleBrand>> = vehicleRepository.getInstalledBrands()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@Composable
fun VehicleScreen(
    onSelectBrand: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: VehicleViewModel = hiltViewModel()
) {
    val brands by viewModel.brands.collectAsState()
    var selectedRegion by remember { mutableStateOf(VehicleRegion.ASIA) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredBrands = remember(brands, selectedRegion, searchQuery) {
        brands.filter { brand ->
            val matchesRegion = brand.region == selectedRegion
            val matchesSearch = if (searchQuery.isBlank()) true else {
                brand.name.contains(searchQuery, ignoreCase = true)
            }
            matchesRegion && matchesSearch
        }
    }

    Scaffold(
        topBar = {
            DiagnosticTopBar(
                title = "Vehicle Selection",
                subtitle = "Choose Manufacturer Diagnostic Module",
                onNavigationClick = onBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Region Filter Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedRegion.ordinal,
                edgePadding = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(selected = selectedRegion == VehicleRegion.ASIA, onClick = { selectedRegion = VehicleRegion.ASIA }, text = { Text("ASIA / WORKSHOP") })
                Tab(selected = selectedRegion == VehicleRegion.EUROPE, onClick = { selectedRegion = VehicleRegion.EUROPE }, text = { Text("EUROPE") })
                Tab(selected = selectedRegion == VehicleRegion.AMERICA, onClick = { selectedRegion = VehicleRegion.AMERICA }, text = { Text("AMERICA") })
                Tab(selected = selectedRegion == VehicleRegion.CHINA, onClick = { selectedRegion = VehicleRegion.CHINA }, text = { Text("CHINA") })
                Tab(selected = selectedRegion == VehicleRegion.HEAVY_DUTY, onClick = { selectedRegion = VehicleRegion.HEAVY_DUTY }, text = { Text("HEAVY DUTY") })
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredBrands.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Image(
                            painter = painterResource(id = com.x431pro3s.core.designsystem.R.drawable.mascot_maple),
                            contentDescription = "Maple Mascot",
                            modifier = Modifier.size(130.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Tidak Ada Data Kendaraan di Tab Ini",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Coba pilih tab 'ASIA / WORKSHOP' untuk melihat mobil Jepang/Korea & Reset Servis.",
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 130.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredBrands) { brand ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(125.dp)
                                .clickable { onSelectBrand(brand.id) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val bitmap = remember(brand.iconPath) {
                                    val path = brand.iconPath
                                    if (path != null && File(path).exists()) {
                                        try {
                                            BitmapFactory.decodeFile(path)?.asImageBitmap()
                                        } catch (e: Exception) {
                                            null
                                        }
                                    } else null
                                }

                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap,
                                        contentDescription = brand.name,
                                        modifier = Modifier.size(54.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.DirectionsCar,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = brand.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                                val latestVersion = brand.latestVersion
                                if (latestVersion != null) {
                                    Text(
                                        text = latestVersion,
                                        fontSize = 10.sp,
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
}
