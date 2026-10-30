package com.x431pro3s.feature.vehicle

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
import androidx.compose.ui.text.font.FontWeight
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
    var selectedRegion by remember { mutableStateOf<VehicleRegion?>(null) }

    val filteredBrands = remember(brands, selectedRegion) {
        if (selectedRegion == null) brands else brands.filter { it.region == selectedRegion }
    }

    Scaffold(
        topBar = {
            DiagnosticTopBar(
                title = "Select Vehicle Brand",
                subtitle = "Total Brands Available: ${brands.size}",
                onNavigationClick = onBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            ScrollableTabRow(
                selectedTabIndex = when (selectedRegion) {
                    null -> 0
                    VehicleRegion.ASIA -> 1
                    VehicleRegion.EUROPE -> 2
                    VehicleRegion.AMERICA -> 3
                    VehicleRegion.CHINA -> 4
                    VehicleRegion.HEAVY_DUTY -> 5
                },
                edgePadding = 16.dp
            ) {
                Tab(selected = selectedRegion == null, onClick = { selectedRegion = null }, text = { Text("ALL") })
                Tab(selected = selectedRegion == VehicleRegion.ASIA, onClick = { selectedRegion = VehicleRegion.ASIA }, text = { Text("ASIA") })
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
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.x431pro3s.core.designsystem.R.drawable.mascot_maple),
                            contentDescription = "Maple Mascot",
                            modifier = Modifier.size(130.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Database Kendaraan Belum Ditemukan",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Salin folder 'maplecar' atau 'cnlaunch' ke memori internal HP (/sdcard/maplecar/) untuk memuat data scan mobil.",
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 140.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredBrands) { brand ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .clickable { onSelectBrand(brand.id) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = brand.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                val latestVersion = brand.latestVersion
                                if (latestVersion != null) {
                                    Text(
                                        text = latestVersion,
                                        fontSize = 11.sp,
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
