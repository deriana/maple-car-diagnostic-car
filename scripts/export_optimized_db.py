#!/usr/bin/env python3
"""
MAPLE CAR - Precision Database Exporter & Optimizer
Extracts only Indonesia popular cars + Reset functions while filtering out Russian & PDF dead weight.
Preserves the original database completely untouched.
"""

import os
import sys
import shutil

SOURCE_BASE = "/home/deryana/Dokumen/REVERSE ENGINERING/cnlaunch/X431Pro3S/966890039465"
SOURCE_VEHICLES = os.path.join(SOURCE_BASE, "DIAGNOSTIC/VEHICLES")

SELECTED_BRANDS = [
    # Japanese & Asian Giants (Dominant in Indonesian Workshops)
    "TOYOTA", "HONDA", "DAIHATSU", "INDONESIADAIHATSU", "SUZUKI",
    "MITSUBISHI", "NISSAN", "ISUZU", "MAZDA", "HYUNDAI", "KIA",
    "SUBARU", "GM", "USAFORD", "EUROFORD", "AUTOSEARCH", "DEMO", "EOBD2",
    # Essential Workshop Reset & Calibration Functions
    "RESET", "RESETOIL", "RESETBRAKE", "RESETBLEED", "RESETSAS",
    "RESETETS", "RESETBMS", "RESETDPF", "RESETTPMS"
]

def is_dead_weight(filename):
    fl = filename.lower()
    # Russian language duplicates
    if "_ru" in fl or "russian" in fl:
        return True
    # PDF brochures and release notes
    if fl.endswith(".pdf"):
        return True
    return False

def export_database(target_dir):
    dest_maple = os.path.join(target_dir, "maplecar/966890039465/DIAGNOSTIC/VEHICLES")
    dest_cnlaunch = os.path.join(target_dir, "cnlaunch/X431Pro3S/966890039465/DIAGNOSTIC/VEHICLES")
    
    os.makedirs(dest_maple, exist_ok=True)
    os.makedirs(dest_cnlaunch, exist_ok=True)
    
    print(f"[*] Starting optimized export to: {target_dir}")
    print(f"[*] Total target brands & reset modules: {len(SELECTED_BRANDS)}")
    
    # 1. Copy root metadata files from 966890039465 (e.g. LICENSE, serial identification)
    for item in os.listdir(SOURCE_BASE):
        src_item = os.path.join(SOURCE_BASE, item)
        if os.path.isfile(src_item) and not is_dead_weight(item):
            shutil.copy2(src_item, os.path.join(target_dir, "maplecar/966890039465", item))
            shutil.copy2(src_item, os.path.join(target_dir, "cnlaunch/X431Pro3S/966890039465", item))

    copied_files_count = 0
    skipped_dead_weight = 0
    total_bytes = 0
    
    for brand in SELECTED_BRANDS:
        src_brand_dir = os.path.join(SOURCE_VEHICLES, brand)
        if not os.path.exists(src_brand_dir):
            print(f"  [!] {brand} not found in source, skipping.")
            continue
            
        dst_brand_maple = os.path.join(dest_maple, brand)
        dst_brand_cnlaunch = os.path.join(dest_cnlaunch, brand)
        os.makedirs(dst_brand_maple, exist_ok=True)
        os.makedirs(dst_brand_cnlaunch, exist_ok=True)
        
        brand_bytes = 0
        brand_files = 0
        
        for root, dirs, files in os.walk(src_brand_dir):
            rel_path = os.path.relpath(root, src_brand_dir)
            target_sub_maple = os.path.join(dst_brand_maple, rel_path) if rel_path != "." else dst_brand_maple
            target_sub_cnlaunch = os.path.join(dst_brand_cnlaunch, rel_path) if rel_path != "." else dst_brand_cnlaunch
            
            os.makedirs(target_sub_maple, exist_ok=True)
            os.makedirs(target_sub_cnlaunch, exist_ok=True)
            
            for f in files:
                if is_dead_weight(f):
                    skipped_dead_weight += 1
                    continue
                    
                src_file = os.path.join(root, f)
                dst_file_maple = os.path.join(target_sub_maple, f)
                dst_file_cnlaunch = os.path.join(target_sub_cnlaunch, f)
                
                # Copy to maplecar, hardlink to cnlaunch to save PC disk space
                shutil.copy2(src_file, dst_file_maple)
                try:
                    os.link(dst_file_maple, dst_file_cnlaunch)
                except Exception:
                    shutil.copy2(src_file, dst_file_cnlaunch)
                    
                sz = os.path.getsize(src_file)
                brand_bytes += sz
                brand_files += 1
                total_bytes += sz
                copied_files_count += 1
                
        print(f"  [+] {brand:18}: {brand_bytes / (1024**2):6.1f} MB ({brand_files} files)")

    print("\n" + "="*50)
    print(f"[SUCCESS] Export completed successfully!")
    print(f"[*] Final Database Size: {total_bytes / (1024**3):.2f} GB ({total_bytes / (1024**2):.1f} MB)")
    print(f"[*] Total Files Copied : {copied_files_count}")
    print(f"[*] Dead Weight Removed: {skipped_dead_weight} Russian/PDF files")
    print(f"[*] Output Location    : {target_dir}")
    print("="*50)

if __name__ == "__main__":
    out_path = sys.argv[1] if len(sys.argv) > 1 else "/home/deryana/Dokumen/REVERSE ENGINERING/maplecar_siap_hp"
    export_database(out_path)
