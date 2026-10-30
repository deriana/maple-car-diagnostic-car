# 🗺️ JAVA TO KOTLIN MAPPING DOCUMENT

Dokumen ini memetakan kelas-kelas Java utama dari keempat APK lama ke modul dan arsitektur Kotlin yang baru di `X431Pro3S`.

---

| Original Java Class | Original APK | New Kotlin Class / Interface | New Module | Status |
| :--- | :--- | :--- | :--- | :--- |
| `com.cnlaunch.x431pro.activity.GDApplication` | XPRO-3S | `com.x431pro3s.app.X431ProApplication` | `:app` | RECONSTRUCTED |
| `com.cnlaunch.x431pro.activity.MainActivity` | XPRO-3S | `com.x431pro3s.app.MainActivity` | `:app` | RECONSTRUCTED |
| `com.cnlaunch.x431pro.activity.diagnose.DiagnoseActivity` | XPRO-3S | `com.x431pro3s.feature.diagnosis.ui.DiagnosisScreen` & `DiagnosisViewModel` | `:feature:diagnosis` | RECONSTRUCTED |
| `com.cnlaunch.diagnosemodule.DiagnoseBusiness` | XPRO-3S | `com.x431pro3s.diagnostic.engine.DiagnosticEngine` & `DiagnosticBusinessManager` | `:diagnostic:engine` | RECONSTRUCTED |
| `com.cnlaunch.diagnosemodule.DiagnoseLogicBusiness` | XPRO-3S | `com.x431pro3s.diagnostic.engine.DiagnosticLogicController` | `:diagnostic:engine` | RECONSTRUCTED |
| `com.cnlaunch.diagnosemodule.DiagnoseUIDataBusiness` | XPRO-3S | `com.x431pro3s.diagnostic.data.DiagnosticDataParser` | `:diagnostic:data` | RECONSTRUCTED |
| `com.cnlaunch.diagnosemodule.bean.BasicDTCBean` | XPRO-3S | `com.x431pro3s.domain.model.DiagnosticTroubleCode` (data class) | `:domain:model` | RECONSTRUCTED |
| `com.cnlaunch.diagnosemodule.bean.BasicDataStreamBean` | XPRO-3S | `com.x431pro3s.domain.model.LiveSensorStream` (data class) | `:domain:model` | RECONSTRUCTED |
| `com.cnlaunch.diagnosemodule.bean.BasicSystemStatusBean` | XPRO-3S | `com.x431pro3s.domain.model.EcuSystemStatus` (data class) | `:domain:model` | RECONSTRUCTED |
| `com.cnlaunch.diagnosemodule.bean.BasicSpecialFunctionBean` | XPRO-3S | `com.x431pro3s.domain.model.SpecialFunctionItem` (data class) | `:domain:model` | RECONSTRUCTED |
| `com.cnlaunch.diagnosemodule.utils.DiagnoseConstants` | XPRO-3S | `com.x431pro3s.diagnostic.command.DiagnosticConstants` (sealed class / object) | `:diagnostic:command` | RECONSTRUCTED |
| `com.ifoer.expedition.ndk.DynamicDepot` | XPRO-3S | `com.x431pro3s.diagnostic.vehicle_protocol.NativeDynamicDepot` | `:diagnostic:vehicle_protocol` | RECONSTRUCTED |
| `com.ifoer.expedition.ndk.StdJni` | XPRO-3S | `com.x431pro3s.diagnostic.vehicle_protocol.NativeStdJni` | `:diagnostic:vehicle_protocol` | RECONSTRUCTED |
| `com.cnlaunch.dpulinkmanager.DPULinkManagerService` | DPULinkManager | `com.x431pro3s.hardware.adapter.EasyDiagAdapterManager` | `:hardware:adapter` | RECONSTRUCTED |
| `com.cnlaunch.physics.bluetooth.BluetoothManager` | DPULinkManager | `com.x431pro3s.hardware.bluetooth.BluetoothConnectionManager` | `:hardware:bluetooth` | RECONSTRUCTED |
| `com.cnlaunch.physics.bluetooth.ble.BluetoothBLEManager` | DPULinkManager | `com.x431pro3s.hardware.bluetooth.BleConnectionManager` | `:hardware:bluetooth` | RECONSTRUCTED |
| `com.cnlaunch.physics.serialport.SerialPort` | DPULinkManager / XPRO-3S | `com.x431pro3s.hardware.serial.NativeSerialPortDriver` | `:hardware:serial` | RECONSTRUCTED |
| `com.cnlaunch.physics.impl.IPhysics` | DPULinkManager | `com.x431pro3s.hardware.protocol.IHardwareCommunicationChannel` | `:hardware:protocol` | RECONSTRUCTED |
| `com.cnlaunch.DiagBaseService.DiagBaseService` | DiagBaseService | `com.x431pro3s.security.device.SecurityAuthenticationManager` | `:security:device` | RECONSTRUCTED |
| `com.ifoer.expedition.ndk.MakeLicense` | XPRO-3S | `com.x431pro3s.security.license.NativeLicenseValidator` | `:security:license` | RECONSTRUCTED |
| `com.cnlaunch.x431pro.scanner.vin.activity.CaptureActivity` | VIN_RECOGNITION | `com.x431pro3s.feature.vin_scanner.ui.VinScannerScreen` & `VinScannerViewModel` | `:feature:vin_scanner` | RECONSTRUCTED |
| `com.kernal.smartvision.smartvisionAPI` | VIN_RECOGNITION | `com.x431pro3s.feature.vin_scanner.ocr.NativeSmartVisionOcr` | `:feature:vin_scanner` | RECONSTRUCTED |
| `com.kernal.vinparseengine.wtVinParseEngine` | VIN_RECOGNITION | `com.x431pro3s.feature.vin_scanner.parser.NativeVinParseEngine` & `VinChecksumValidator` | `:feature:vin_scanner` | RECONSTRUCTED |
| `com.cnlaunch.x431pro.activity.setting.SettingActivity` | XPRO-3S | `com.x431pro3s.feature.settings.ui.SettingsScreen` & `SettingsViewModel` | `:feature:settings` | RECONSTRUCTED |
| `com.cnlaunch.x431pro.module.report.ReportManager` | XPRO-3S | `com.x431pro3s.data.repository.DiagnosticReportRepositoryImpl` | `:data:repository` | RECONSTRUCTED |
| `com.cnlaunch.x431pro.module.history.HistoryManager` | XPRO-3S | `com.x431pro3s.data.local.dao.DiagnosticHistoryDao` | `:data:local` | RECONSTRUCTED |
