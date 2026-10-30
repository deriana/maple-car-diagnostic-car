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
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Standard Bluetooth Serial Port Profile (SPP) UUID used by EasyDiag / DBSCar / OBD2 dongles.
 */
val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

interface IHardwareCommunicationChannel {
    val connectionState: StateFlow<DiagnosticSessionState>
    suspend fun open(address: String): Result<Boolean>
    suspend fun sendData(bytes: ByteArray): Result<Unit>
    suspend fun receiveData(buffer: ByteArray): Int
    suspend fun sendCommand(command: String, timeoutMs: Long = 1500): Result<String>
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
    private var currentAddress: String? = null

    /**
     * Scans real Bluetooth devices bonded (paired) with the Android device.
     */
    @SuppressLint("MissingPermission")
    fun scanDevices(): List<AdapterDevice> {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return emptyList()
        val result = mutableListOf<AdapterDevice>()

        try {
            val bondedDevices = adapter.bondedDevices ?: emptySet()
            for (device in bondedDevices) {
                val name = device.name ?: "Unknown Device"
                val serial = parseSerialFromDeviceName(name)
                val isConn = (bluetoothSocket?.isConnected == true && currentAddress == device.address)
                result.add(
                    AdapterDevice(
                        address = device.address,
                        name = name,
                        serialNumber = serial,
                        connectionType = AdapterConnectionType.BLUETOOTH_SPP,
                        isPaired = true,
                        isConnected = isConn
                    )
                )
            }
        } catch (e: SecurityException) {
            AppLogger.w("BluetoothManager", "Missing bluetooth permission during device scan: ${e.message}")
        }

        // Sort so EasyDiag / DBSCar or 12-digit serial numbers appear at the top
        return result.sortedWith(compareByDescending<AdapterDevice> {
            it.name.contains("EasyDiag", ignoreCase = true) ||
                    it.name.contains("DBSCar", ignoreCase = true) ||
                    it.name.contains("OBD", ignoreCase = true) ||
                    Regex("^96\\d{10}").containsMatchIn(it.name)
        }.thenBy { it.name })
    }

    @SuppressLint("MissingPermission")
    override suspend fun open(address: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val adapter = BluetoothAdapter.getDefaultAdapter()
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth adapter tidak tersedia di HP ini"))

        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Bluetooth di HP belum aktif. Silakan aktifkan Bluetooth."))
        }

        _connectionState.value = DiagnosticSessionState.Connecting("Menghubungkan ke $address via Bluetooth...")

