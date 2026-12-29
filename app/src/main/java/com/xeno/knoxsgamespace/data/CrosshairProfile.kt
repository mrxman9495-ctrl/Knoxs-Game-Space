package com.xeno.knoxsgamespace.data

import android.util.Base64

data class CrosshairProfile(
    val name: String = "Default",
    val shape: String = "cross",
    val color: Int = 0xFFFF3B3B.toInt(),
    val sizePx: Int = 40,
    val strokePx: Int = 4,
    val alpha: Int = 220,
    val xOffset: Int = 0,
    val yOffset: Int = 0,
    val centered: Boolean = true
)

object CrosshairSerializer {
    private const val VERSION = "C2"
    private fun encode(value: String) =
        Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    private fun decode(value: String) =
        String(Base64.decode(value, Base64.DEFAULT), Charsets.UTF_8)

    fun serialize(list: List<CrosshairProfile>): String = buildString {
        append(VERSION)
        list.take(100).forEach { p ->
            append('\n').append("PROFILE|")
                .append(encode(p.name.take(80))).append('|')
                .append(p.shape.takeIf { it in setOf("cross", "circle", "dot", "t_shape") } ?: "cross").append('|')
                .append(p.color).append('|')
                .append(p.sizePx.coerceIn(8, 300)).append('|')
                .append(p.strokePx.coerceIn(1, 30)).append('|')
                .append(p.alpha.coerceIn(0, 255)).append('|')
                .append(p.xOffset.coerceIn(-10000, 10000)).append('|')
                .append(p.yOffset.coerceIn(-10000, 10000)).append('|')
                .append(if (p.centered) 1 else 0)
        }
    }

    fun deserialize(raw: String): List<CrosshairProfile> {
        if (raw.isBlank()) return emptyList()
        val versioned = raw.lineSequence().firstOrNull() == VERSION
        val records = if (versioned) raw.lineSequence().drop(1).toList()
            else raw.split("====").map { it.trim() }
        return records.asSequence().mapNotNull { line ->
            val p = line.trim().split("|")
            if (p.size < 10 || p[0] != "PROFILE") return@mapNotNull null
            val name = runCatching { if (versioned) decode(p[1]) else p[1].replace("/", "|") }
                .getOrDefault("Crosshair")
            CrosshairProfile(
                name = name.take(80).ifBlank { "Crosshair" },
                shape = p[2].takeIf { it in setOf("cross", "circle", "dot", "t_shape") } ?: "cross",
                color = p[3].toLongOrNull()?.toInt() ?: 0xFFFF3B3B.toInt(),
                sizePx = (p[4].toIntOrNull() ?: 40).coerceIn(8, 300),
                strokePx = (p[5].toIntOrNull() ?: 4).coerceIn(1, 30),
                alpha = (p[6].toIntOrNull() ?: 220).coerceIn(0, 255),
                xOffset = (p[7].toIntOrNull() ?: 0).coerceIn(-10000, 10000),
                yOffset = (p[8].toIntOrNull() ?: 0).coerceIn(-10000, 10000),
                centered = p[9] == "1"
            )
        }.take(100).toList()
    }
}
