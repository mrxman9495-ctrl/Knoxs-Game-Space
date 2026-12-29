package com.xeno.knoxsgamespace.engine

import android.view.Choreographer
import java.util.concurrent.TimeUnit

/**
 * FPS reader.
 *
 * TRUTH:
 * - `Choreographer` frame callbacks measure the app's own frame cadence.
 *   This is an "estimated" FPS for the current process, not the game's FPS.
 * - Android does NOT expose per-app real FPS to third-party apps without
 *   dumpsys/SurfaceFlinger (root or shell only).
 * - This class therefore reports a clearly-labelled estimate, and a
 *   "measured" value when the caller supplies one (e.g. via root dumpsys).
 */
class FpsReader {

    private var running = false
    private var frames = 0L
    private var lastTimeNs = 0L
    @Volatile private var currentFps = 0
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
                currentFps = frames.toInt()
                frames = 0
                lastTimeNs = now
                if (currentFps > 0) {
                    if (currentFps < minFps) minFps = currentFps
                    if (currentFps > maxFps) maxFps = currentFps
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
        lastTimeNs = 0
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

    /**
     * Attempts to read real display FPS from SurfaceFlinger via root.
     * Returns -1 if unavailable (no root, unsupported device, etc.).
     */
    fun readSurfaceFlingerFps(): Int {
        return try {
            val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "dumpsys SurfaceFlinger --latency"))
            if (!p.waitFor(2, TimeUnit.SECONDS)) {
                p.destroyForcibly()
                return -1
            }
            if (p.exitValue() != 0) return -1
            val lines = p.inputStream.bufferedReader().use { it.readLines() }
            if (lines.size < 2) return -1
            val now = System.nanoTime()
            var valid = 0
            for (i in 1 until lines.size) {
                val parts = lines[i].trim().split("\t")
                if (parts.size >= 3) {
                    val ts = parts[1].toLongOrNull() ?: continue
                    if (ts > 0 && now - ts < 1_000_000_000L) valid++
                }
            }
            if (valid == 0) -1 else valid
        } catch (_: Exception) {
            -1
        }
    }
}
