package com.xeno.knoxsgamespace.engine

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.RandomAccessFile

/** Reads only device metrics exposed by Android and the Linux proc filesystem. */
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

    /**
     * Linux /proc/stat's first eight CPU counters are user,nice,system,idle,
     * iowait,irq,softirq,steal. guest/guest_nice are already included in
     * user/nice and must not be added a second time.
     */
    private fun readCpuUsage(): Int = try {
        val counters = RandomAccessFile("/proc/stat", "r").use { file ->
            val fields = (file.readLine() ?: return -1).trim().split(Regex("\\s+"))
            if (fields.size < 5 || fields[0] != "cpu") return -1
            val values = fields.drop(1).take(8).map { it.toLongOrNull() ?: return -1 }
            val total = values.sum()
            val idle = values[3] + (values.getOrNull(4) ?: 0L)
            total to idle
        }
        val totalDelta = counters.first - previousCpuTotal
        val idleDelta = counters.second - previousCpuIdle
        previousCpuTotal = counters.first
        previousCpuIdle = counters.second
        if (totalDelta <= 0L || idleDelta < 0L) -1
        else (((totalDelta - idleDelta).coerceAtLeast(0L) * 100L) / totalDelta).toInt().coerceIn(0, 100)
    } catch (_: Exception) { -1 }

    private fun readMemInfo(): Pair<Long, Long> = RandomAccessFile("/proc/meminfo", "r").use { file ->
        var total = 0L
        var available = 0L
        while (true) {
            val line = file.readLine() ?: break
            when {
                line.startsWith("MemTotal:") -> total = line.trim().split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() ?: 0L
                line.startsWith("MemAvailable:") -> available = line.trim().split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() ?: 0L
            }
            if (total > 0L && available > 0L) break
        }
        total to available
    }

    private fun readRamUsed(): Long = try {
        val (total, available) = readMemInfo()
        if (total <= 0L || available <= 0L) -1L else (total - available).coerceAtLeast(0L) / 1024L
    } catch (_: Exception) { -1L }

    private fun readRamTotal(): Long = try {
        val total = readMemInfo().first
        if (total <= 0L) -1L else total / 1024L
    } catch (_: Exception) { -1L }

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
        manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).takeIf { it in 0..100 } ?: -1
    } catch (_: Exception) { -1 }

    /** This is battery temperature, not CPU/GPU temperature. */
    private fun readBatteryTempC(): Float = try {
        val intent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tenthsC = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        if (tenthsC < 0) -1f else tenthsC / 10f
    } catch (_: Exception) { -1f }

    /** Returns Android thermal status or -1 on unsupported devices/API levels. */
    fun thermalStatus(): Int = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).currentThermalStatus
        } else -1
    } catch (_: Exception) { -1 }
}
