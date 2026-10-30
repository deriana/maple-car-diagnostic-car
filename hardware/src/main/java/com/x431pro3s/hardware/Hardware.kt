package com.x431pro3s.hardware

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import com.x431pro3s.core.common.AppLogger
import com.x431pro3s.domain.model.AdapterConnectionType
import com.x431pro3s.domain.model.AdapterDevice
import com.x431pro3s.domain.model.DiagnosticSessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.FileDescriptor
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Standard Bluetooth Serial Port Profile (SPP) UUID used by EasyDiag / DBSCar dongles.
 */
val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

interface IHardwareCommunicationChannel {
    val connectionState: StateFlow<DiagnosticSessionState>
    suspend fun open(address: String): Result<Boolean>
    suspend fun sendData(bytes: ByteArray): Result<Unit>
    suspend fun receiveData(buffer: ByteArray): Int
    suspend fun close()
    fun getInputStream(): InputStream?
    fun getOutputStream(): OutputStream?
}

@Singleton
class BluetoothConnectionManager @Inject constructor() : IHardwareCommunicationChannel {
    private val _connectionState = MutableStateFlow<DiagnosticSessionState>(DiagnosticSessionState.Idle)
    override val connectionState: StateFlow<DiagnosticSessionState> = _connectionState.asStateFlow()

    private var bluetoothSocket: BluetoothSocket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null

    @SuppressLint("MissingPermission")
    override suspend fun open(address: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val adapter = BluetoothAdapter.getDefaultAdapter()
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth adapter not available on this device"))

        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Bluetooth is disabled"))
        }

        _connectionState.value = DiagnosticSessionState.Connecting("Connecting to $address via SPP...")

        try {
            val device: BluetoothDevice = adapter.getRemoteDevice(address)
            // Cancel discovery before connecting as recommended in Android Bluetooth API
            adapter.cancelDiscovery()

            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.connect()

            bluetoothSocket = socket
            inputStream = socket.inputStream
            outputStream = socket.outputStream

            val connectedDevice = AdapterDevice(
                address = address,
                name = device.name ?: "EasyDiag Adapter",
                serialNumber = parseSerialFromDeviceName(device.name ?: ""),
                connectionType = AdapterConnectionType.BLUETOOTH_SPP,
                isPaired = true,
                isConnected = true
            )
            _connectionState.value = DiagnosticSessionState.Connected(connectedDevice)
            AppLogger.i("BluetoothManager", "Connected successfully to ${device.name} ($address)")
            Result.success(true)
        } catch (e: Exception) {
            AppLogger.e("BluetoothManager", "Failed to connect to $address", e)
            _connectionState.value = DiagnosticSessionState.Error("Connection failed: ${e.message}")
            close()
            Result.failure(e)
        }
    }

    override suspend fun sendData(bytes: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val stream = outputStream ?: return@withContext Result.failure(IllegalStateException("Output stream not open"))
            stream.write(bytes)
            stream.flush()
            Result.success(Unit)
        } catch (e: Exception) {
            AppLogger.e("BluetoothManager", "Error sending data to adapter", e)
            Result.failure(e)
        }
    }

    override suspend fun receiveData(buffer: ByteArray): Int = withContext(Dispatchers.IO) {
        try {
            val stream = inputStream ?: return@withContext -1
            stream.read(buffer)
        } catch (e: Exception) {
            AppLogger.e("BluetoothManager", "Error receiving data from adapter", e)
            -1
        }
    }

    override suspend fun close(): Unit = withContext(Dispatchers.IO) {
        try {
            inputStream?.close()
            outputStream?.close()
            bluetoothSocket?.close()
        } catch (e: Exception) {
            AppLogger.w("BluetoothManager", "Error closing socket", e)
        } finally {
            inputStream = null
            outputStream = null
            bluetoothSocket = null
            _connectionState.value = DiagnosticSessionState.Idle
        }
    }

    override fun getInputStream(): InputStream? = inputStream
    override fun getOutputStream(): OutputStream? = outputStream

    private fun parseSerialFromDeviceName(name: String): String {
        val match = Regex("\\b(96\\d{10})\\b").find(name)
        return match?.value ?: name
    }
}

/**
 * Native JNI Wrapper for physical serial port (matching libserial_port.so).
 */
class NativeSerialPortDriver {
    companion object {
        init {
            try {
                System.loadLibrary("serial_port")
            } catch (e: UnsatisfiedLinkError) {
                AppLogger.w("NativeSerialPortDriver", "libserial_port.so not loaded: ${e.message}")
            }
        }
    }

    external fun open(path: String, baudrate: Int, flags: Int): FileDescriptor?
    external fun close()
    external fun serialPortCheck(path: String): Int
}
