#!/usr/bin/env bash
# ==============================================================================
# MAPLE CAR - Script Khusus Pemindah & Penata Data Mobil (Data Mover)
# ==============================================================================
# Sesuai panduan dokumen:
# Memindahkan folder database kendaraan dari Flashdisk / PC ke Memori Internal HP
# dengan penataan folder yang tepat untuk aplikasi utama MAPLE CAR:
# /storage/emulated/0/maplecar/966890039465/DIAGNOSTIC/VEHICLES/
# ==============================================================================

set -e

# 1. Deteksi ADB
if command -v adb >/dev/null 2>&1; then
    ADB="adb"
elif [ -f "/home/deryana/Android/Sdk/platform-tools/adb" ]; then
    ADB="/home/deryana/Android/Sdk/platform-tools/adb"
else
    echo "[-] Error: Program ADB tidak ditemukan."
    exit 1
fi

echo "========================================================"
echo "      MAPLE CAR - DATA MOVER BASIS DATA MOBIL           "
echo "========================================================"

# 2. Cek Koneksi HP
$ADB start-server >/dev/null 2>&1
DEVICES=$($ADB devices | grep -v "List" | grep "device" | awk '{print $1}')

if [ -z "$DEVICES" ]; then
    echo "[-] PERINGATAN: Tidak ada HP Android yang terdeteksi via USB Debugging."
    echo "    1. Hubungkan HP ke laptop dengan kabel USB."
    echo "    2. Pastikan USB Debugging di Opsi Pengembang sudah aktif."
    echo "    3. Izinkan akses pada layar HP, lalu jalankan ulang script ini."
    exit 1
fi

DEVICE_NAME=$($ADB shell getprop ro.product.model 2>/dev/null | tr -d '\r')
echo "[+] HP Terhubung  : $DEVICE_NAME"

# 3. Tentukan Sumber Data (Flashdisk / Folder PC)
SOURCE_DIR="$1"

if [ -z "$SOURCE_DIR" ]; then
    echo "[*] Mencari sumber data database mobil..."
    
    # Cek apakah ada Flashdisk USB yang terpasang di komputer
    USB_CANDIDATE=$(find /media/$USER /run/media/$USER -maxdepth 3 -type d \( -iname "cnlaunch" -o -iname "maplecar" \) 2>/dev/null | head -n 1 || true)
    
    if [ -n "$USB_CANDIDATE" ] && [ -d "$USB_CANDIDATE" ]; then
        SOURCE_DIR="$USB_CANDIDATE"
        echo "[+] Ditemukan database pada Flashdisk USB: $SOURCE_DIR"
    elif [ -d "/home/deryana/Dokumen/REVERSE ENGINERING/maplecar_siap_hp/maplecar" ]; then
        SOURCE_DIR="/home/deryana/Dokumen/REVERSE ENGINERING/maplecar_siap_hp/maplecar"
        echo "[+] Menggunakan paket hemat siap pakai (2.06 GB): $SOURCE_DIR"
    elif [ -d "/home/deryana/Dokumen/REVERSE ENGINERING/cnlaunch" ]; then
        SOURCE_DIR="/home/deryana/Dokumen/REVERSE ENGINERING/cnlaunch"
        echo "[+] Menggunakan master database cnlaunch: $SOURCE_DIR"
    else
        echo "[-] Tidak menemukan folder database otomatis."
        echo "    Gunakan: ./pindah_data_mobil.sh /jalur/ke/folder_cnlaunch"
        exit 1
    fi
fi

if [ ! -d "$SOURCE_DIR" ]; then
    echo "[-] Error: Folder sumber tidak ditemukan: $SOURCE_DIR"
    exit 1
fi

echo "[+] Sumber Data   : $SOURCE_DIR"

# 4. Cari sub-folder VEHICLES di dalam sumber
VEHICLES_SRC=""
if [ -d "$SOURCE_DIR/966890039465/DIAGNOSTIC/VEHICLES" ]; then
    VEHICLES_SRC="$SOURCE_DIR/966890039465/DIAGNOSTIC/VEHICLES"
elif [ -d "$SOURCE_DIR/X431Pro3S/966890039465/DIAGNOSTIC/VEHICLES" ]; then
    VEHICLES_SRC="$SOURCE_DIR/X431Pro3S/966890039465/DIAGNOSTIC/VEHICLES"
elif [ -d "$SOURCE_DIR/DIAGNOSTIC/VEHICLES" ]; then
    VEHICLES_SRC="$SOURCE_DIR/DIAGNOSTIC/VEHICLES"
else
    # Auto cari direktori VEHICLES
    FOUND_V=$(find "$SOURCE_DIR" -type d -name "VEHICLES" 2>/dev/null | head -n 1 || true)
    if [ -n "$FOUND_V" ]; then
        VEHICLES_SRC="$FOUND_V"
    else
        VEHICLES_SRC="$SOURCE_DIR"
    fi
fi

echo "[+] Folder Mobil  : $VEHICLES_SRC"

# Hitung jumlah merek mobil
TOTAL_BRANDS=$(find "$VEHICLES_SRC" -maxdepth 1 -mindepth 1 -type d | wc -l)
echo "[+] Total Merek   : $TOTAL_BRANDS merek kendaraan ditemukan"
echo ""

# 5. Buat struktur folder standar di HP
TARGET_MAPLE="/storage/emulated/0/maplecar/966890039465/DIAGNOSTIC/VEHICLES"
TARGET_CNLAUNCH="/storage/emulated/0/cnlaunch/X431Pro3S/966890039465/DIAGNOSTIC"

echo "[1/4] Menyiapkan struktur folder di memori internal HP..."
$ADB shell "mkdir -p '$TARGET_MAPLE'"
$ADB shell "mkdir -p '$TARGET_CNLAUNCH'"

# 6. Salin Data ke HP
echo "[2/4] Memindahkan data mobil ke: $TARGET_MAPLE ..."
echo "      (Proses pemindahan sedang berlangsung, mohon tunggu...)"

# Kirim folder ke HP
$ADB push "$VEHICLES_SRC/." "$TARGET_MAPLE/"

# Buat symbolic link ke cnlaunch untuk kompatibilitas ganda tanpa memakan kuota ganda
$ADB shell "ln -s '$TARGET_MAPLE' '$TARGET_CNLAUNCH/VEHICLES' 2>/dev/null || true"

echo "[+] Seluruh data mobil berhasil dipindahkan!"

# 7. Aktifkan Izin Akses Penyimpanan Penuh (Scoped Storage Android 11+)
echo "[3/4] Memverifikasi izin penyimpanan MANAGE_EXTERNAL_STORAGE..."
$ADB shell appops set com.x431pro3s.app.debug MANAGE_EXTERNAL_STORAGE allow >/dev/null 2>&1 || true

# 8. Muat Ulang Aplikasi Utama (Auto Refresh seperti trik 'Hapus Data' pada dokumen)
echo "[4/4] Memuat ulang aplikasi MAPLE CAR di layar HP..."
$ADB shell am force-stop com.x431pro3s.app.debug >/dev/null 2>&1 || true
sleep 1
$ADB shell am start -n com.x431pro3s.app.debug/com.x431pro3s.app.MainActivity >/dev/null 2>&1

echo ""
echo "========================================================"
echo "  [SELESAI] DATA MOBIL BERHASIL DIPINDAHKAN KE HP!      "
echo "========================================================"
echo "Daftar mobil sekarang langsung muncul di layar HP Anda."
echo "Jalur utama: $TARGET_MAPLE"
