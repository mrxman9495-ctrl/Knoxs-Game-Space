package com.xeno.knoxsgamespace.data

data class CrosshairProfile(
    val name: String = "Default",
    val shape: String = "cross", // "cross" | "circle" | "dot" | "t_shape"
    val color: Int = 0xFFFF3B3B.toInt(), // ARGB
    val sizePx: Int = 40,
    val strokePx: Int = 4,
    val alpha: Int = 220,       // 0..255
    val xOffset: Int = 0,
    val yOffset: Int = 0,
    val centered: Boolean = true
)

object CrosshairSerializer {

    fun serialize(list: List<CrosshairProfile>): String {
        return list.joinToString("====") { p ->
            listOf(
                "PROFILE|${esc(p.name)}|${p.shape}|${p.color}|${p.sizePx}|${p.strokePx}|${p.alpha}|${p.xOffset}|${p.yOffset}|${if (p.centered) 1 else 0}"
            ).joinToString("\n")
        }
    }

    fun deserialize(raw: String): List<CrosshairProfile> {
        if (raw.isBlank()) return emptyList()
        return raw.split("====").mapNotNull { block ->
            val line = block.trim().lines().firstOrNull { it.startsWith("PROFILE|") } ?: return@mapNotNull null
            val p = line.split("|")
            CrosshairProfile(
                name = esc(p.getOrNull(1) ?: "Default"),
                shape = p.getOrNull(2) ?: "cross",
                color = p.getOrNull(3)?.toLongOrNull()?.toInt() ?: 0xFFFF3B3B.toInt(),
                sizePx = p.getOrNull(4)?.toIntOrNull() ?: 40,
                strokePx = p.getOrNull(5)?.toIntOrNull() ?: 4,
                alpha = p.getOrNull(6)?.toIntOrNull() ?: 220,
                xOffset = p.getOrNull(7)?.toIntOrNull() ?: 0,
                yOffset = p.getOrNull(8)?.toIntOrNull() ?: 0,
                centered = p.getOrNull(9) == "1"
            )
        }
    }

    private fun esc(s: String) = s.replace("|", "/").replace("\n", " ")
}