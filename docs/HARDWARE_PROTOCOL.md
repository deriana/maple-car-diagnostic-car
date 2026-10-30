# 🔌 HARDWARE COMMUNICATION PROTOCOL SPECIFICATION
**Hardware Target:** Launch EasyDiag / DBSCar / SmartBox OBD2 Bluetooth Adapter  
**Software Implementation:** `:hardware` (`BluetoothConnectionManager`, `NativeSerialPortDriver`)  

---

## 1. Physical & Wireless Transport
1. **Bluetooth Classic (RFCOMM SPP):**
   * **UUID:** `00001101-0000-1000-8000-00805F9B34FB` (Standard Serial Port Profile).
   * **Baud Rate Emulasi:** 115200 bps, 8 data bits, 1 stop bit, no parity (8-N-1).
   * **Device Discovery Name:** Format `966890039465` atau `EasyDiag-966890039465` (12 digit serial number).
2. **Serial Port Driver (`/dev/ttyHS*` / `/dev/ttyS*`):**
   * Diimplementasikan melalui JNI `libserial_port.so` (`Java_com_cnlaunch_physics_serialport_SerialPort_open`).
   * Digunakan bila software dijalankan pada tablet terdedikasi Launch yang memiliki hardware UART langsung ke modul OBD.

---

## 2. Framing Paket DPU (Diagnostic Processing Unit)
Data yang dikirimkan antara aplikasi Android dan adaptor OBD2 dibungkus dalam frame biner:

| Byte Offset | Nama Field | Panjang | Deskripsi |
| :--- | :--- | :--- | :--- |
| `0x00 - 0x01` | **Preamble / Sync** | 2 bytes | Header sinkronisasi biner (`0x55 0xAA`) |
| `0x02 - 0x03` | **Length** | 2 bytes | Panjang total paket data (Big Endian) |
| `0x04` | **Command ID** | 1 byte | Kode perintah (Misal: 0x21 Read DTC, 0x22 Live Data) |
| `0x05` | **Sub-Command** | 1 byte | Mode protokol (CAN-Bus 500k, K-Line 10.4k, ISO 9141) |
| `0x06 - N` | **Payload / Data** | N bytes | Parameter OBD2 PID atau UDS Diagnostic Message |
| `N + 1` | **Checksum / CRC** | 1 byte | XOR atau 8-bit sum dari offset 0x02 hingga N |

---

## 3. Alur State Machine Koneksi

```mermaid
stateDiagram-v2
    [*] --> Idle: Inisialisasi
    Idle --> Scanning: Memindai Perangkat
    Scanning --> Connecting: Ditemukan Dongle (SPP UUID)
    Connecting --> Connected: Handshake Berhasil
    Connecting --> Error: Timeout / Gagal Pasang
    Error --> Idle: Reset State
    Connected --> InDiagnostic: Sesi Diagnosa Dimulai
    InDiagnostic --> Connected: Selesai Diagnosa
    Connected --> Idle: Putus Sambungan (closeDevice)
```
