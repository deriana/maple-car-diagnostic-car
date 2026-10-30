package com.x431pro3s.domain.usecase

import com.x431pro3s.domain.model.*
import com.x431pro3s.domain.repository.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ReadDtcUseCase(private val repository: IDiagnosticRepository) {
    suspend operator fun invoke(): Result<List<DiagnosticTroubleCode>> {
        return repository.readDtcCodes()
    }
}

class ClearDtcUseCase(private val repository: IDiagnosticRepository) {
    suspend operator fun invoke(): Result<Boolean> {
        return repository.clearDtcCodes()
    }
}

class ObserveLiveDataUseCase(private val repository: IDiagnosticRepository) {
    operator fun invoke(): Flow<List<LiveSensorStream>> {
        return repository.observeLiveSensorStream()
    }
}

class ConnectAdapterUseCase(private val repository: IHardwareAdapterRepository) {
    suspend operator fun invoke(device: AdapterDevice): Result<Boolean> {
        return repository.connectAdapter(device)
    }
}

class GetInstalledBrandsUseCase(private val repository: IVehicleRepository) {
    operator fun invoke(): Flow<List<VehicleBrand>> {
        return repository.getInstalledBrands()
    }
}

class ValidateVinFormatUseCase @Inject constructor() {
    operator fun invoke(vin: String): Boolean {
        if (vin.length != 17) return false
        val invalidChars = setOf('I', 'O', 'Q', 'i', 'o', 'q')
        if (vin.any { it in invalidChars }) return false
        return true
    }
}
