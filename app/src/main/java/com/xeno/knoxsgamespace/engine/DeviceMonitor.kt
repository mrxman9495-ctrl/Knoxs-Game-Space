package com.xeno.knoxsgamespace.engine

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.RandomAccessFile

/**
 * Reads device metrics that Android actually exposes.
 * Metrics that Android does not expose (e.g. real CPU temperature on most
 * devices) are returned as null / -1 and labelled "Unavailable" by callers.
 */
class DeviceMonitor(private val ctx: Context) {

    data class DeviceSnapshot(
        val cpuUsagePercent: Int,       // -1 if unavailable or not sampled yet
        val ramUsedMb: Long,
        val ramTotalMb: Long,
        val storageFreeMb: Long,
        val storageTotalMb: Long,
        val batteryPercent: Int,
        val batteryTempC: Float,        // battery temperature, not CPU
        val model: String,
        val androidVersion: String
    )

    private var previousCpuTotal = -1L
    private var previousCpuIdle = -1L

    @Synchronized
    fun snapshot(): DeviceSnapshot {
        return DeviceSnapshot(
            cpuUsagePercent = readCpuUsage(),
            ramUsedMb = readRamUsed(),
            ramTotalMb = readRamTotal(),
            storageFreeMb = readStorageFree(),
            storageTotalMb = readStorageTotal(),
            batteryPercent = readBatteryPercent(),
            batteryTempC = readBatteryTempC(),
            model = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        )
    }

    /**
     * Calculates CPU usage between consecutive reads of /proc/stat.
     * The first read establishes a baseline and returns -1.
     */
    private fun readCpuUsage(): Int {
        return try {
            val counters = RandomAccessFile("/proc/stat", "r").use { raf ->
                val line = raf.readLine() ?: return -1
                val toks = line.trim().split(Regex("\\s+"))
                if (toks.size < 5) return -1
                val values = toks.drop(1).map { it.toLongOrNull() ?: return -1 }
                val total = values.sum()
                val idle = values[3] + (values.getOrNull(4) ?: 0L)
                total to idle
            }

            val totalDelta = counters.first - previousCpuTotal
            val idleDelta = counters.second - previousCpuIdle
            previousCpuTotal = counters.first
            previousCpuIdle = counters.second

            if (totalDelta <= 0L || idleDelta < 0L) return -1
            (((totalDelta - idleDelta).coerceAtLeast(0L) * 100L) / totalDelta)
                .toInt()
                .coerceIn(0, 100)
        } catch (_: Exception) {
            -1
        }
    }

    private fun readRamUsed(): Long {
        return try {
            val (total, avail) = readMemInfo()
            if (total <= 0) -1 else (total - avail).coerceAtLeast(0L) / 1024
        } catch (_: Exception) { -1 }
    }

    private fun readRamTotal(): Long {
        return try {
            val (total, _) = readMemInfo()
            if (total <= 0) -1 else total / 1024
        } catch (_: Exception) { -1 }
    }

    /** Returns MemTotal and MemAvailable in kB. */
    private fun readMemInfo(): Pair<Long, Long> {
        RandomAccessFile("/proc/meminfo", "r").use { raf ->
            var total = 0L
            var avail = 0L
            while (true) {
                val line = raf.readLine() ?: break
                when {
                    line.startsWith("MemTotal:") ->
                        total = line.trim().split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() ?: 0L
                    line.startsWith("MemAvailable:") ->
                        avail = line.trim().split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() ?: 0L
                }
                if (total > 0 && avail > 0) break
            }
            return total to avail
        }
    }

    private fun readStorageFree(): Long {
        return try {
            val stat = StatFs(Environment.getDataDirectory().absolutePath)
            stat.availableBlocksLong * stat.blockSizeLong / (1024 * 1024)
        } catch (_: Exception) { -1 }
    }

    private fun readStorageTotal(): Long {
        return try {
            val stat = StatFs(Environment.getDataDirectory().absolutePath)
            stat.blockCountLong * stat.blockSizeLong / (1024 * 1024)
        } catch (_: Exception) { -1 }
    }

    private fun readBatteryPercent(): Int {
        return try {
            val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).takeIf { it in 0..100 } ?: -1
        } catch (_: Exception) { -1 }
    }

    private fun readBatteryTempC(): Float {
        return try {
            val intent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val temperature = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            if (temperature < 0) -1f else temperature / 10f
        } catch (_: Exception) { -1f }
    }

    /**
     * Thermal status via PowerManager (API 29+). Returns one of the
     * THERMAL_STATUS_* constants or -1 if unavailable.
     */
    fun thermalStatus(): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val pm = ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                pm.currentThermalStatus
            } else -1
        } catch (_: Exception) { -1 }
    }
}
