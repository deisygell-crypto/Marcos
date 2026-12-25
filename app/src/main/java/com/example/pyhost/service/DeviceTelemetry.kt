package com.example.pyhost.service

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import java.net.Inet4Address
import java.net.NetworkInterface

data class DeviceMetrics(
    val deviceModel: String = "${Build.MANUFACTURER} ${Build.MODEL}",
    val androidVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val primaryAbi: String = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
    val ramUsedBytes: Long = 0L,
    val ramTotalBytes: Long = 0L,
    val storageUsedBytes: Long = 0L,
    val storageTotalBytes: Long = 0L,
    val batteryPercent: Int = 0,
    val batteryTempC: Float = 0f,
    val isCharging: Boolean = false,
    val localIpAddress: String = "127.0.0.1",
    val ignoringBatteryOptimizations: Boolean = false
) {
    val ramFraction: Float
        get() = if (ramTotalBytes > 0) (ramUsedBytes.toFloat() / ramTotalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val storageFraction: Float
        get() = if (storageTotalBytes > 0) (storageUsedBytes.toFloat() / storageTotalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

object DeviceTelemetry {
    fun snapshot(context: Context): DeviceMetrics {
        var ramTotal = 1L
        var ramUsed = 0L
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            ramTotal = memInfo.totalMem.coerceAtLeast(1L)
            ramUsed = (ramTotal - memInfo.availMem).coerceAtLeast(0L)
        }

        var storageTotal = 1L
        var storageUsed = 0L
        runCatching {
            val stat = runCatching { StatFs(context.filesDir.absolutePath) }
                .getOrElse { StatFs(Environment.getDataDirectory().absolutePath) }
            storageTotal = stat.totalBytes.coerceAtLeast(1L)
            val storageFree = stat.availableBytes
            storageUsed = (storageTotal - storageFree).coerceAtLeast(0L)
        }

        var pct = 0
        var tempTenths = 0
        var charging = false
        runCatching {
            val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 0
            tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        }

        val ignoringOpt = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
            } else true
        }.getOrDefault(false)

        return DeviceMetrics(
            ramUsedBytes = ramUsed,
            ramTotalBytes = ramTotal,
            storageUsedBytes = storageUsed,
            storageTotalBytes = storageTotal,
            batteryPercent = pct,
            batteryTempC = tempTenths / 10f,
            isCharging = charging,
            localIpAddress = getLocalIpAddress(),
            ignoringBatteryOptimizations = ignoringOpt
        )
    }

    private fun getLocalIpAddress(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val ip = addr.hostAddress
                        if (!ip.isNullOrBlank()) return ip
                    }
                }
            }
            "127.0.0.1"
        }.getOrDefault("127.0.0.1")
    }
}
