package com.xeno.knoxsgamespace.data

/**
 * A single virtual button placed on screen.
 * x, y are screen coordinates (px). size = dp diameter.
 * type: "tap" | "hold" | "repeat"
 * repeatMs only used when type == "repeat".
 * label: short text shown on the button.
 */
data class KeymapButton(
    val id: String,
    val x: Int,
    val y: Int,
    val size: Int = 72,
    val type: String = "tap",
    val repeatMs: Long = 100L,
    val label: String = "A",
    val target: String = "tap"   // "tap" = dispatch tap at (x,y); "hardware" = emulate key (not used)
)

data class KeymapProfile(
    val name: String,
    val buttons: List<KeymapButton> = emptyList()
)

/**
 * Serialization format (single string, line-separated):
 *  PROFILE|<name>
 *  BTN|<id>|<x>|<y>|<size>|<type>|<repeatMs>|<label>|<target>
 * Profiles separated by "====".
 */
object KeymapSerializer {

    fun serialize(profiles: List<KeymapProfile>): String {
        val sb = StringBuilder()
        profiles.forEachIndexed { idx, p ->
            sb.append("PROFILE|").append(escape(p.name)).append("\n")
            p.buttons.forEach { b ->
                sb.append("BTN|")
                    .append(escape(b.id)).append("|")
                    .append(b.x).append("|")
                    .append(b.y).append("|")
                    .append(b.size).append("|")
                    .append(b.type).append("|")
                    .append(b.repeatMs).append("|")
                    .append(escape(b.label)).append("|")
                    .append(b.target).append("\n")
            }
            if (idx < profiles.size - 1) sb.append("====\n")
        }
        return sb.toString()
    }

    fun deserialize(raw: String): List<KeymapProfile> {
        if (raw.isBlank()) return emptyList()
        val out = mutableListOf<KeymapProfile>()
        raw.split("====\n").forEach { block ->
            val lines = block.trim().split("\n").filter { it.isNotBlank() }
            if (lines.isEmpty()) return@forEach
            var name = "Profile"
            val buttons = mutableListOf<KeymapButton>()
            lines.forEach { line ->
                val parts = line.split("|")
                when (parts.getOrNull(0)) {
                    "PROFILE" -> name = unescape(parts.getOrNull(1) ?: "Profile")
                    "BTN" -> {
                        buttons.add(
                            KeymapButton(
                                id = unescape(parts.getOrNull(1) ?: ""),
                                x = parts.getOrNull(2)?.toIntOrNull() ?: 0,
                                y = parts.getOrNull(3)?.toIntOrNull() ?: 0,
                                size = parts.getOrNull(4)?.toIntOrNull() ?: 72,
                                type = parts.getOrNull(5) ?: "tap",
                                repeatMs = parts.getOrNull(6)?.toLongOrNull() ?: 100L,
                                label = unescape(parts.getOrNull(7) ?: "A"),
                                target = parts.getOrNull(8) ?: "tap"
                            )
                        )
                    }
                }
            }
            out.add(KeymapProfile(name, buttons))
        }
        return out
    }

    private fun escape(s: String) = s.replace("|", "/").replace("\n", " ")
    private fun unescape(s: String) = s
}