package com.x431pro3s.data

import com.x431pro3s.diagnostic.VehicleDatabaseLoader
import com.x431pro3s.domain.model.VehicleBrand
import com.x431pro3s.domain.model.VehicleRegion
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RepositoryTest {

    private val dbLoader: VehicleDatabaseLoader = mockk()
    private val vehicleRepository = VehicleRepositoryImpl(dbLoader)

    @Test
    fun `getInstalledBrands returns brands from database loader`() = runTest {
        val sampleBrands = listOf(
            VehicleBrand("TOYOTA", "TOYOTA", VehicleRegion.ASIA, installedVersions = listOf("V49.18")),
            VehicleBrand("HONDA", "HONDA", VehicleRegion.ASIA, installedVersions = listOf("V46.20"))
        )
        coEvery { dbLoader.loadInstalledBrands() } returns sampleBrands

        val result = vehicleRepository.getInstalledBrands().first()
        assertEquals(2, result.size)
        assertEquals("TOYOTA", result[0].name)
        assertEquals("HONDA", result[1].name)
    }

    @Test
    fun `getSystemsForModel returns standard vehicle ECUs`() = runTest {
        val systems = vehicleRepository.getSystemsForModel("model_1")
        assertEquals(4, systems.size)
        assertEquals("Engine Control Module (ECM/PCM)", systems[0].systemName)
    }
}
