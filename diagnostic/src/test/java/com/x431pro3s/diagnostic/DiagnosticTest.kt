package com.x431pro3s.diagnostic

import com.x431pro3s.domain.model.VehicleBrand
import com.x431pro3s.domain.model.VehicleRegion
import com.x431pro3s.hardware.IHardwareCommunicationChannel
import com.x431pro3s.security.SecurityAuthenticationManager
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class DiagnosticTest {

    private val hardwareChannel: IHardwareCommunicationChannel = mockk(relaxed = true)
    private val securityManager: SecurityAuthenticationManager = mockk(relaxed = true)
    private val dbLoader: VehicleDatabaseLoader = mockk(relaxed = true)

    private val diagnosticEngine = DiagnosticEngine(hardwareChannel, securityManager, dbLoader)

    @Test
    fun `startSession fails when license verification fails`() = runTest {
        val brand = VehicleBrand("TOYOTA", "TOYOTA", VehicleRegion.ASIA)
        coEvery { dbLoader.getVehiclesRootDirectory(any()) } returns File("/tmp/test_vehicles")
        coEvery { securityManager.verifyVehicleModuleLicense(any(), any()) } returns false

        val result = diagnosticEngine.startSession(brand, "V49.18", "ENGINE")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is SecurityException)
    }

    @Test
    fun `startSession succeeds when license is verified`() = runTest {
        val brand = VehicleBrand("TOYOTA", "TOYOTA", VehicleRegion.ASIA)
        coEvery { dbLoader.getVehiclesRootDirectory(any()) } returns File("/tmp/test_vehicles")
        coEvery { securityManager.verifyVehicleModuleLicense(any(), any()) } returns true

        val result = diagnosticEngine.startSession(brand, "V49.18", "ENGINE")
        assertTrue(result.isSuccess)
    }
}
