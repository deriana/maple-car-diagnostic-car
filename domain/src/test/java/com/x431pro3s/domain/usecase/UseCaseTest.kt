package com.x431pro3s.domain.usecase

import com.x431pro3s.domain.model.DiagnosticTroubleCode
import com.x431pro3s.domain.repository.IDiagnosticRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class UseCaseTest {

    private val diagnosticRepository: IDiagnosticRepository = mockk()
    private val readDtcUseCase = ReadDtcUseCase(diagnosticRepository)
    private val clearDtcUseCase = ClearDtcUseCase(diagnosticRepository)
    private val validateVinUseCase = ValidateVinFormatUseCase()

    @Test
    fun `validateVinFormat returns true for valid 17-char VIN`() {
        val validVin = "1HGCR2F83HA000000"
        assertTrue(validateVinUseCase(validVin))
    }

    @Test
    fun `validateVinFormat returns false for invalid length`() {
        val shortVin = "1HGCR2F83HA0"
        assertFalse(validateVinUseCase(shortVin))
    }

    @Test
    fun `validateVinFormat returns false when containing prohibited characters I, O, Q`() {
        val vinWithI = "1HGCR2F83IA000000"
        val vinWithO = "1HGCR2F83OA000000"
        val vinWithQ = "1HGCR2F83QA000000"
        assertFalse(validateVinUseCase(vinWithI))
        assertFalse(validateVinUseCase(vinWithO))
        assertFalse(validateVinUseCase(vinWithQ))
    }

    @Test
    fun `readDtcUseCase returns list of DTCs successfully`() = runTest {
        val expectedCodes = listOf(
            DiagnosticTroubleCode("P0100", "Mass Air Flow Circuit Malfunction", "Engine")
        )
        coEvery { diagnosticRepository.readDtcCodes() } returns Result.success(expectedCodes)

        val result = readDtcUseCase()
        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull()?.size)
        assertEquals("P0100", result.getOrNull()?.first()?.code)
    }

    @Test
    fun `clearDtcUseCase returns success when repository succeeds`() = runTest {
        coEvery { diagnosticRepository.clearDtcCodes() } returns Result.success(true)

        val result = clearDtcUseCase()
        assertTrue(result.isSuccess)
        assertTrue(result.getOrDefault(false))
    }
}
