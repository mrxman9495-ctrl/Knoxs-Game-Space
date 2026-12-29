package com.xeno.knoxsgamespace.data

import android.util.Base64

/** A virtual button. Coordinates are screen pixels; size is dp. */
data class KeymapButton(
    val id: String,
    val x: Int,
    val y: Int,
    val size: Int = 72,
    val type: String = "tap",
    val repeatMs: Long = 100L,
    val label: String = "A",
    val target: String = "tap"
)

data class KeymapProfile(
    val name: String,
    val buttons: List<KeymapButton> = emptyList()
)

object KeymapSerializer {
    private fun encode(value: String): String =
        Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    private fun decode(value: String): String = try {
        String(Base64.decode(value, Base64.DEFAULT), Charsets.UTF_8)
    } catch (_: Exception) { value }

    /** K2 is delimiter-safe; legacy PROFILE/BTN data is still accepted. */
    fun serialize(profiles: List<KeymapProfile>): String = buildString {
        profiles.take(100).forEach { profile ->
            append("K2|").append(encode(profile.name)).append('\n')
            profile.buttons.take(24).forEach { button ->
                val type = button.type.lowercase().takeIf { it in setOf("tap", "hold", "repeat") } ?: "tap"
                val target = button.target.lowercase().takeIf { it in setOf("tap", "hardware") } ?: "tap"
                append("B|").append(encode(button.id)).append('|')
                    .append(button.x.coerceAtLeast(0)).append('|')
                    .append(button.y.coerceAtLeast(0)).append('|')
                    .append(button.size.coerceIn(36, 160)).append('|')
                    .append(type).append('|')
                    .append(button.repeatMs.coerceIn(20L, 5000L)).append('|')
                    .append(encode(button.label)).append('|')
                    .append(target).append('\n')
            }
            append("====\n")
        }
    }

    fun deserialize(raw: String): List<KeymapProfile> {
        if (raw.isBlank()) return emptyList()
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
        return normalized.split(Regex("(?m)^====\\s*$")).mapNotNull { block ->
            val lines = block.lineSequence().filter { it.isNotBlank() }.toList()
            if (lines.isEmpty()) return@mapNotNull null
            var name = "Profile"
            val buttons = mutableListOf<KeymapButton>()
            lines.forEach { line ->
                val p = line.split('|')
                when (p.firstOrNull()) {
                    "K2" -> name = decode(p.getOrNull(1).orEmpty()).ifBlank { "Profile" }
                    "B", "BTN" -> if (p.size >= 8) {
                        val legacy = p[0] == "BTN"
                        val id = if (legacy) decode(p.getOrNull(1).orEmpty()) else decode(p.getOrNull(1).orEmpty())
                        buttons.add(KeymapButton(
                            id = id,
                            x = p.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                            y = p.getOrNull(3)?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                            size = p.getOrNull(4)?.toIntOrNull()?.coerceIn(36, 160) ?: 72,
                            type = p.getOrNull(5)?.lowercase()?.takeIf { it in setOf("tap", "hold", "repeat") } ?: "tap",
                            repeatMs = p.getOrNull(6)?.toLongOrNull()?.coerceIn(20L, 5000L) ?: 100L,
                            label = decode(p.getOrNull(7).orEmpty()).ifBlank { "A" },
                            target = (if (legacy) p.getOrNull(8) else p.getOrNull(8))
                                ?.lowercase()?.takeIf { it in setOf("tap", "hardware") } ?: "tap"
                        ))
                    }
                    "PROFILE" -> name = p.getOrNull(1).orEmpty().replace('/', '|').ifBlank { "Profile" }
                }
            }
            KeymapProfile(name, buttons.take(24))
        }.take(100)
    }
}
