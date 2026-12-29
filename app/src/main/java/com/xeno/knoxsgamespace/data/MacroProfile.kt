package com.xeno.knoxsgamespace.data

import android.util.Base64

/**
 * A supported touch gesture. Coordinates are display pixels.
 * TAP/HOLD use x1,y1; SWIPE uses both points.
 */
data class MacroEvent(
    val type: String,
    val x1: Int,
    val y1: Int,
    val x2: Int = x1,
    val y2: Int = y1,
    val durationMs: Long = 80L,
    val delayAfterMs: Long = 150L
)

data class MacroProfile(
    val name: String,
    val events: List<MacroEvent> = emptyList(),
    val repeatCount: Int = 1,
    val loop: Boolean = false
)

object MacroSerializer {
    private fun encode(value: String): String =
        Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    private fun decode(value: String): String = try {
        String(Base64.decode(value, Base64.DEFAULT), Charsets.UTF_8)
    } catch (_: Exception) { value }

    /** Versioned, delimiter-safe format; old PROFILE/EV files remain readable. */
    fun serialize(profiles: List<MacroProfile>): String = buildString {
        profiles.forEach { profile ->
            append("M2|").append(encode(profile.name)).append('|')
                .append(profile.repeatCount.coerceIn(1, 100)).append('|')
                .append(if (profile.loop) 1 else 0).append('\n')
            profile.events.take(500).forEach { event ->
                val type = event.type.uppercase().takeIf { it in setOf("TAP", "HOLD", "SWIPE") } ?: "TAP"
                append("E|").append(type).append('|')
                    .append(event.x1).append('|').append(event.y1).append('|')
                    .append(event.x2).append('|').append(event.y2).append('|')
                    .append(event.durationMs.coerceIn(20L, 60000L)).append('|')
                    .append(event.delayAfterMs.coerceIn(0L, 60000L)).append('\n')
            }
            append("====\n")
        }
    }

    fun deserialize(raw: String): List<MacroProfile> {
        if (raw.isBlank()) return emptyList()
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
        return normalized.split(Regex("(?m)^====\\s*$")).mapNotNull { block ->
            val lines = block.lineSequence().filter { it.isNotBlank() }.toList()
            if (lines.isEmpty()) return@mapNotNull null
            var name = "Macro"
            var repeat = 1
            var loop = false
            val events = mutableListOf<MacroEvent>()
            lines.forEach { line ->
                val p = line.split('|')
                when (p.firstOrNull()) {
                    "M2" -> {
                        name = decode(p.getOrNull(1).orEmpty()).ifBlank { "Macro" }
                        repeat = p.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 100) ?: 1
                        loop = p.getOrNull(3) == "1"
                    }
                    "E", "EV" -> if (p.size >= 8) {
                        val type = p[1].uppercase().takeIf { it in setOf("TAP", "HOLD", "SWIPE") } ?: "TAP"
                        events.add(MacroEvent(
                            type = type,
                            x1 = p[2].toIntOrNull() ?: 0,
                            y1 = p[3].toIntOrNull() ?: 0,
                            x2 = p[4].toIntOrNull() ?: (p[2].toIntOrNull() ?: 0),
                            y2 = p[5].toIntOrNull() ?: (p[3].toIntOrNull() ?: 0),
                            durationMs = (p[6].toLongOrNull() ?: 80L).coerceIn(20L, 60000L),
                            delayAfterMs = (p[7].toLongOrNull() ?: 150L).coerceIn(0L, 60000L)
                        ))
                    }
                    "PROFILE" -> {
                        // Legacy format stored plain text and used the same delimiter.
                        name = p.getOrNull(1).orEmpty().replace('/', '|').ifBlank { "Macro" }
                        repeat = p.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 100) ?: 1
                        loop = p.getOrNull(3) == "1"
                    }
                }
            }
            MacroProfile(name, events.take(500), repeat, loop)
        }.take(100)
    }
}
