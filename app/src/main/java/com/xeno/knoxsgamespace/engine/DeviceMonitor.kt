package com.xeno.knoxsgamespace.engine

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.RandomAccessFile

class DeviceMonitor(private val ctx: Context) {

    data class DeviceSnapshot(
        val cpuUsagePercent: Int,
        val ramUsedMb: Long,
        val ramTotalMb: Long,
        val storageFreeMb: Long,
        val storageTotalMb: Long,
        val batteryPercent: Int,
        val batteryTempC: Float,
        val model: String,
        val androidVersion: String
    )

    private var previousCpuTotal = -1L
    private var previousCpuIdle = -1L

    @Synchronized
    fun snapshot(): DeviceSnapshot = DeviceSnapshot(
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

    private fun readCpuUsage(): Int {
        return try {
            val counters = RandomAccessFile("/proc/stat", "r").use { raf ->
                val line = raf.readLine() ?: return -1
                val tokens = line.trim().split(Regex("\\s+"))
                if (tokens.size < 5) return -1
                val values = tokens.drop(1).map { it.toLongOrNull() ?: return -1 }
                if (values.size < 8) return -1
                // guest and guest_nice are already included in user/nice.
                val total = values.take(8).sum()
                val idle = values[3] + values[4]
                total to idle
            }

            if (previousCpuTotal < 0L || previousCpuIdle < 0L) {
                previousCpuTotal = counters.first
                previousCpuIdle = counters.second
                return -1
            }

            val totalDelta = counters.first - previousCpuTotal
            val idleDelta = counters.second - previousCpuIdle
            previousCpuTotal = counters.first
            previousCpuIdle = counters.second
            if (totalDelta <= 0L || idleDelta < 0L) return -1

            (((totalDelta - idleDelta).coerceAtLeast(0L) * 100L) / totalDelta)
                .toInt().coerceIn(0, 100)
        } catch (_: Exception) {
            -1
        }
    }

    private fun readRamUsed(): Long = try {
        val (total, available) = readMemInfo()
        if (total <= 0L) -1L else (total - available).coerceAtLeast(0L) / 1024L
    } catch (_: Exception) { -1L }

    private fun readRamTotal(): Long = try {
        val (total, _) = readMemInfo()
        if (total <= 0L) -1L else total / 1024L
    } catch (_: Exception) { -1L }

    private fun readMemInfo(): Pair<Long, Long> {
        RandomAccessFile("/proc/meminfo", "r").use { raf ->
            var total = 0L
            var available = 0L
            while (true) {
                val line = raf.readLine() ?: break
                when {
                    line.startsWith("MemTotal:") ->
                        total = line.trim().split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() ?: 0L
                    line.startsWith("MemAvailable:") ->
                        available = line.trim().split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() ?: 0L
                }
                if (total > 0L && available > 0L) break
            }
            return total to available
        }
    }

    private fun readStorageFree(): Long = try {
        val stat = StatFs(Environment.getDataDirectory().absolutePath)
        stat.availableBlocksLong * stat.blockSizeLong / (1024L * 1024L)
    } catch (_: Exception) { -1L }

    private fun readStorageTotal(): Long = try {
        val stat = StatFs(Environment.getDataDirectory().absolutePath)
        stat.blockCountLong * stat.blockSizeLong / (1024L * 1024L)
    } catch (_: Exception) { -1L }

    private fun readBatteryPercent(): Int = try {
        val manager = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            .takeIf { it in 0..100 } ?: -1
    } catch (_: Exception) { -1 }

    private fun readBatteryTempC(): Float = try {
        val intent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val temperature = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        if (temperature < 0) -1f else temperature / 10f
    } catch (_: Exception) { -1f }

    fun thermalStatus(): Int = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val power = ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            power.currentThermalStatus
        } else -1
    } catch (_: Exception) { -1 }
}
