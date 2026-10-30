#!/usr/bin/env bash
# ==============================================================================
# MAPLE CAR - One-Click Installer & Database Deployer for Android
# ==============================================================================

set -e

# Find ADB binary
if command -v adb >/dev/null 2>&1; then
    ADB="adb"
elif [ -f "/home/deryana/Android/Sdk/platform-tools/adb" ]; then
    ADB="/home/deryana/Android/Sdk/platform-tools/adb"
else
    echo "[-] Error: ADB tidak ditemukan. Silakan pasang Android platform-tools."
    exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
if [ -f "$SCRIPT_DIR/MapleCar.apk" ]; then
    APK_PATH="$SCRIPT_DIR/MapleCar.apk"
elif [ -f "$SCRIPT_DIR/app/build/outputs/apk/debug/MapleCar-debug.apk" ]; then
    APK_PATH="$SCRIPT_DIR/app/build/outputs/apk/debug/MapleCar-debug.apk"
else
    APK_PATH="/home/deryana/Dokumen/REVERSE ENGINERING/X431Pro3S/MapleCar.apk"
fi

if [ -d "$SCRIPT_DIR/../maplecar_siap_hp/maplecar" ]; then
    DB_SRC="$SCRIPT_DIR/../maplecar_siap_hp/maplecar"
else
    DB_SRC="/home/deryana/Dokumen/REVERSE ENGINERING/maplecar_siap_hp/maplecar"
fi

echo "========================================================"
echo "         MAPLE CAR - AUTO INSTALLER KE HP               "
echo "========================================================"
echo "[*] Mencari perangkat Android yang terhubung via USB..."

# Start ADB server and check devices
$ADB start-server >/dev/null 2>&1

DEVICES=$($ADB devices | grep -v "List" | grep "device" | awk '{print $1}')

if [ -z "$DEVICES" ]; then
    echo "[-] PERINGATAN: Tidak ada HP Android yang terdeteksi dalam mode USB Debugging."
    echo ""
    echo "Langkah persiapan di HP Bapak:"
    echo "  1. Buka Pengaturan HP -> Tentang Ponsel -> Ketuk 'Nomor Bentukan' (Build Number) 7 kali."
    echo "  2. Buka Opsi Pengembang (Developer Options) -> Aktifkan 'USB Debugging'."
    echo "  3. Sambungkan kabel USB ke laptop, lalu pilih 'Selalu Izinkan' saat muncul pop-up di layar HP."
    echo "  4. Jalankan ulang script ini: ./install_ke_hp.sh"
    echo ""
    echo "--------------------------------------------------------"
    echo "CARA MANUAL (Jika tidak ingin pakai USB Debugging):"
    echo "  1. Salin file APK: $APK_PATH ke HP lalu Install."
    echo "  2. Salin folder: $DB_SRC langsung ke Memori Internal HP"
    echo "     sehingga jalurnya menjadi: /sdcard/maplecar/ atau /storage/emulated/0/maplecar/"
    echo "--------------------------------------------------------"
    exit 0
fi

DEVICE_NAME=$($ADB shell getprop ro.product.model 2>/dev/null | tr -d '\r')
ANDROID_VER=$($ADB shell getprop ro.build.version.release 2>/dev/null | tr -d '\r')
SDK_VER=$($ADB shell getprop ro.build.version.sdk 2>/dev/null | tr -d '\r')

echo "[+] HP Terdeteksi : $DEVICE_NAME"
echo "[+] Versi Android : Android $ANDROID_VER (SDK $SDK_VER)"
echo ""

# 1. Install APK
echo "[1/4] Menginstall MapleCar.apk ke HP..."
$ADB install -r -d -g "$APK_PATH"
echo "[+] APK Berhasil Terpasang!"

# 2. Grant permissions on Android 11+ (API 30+)
if [ "$SDK_VER" -ge 30 ]; then
    echo "[2/4] Mengaktifkan izin All Files Access (Scoped Storage Android 11+)..."
    $ADB shell appops set com.x431pro3s.app.debug MANAGE_EXTERNAL_STORAGE allow >/dev/null 2>&1 || true
fi

# 3. Deploy Database (2.06 GB)
DB_EXISTS=$($ADB shell "[ -d /storage/emulated/0/maplecar/966890039465/DIAGNOSTIC/VEHICLES/TOYOTA ] && echo 1 || echo 0" 2>/dev/null | tr -d '\r')
if [ "$DB_EXISTS" = "1" ] && [ "$1" != "-f" ]; then
    echo "[3/4] Database kendaraan (2.06 GB) sudah ada di HP. Melewati penyalinan (Gunakan './install_ke_hp.sh -f' jika ingin salin ulang)."
else
    echo "[3/4] Menyalin Database Mobil Hemat (2.06 GB) ke Memori Internal HP..."
    echo "      (Menyalin merek Jepang, Korea, & modul Reset Servis... Mohon tunggu 1-2 menit)"
    $ADB push "$DB_SRC" /storage/emulated/0/
    # Create symlink for legacy compatibility without duplicating disk storage
    $ADB shell "mkdir -p /storage/emulated/0/cnlaunch/X431Pro3S/966890039465/DIAGNOSTIC && ln -s /storage/emulated/0/maplecar/966890039465/DIAGNOSTIC/VEHICLES /storage/emulated/0/cnlaunch/X431Pro3S/966890039465/DIAGNOSTIC/VEHICLES 2>/dev/null || true"
    echo "[+] Database selesai disalin ke: /storage/emulated/0/maplecar/"
fi

# 4. Launch Application
echo "[4/4] Membuka aplikasi MAPLE CAR di layar HP..."
$ADB shell am start -n com.x431pro3s.app.debug/com.x431pro3s.app.MainActivity >/dev/null 2>&1

echo ""
echo "========================================================"
echo "  [SELESAI] MAPLE CAR SIAP DIGUNAKAN DI BENGKEL!        "
echo "========================================================"
echo "Database Asli 9.1 GB di laptop Anda TETAP AMAN sebagai backup."
echo "HP sekarang memuat 2.06 GB paket hemat tanpa file Rusia/PDF."
