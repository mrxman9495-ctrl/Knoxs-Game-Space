package com.xeno.knoxsgamespace.data

/**
 * Macro event: a supported touch gesture.
 * type: "TAP" | "SWIPE" | "HOLD"
 * For TAP/HOLD: x1,y1 used, durationMs = hold/tap duration.
 * For SWIPE: x1,y1 -> x2,y2 with durationMs.
 * delayAfterMs: wait after this event before next.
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

    fun serialize(profiles: List<MacroProfile>): String {
        val sb = StringBuilder()
        profiles.forEachIndexed { idx, p ->
            sb.append("PROFILE|").append(esc(p.name))
                .append("|").append(p.repeatCount)
                .append("|").append(if (p.loop) 1 else 0)
                .append("\n")
            p.events.forEach { e ->
                sb.append("EV|").append(e.type)
                    .append("|").append(e.x1).append("|").append(e.y1)
                    .append("|").append(e.x2).append("|").append(e.y2)
                    .append("|").append(e.durationMs).append("|").append(e.delayAfterMs)
                    .append("\n")
            }
            if (idx < profiles.size - 1) sb.append("====\n")
        }
        return sb.toString()
    }

    fun deserialize(raw: String): List<MacroProfile> {
        if (raw.isBlank()) return emptyList()
        val out = mutableListOf<MacroProfile>()
        raw.split("====\n").forEach { block ->
            val lines = block.trim().split("\n").filter { it.isNotBlank() }
            if (lines.isEmpty()) return@forEach
            var name = "Macro"
            var repeat = 1
            var loop = false
            val events = mutableListOf<MacroEvent>()
            lines.forEach { line ->
                val parts = line.split("|")
                when (parts.getOrNull(0)) {
                    "PROFILE" -> {
                        name = esc(parts.getOrNull(1) ?: "Macro")
                        repeat = parts.getOrNull(2)?.toIntOrNull() ?: 1
                        loop = parts.getOrNull(3) == "1"
                    }
                    "EV" -> {
                        events.add(
                            MacroEvent(
                                type = parts.getOrNull(1) ?: "TAP",
                                x1 = parts.getOrNull(2)?.toIntOrNull() ?: 0,
                                y1 = parts.getOrNull(3)?.toIntOrNull() ?: 0,
                                x2 = parts.getOrNull(4)?.toIntOrNull() ?: 0,
                                y2 = parts.getOrNull(5)?.toIntOrNull() ?: 0,
                                durationMs = parts.getOrNull(6)?.toLongOrNull() ?: 80L,
                                delayAfterMs = parts.getOrNull(7)?.toLongOrNull() ?: 150L
                            )
                        )
                    }
                }
            }
            out.add(MacroProfile(name, events, repeat, loop))
        }
        return out
    }

    private fun esc(s: String) = s.replace("|", "/").replace("\n", " ")
}