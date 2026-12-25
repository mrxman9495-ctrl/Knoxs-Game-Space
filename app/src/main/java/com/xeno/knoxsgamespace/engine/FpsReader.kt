package com.xeno.knoxsgamespace.engine

import android.view.Choreographer
import java.util.concurrent.TimeUnit

/**
 * Choreographer reports this process's frame cadence, not a game's FPS.
 * SurfaceFlinger access is an optional root-based estimate and may be denied.
 */
class FpsReader {

    private var running = false
    private var frames = 0L
    private var lastTimeNs = 0L
    private var currentFps = 0
    private var minFps = Int.MAX_VALUE
    private var maxFps = 0
    private var fpsSum = 0.0
    private var samples = 0

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            frames++
            val now = System.nanoTime()
            if (lastTimeNs == 0L) lastTimeNs = now
            val elapsed = now - lastTimeNs
            if (elapsed >= 1_000_000_000L) {
                currentFps = (frames * 1_000_000_000L / elapsed).toInt()
                frames = 0
                lastTimeNs = now
                if (currentFps > 0) {
                    minFps = minOf(minFps, currentFps)
                    maxFps = maxOf(maxFps, currentFps)
                    fpsSum += currentFps
                    samples++
                }
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun start() {
        if (running) return
        running = true
        frames = 0
        lastTimeNs = 0L
        currentFps = 0
        minFps = Int.MAX_VALUE
        maxFps = 0
        fpsSum = 0.0
        samples = 0
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    fun current(): Int = currentFps
    fun min(): Int = if (minFps == Int.MAX_VALUE) 0 else minFps
    fun max(): Int = maxFps
    fun average(): Double = if (samples == 0) 0.0 else fpsSum / samples

    fun readSurfaceFlingerFps(): Int {
        var process: Process? = null
        return try {
            process = Runtime.getRuntime().exec(
                arrayOf("su", "-c", "dumpsys SurfaceFlinger --latency")
            )
            if (!process.waitFor(2, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                return -1
            }
            if (process.exitValue() != 0) return -1
            val lines = process.inputStream.bufferedReader().use { it.readLines() }
            if (lines.size < 2) return -1

            val now = System.nanoTime()
            lines.drop(1).count { line ->
                val columns = line.trim().split(Regex("\\s+"))
                val timestamp = columns.getOrNull(1)?.toLongOrNull() ?: return@count false
                timestamp > 0L && now >= timestamp && now - timestamp < 1_000_000_000L
            }.takeIf { it > 0 } ?: -1
        } catch (_: Exception) {
            process?.destroyForcibly()
            -1
        }
    }
}
