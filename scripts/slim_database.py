#!/usr/bin/env python3
"""
MAPLE CAR - Vehicle Database Optimizer & Slimmer
Safely creates a lightweight cnlaunch folder without modifying the original.
"""

import os
import sys
import shutil

INDONESIA_WORKSHOP_BRANDS = [
    # Japanese & Asian Giants
    "TOYOTA", "HONDA", "DAIHATSU", "SUZUKI", "MITSUBISHI", "NISSAN",
    "ISUZU", "MAZDA", "HYUNDAI", "KIA", "SGMW", "DATSUN", "SUBARU",
    # Western & Common Diagnostic
    "CHEVROLET", "FORD", "USAFORD", "AUTOSEARCH", "OBD2", "DEMO",
    # Essential Workshop Reset & Service Functions
    "RESET", "RESETOIL", "RESETBRAKE", "RESETBLEED", "RESETSAS",
    "RESETETS", "RESETBAT", "RESETDPF", "RESETTPMS", "RESETINJEC", "RESETIMMO"
]

EURO_POPULAR_EXTRAS = ["BMW", "BENZ", "AUDI", "VW"]

JAPAN_KOREA_ONLY = [
    "TOYOTA", "HONDA", "DAIHATSU", "SUZUKI", "MITSUBISHI", 
    "NISSAN", "ISUZU", "MAZDA", "HYUNDAI", "KIA", "AUTOSEARCH", "DEMO"
]

def copy_preset(preset_name, selected_brands, dest_root):
    src_base = "/home/deryana/Dokumen/REVERSE ENGINERING/cnlaunch/X431Pro3S/966890039465"
    src_vehicles = os.path.join(src_base, "DIAGNOSTIC/VEHICLES")
    
    # Creates primary maplecar path, and cnlaunch/maplecar path
    dest_vehicles = os.path.join(dest_root, "maplecar/966890039465/DIAGNOSTIC/VEHICLES")
    os.makedirs(dest_vehicles, exist_ok=True)
    
    # Copy root identifier files if any exist
    for item in os.listdir(src_base):
        src_item = os.path.join(src_base, item)
        if os.path.isfile(src_item):
            shutil.copy2(src_item, os.path.join(dest_root, "maplecar/966890039465", item))
            
    print(f"[*] Copying {preset_name} into: {dest_vehicles}")
    copied_count = 0
    total_copied_bytes = 0
    
    for brand in selected_brands:
        brand_src = os.path.join(src_vehicles, brand)
        brand_dst = os.path.join(dest_vehicles, brand)
        if os.path.exists(brand_src):
            print(f"  -> Copying {brand}...")
            shutil.copytree(brand_src, brand_dst, dirs_exist_ok=True)
            copied_count += 1
            for r, _, files in os.walk(brand_dst):
                for f in files:
                    total_copied_bytes += os.path.getsize(os.path.join(r, f))
        else:
            print(f"  [!] Brand {brand} not found in source, skipping.")
            
    print(f"\n[SUCCESS] Successfully exported {copied_count} brands ({total_copied_bytes / (1024**2):.1f} MB) to:")
    print(f"          {dest_root}/maplecar/")

if __name__ == "__main__":
    if len(sys.argv) < 2:
        print("Usage: python3 slim_database.py [preset_number] [output_folder]")
        print("  Presets:")
        print("    1 : Paket Bengkel Indonesia (~2.8 GB)")
        print("    2 : Paket Super Ringan / Jepang-Korea Saja (~615 MB)")
        print("    3 : Paket Lengkap + Eropa Populer (~6.3 GB)")
        sys.exit(0)
        
    choice = sys.argv[1]
    out_dir = sys.argv[2] if len(sys.argv) > 2 else "/home/deryana/Dokumen/REVERSE ENGINERING/cnlaunch_slim"
    
    if choice == "1":
        copy_preset("Paket Bengkel Indonesia", INDONESIA_WORKSHOP_BRANDS, out_dir)
    elif choice == "2":
        copy_preset("Paket Super Ringan (Jepang & Korea)", JAPAN_KOREA_ONLY, out_dir)
    elif choice == "3":
        copy_preset("Paket Lengkap + Eropa", INDONESIA_WORKSHOP_BRANDS + EURO_POPULAR_EXTRAS, out_dir)
    else:
        print(f"Unknown choice: {choice}")