        try {
            val device: BluetoothDevice = adapter.getRemoteDevice(address)
            try {
                adapter.cancelDiscovery()
            } catch (e: Exception) {
                // Ignore
            }

            var socket: BluetoothSocket? = null
            var lastException: Exception? = null

            // Method 1: Insecure RFCOMM (Best compatibility for Android 10/11/12+ with EasyDiag/OBD2)
            try {
                AppLogger.i("BluetoothManager", "Trying Method 1: createInsecureRfcommSocketToServiceRecord...")
                val s = device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
                s.connect()
                socket = s
                AppLogger.i("BluetoothManager", "Method 1 connection success!")
            } catch (e1: Exception) {
                lastException = e1
                AppLogger.w("BluetoothManager", "Method 1 failed: ${e1.message}")
            }

            // Method 2: Standard Secure RFCOMM
            if (socket == null || !socket.isConnected) {
                try {
                    AppLogger.i("BluetoothManager", "Trying Method 2: createRfcommSocketToServiceRecord...")
                    val s = device.createRfcommSocketToServiceRecord(SPP_UUID)
                    s.connect()
                    socket = s
                    AppLogger.i("BluetoothManager", "Method 2 connection success!")
                } catch (e2: Exception) {
                    lastException = e2
                    AppLogger.w("BluetoothManager", "Method 2 failed: ${e2.message}")
                }
            }

            // Method 3: Direct channel 1 reflection fallback (Official Launch X-431 fallback implementation)
            if (socket == null || !socket.isConnected) {
                try {
                    AppLogger.i("BluetoothManager", "Trying Method 3: Reflection createRfcommSocket(1)...")
                    val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                    val s = m.invoke(device, 1) as BluetoothSocket
                    s.connect()
                    socket = s
                    AppLogger.i("BluetoothManager", "Method 3 connection success!")
                } catch (e3: Exception) {
                    lastException = e3
                    AppLogger.w("BluetoothManager", "Method 3 failed: ${e3.message}")
                }
            }

            if (socket == null || !socket.isConnected) {
                val err = "Gagal terhubung ke $address. Pastikan dongle terpasang di soket OBD2 mobil dan kontak posisi ON."
                _connectionState.value = DiagnosticSessionState.Error(err)
                return@withContext Result.failure(lastException ?: IOException(err))
            }

            bluetoothSocket = socket
            inputStream = socket.inputStream
            outputStream = socket.outputStream
            currentAddress = address

            val devName = try { device.name ?: "EasyDiag Adapter" } catch (e: Exception) { "EasyDiag Adapter" }
            val connectedDevice = AdapterDevice(
                address = address,
                name = devName,
                serialNumber = parseSerialFromDeviceName(devName),
                connectionType = AdapterConnectionType.BLUETOOTH_SPP,
                isPaired = true,
                isConnected = true
            )
            _connectionState.value = DiagnosticSessionState.Connected(connectedDevice)
            AppLogger.i("BluetoothManager", "Connected successfully to $devName ($address)")
            Result.success(true)
        } catch (e: Exception) {
            AppLogger.e("BluetoothManager", "Failed to connect to $address", e)
            _connectionState.value = DiagnosticSessionState.Error("Koneksi gagal: ${e.message}")
            close()
            Result.failure(e)
        }
    }

    override suspend fun sendData(bytes: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val stream = outputStream ?: return@withContext Result.failure(IllegalStateException("Output stream belum terbuka"))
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

    override suspend fun sendCommand(command: String, timeoutMs: Long): Result<String> = withContext(Dispatchers.IO) {
        try {
            val streamOut = outputStream ?: return@withContext Result.failure(IllegalStateException("Koneksi dongle belum terhubung"))
            val streamIn = inputStream ?: return@withContext Result.failure(IllegalStateException("Koneksi dongle belum terhubung"))

            // Clear any lingering bytes in buffer
            while (streamIn.available() > 0) {
                streamIn.read()
            }

            // Write command terminated with CR
            val bytes = (command.trim() + "\r").toByteArray(Charsets.US_ASCII)
            streamOut.write(bytes)
            streamOut.flush()

            val response = StringBuilder()
            val startTime = System.currentTimeMillis()
            val buf = ByteArray(128)

            while (System.currentTimeMillis() - startTime < timeoutMs) {
                if (streamIn.available() > 0) {
                    val count = streamIn.read(buf)
                    if (count > 0) {
                        val chunk = String(buf, 0, count, Charsets.US_ASCII)
                        response.append(chunk)
                        if (response.contains(">")) {
                            break
                        }
                    }
                } else {
                    kotlinx.coroutines.delay(20)
                }
            }

            val resultStr = response.toString().replace(">", "").trim()
            if (resultStr.isBlank() && System.currentTimeMillis() - startTime >= timeoutMs) {
                return@withContext Result.failure(IOException("Timeout: Tidak ada respon dari ECU mobil"))
            }
            Result.success(resultStr)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun close(): Unit = withContext(Dispatchers.IO) {
        try {
            inputStream?.close()
            outputStream?.close()
            bluetoothSocket?.close()
        } catch (e: Exception) {
            AppLogger.w("BluetoothManager", "Error closing socket: ${e.message}")
        } finally {
            inputStream = null
            outputStream = null
            bluetoothSocket = null
            currentAddress = null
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
