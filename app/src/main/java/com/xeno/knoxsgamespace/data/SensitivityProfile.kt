package com.xeno.knoxsgamespace.data

/**
 * Sensitivity profile.
 *
 * IMPORTANT TRUTH: Android does not allow an app to modify another app's
 * internal sensitivity settings. These profiles are SAVED REFERENCE VALUES
 * only. They do not alter Free Fire (or any other game) internals.
 */
data class SensitivityProfile(
    val name: String,
    val general: Int,
    val redDot: Int,
    val scope2x: Int,
    val scope4x: Int,
    val sniper: Int,
    val freeLook: Int
)

object SensitivitySerializer {

    fun serialize(list: List<SensitivityProfile>): String =
        list.joinToString("====") { p ->
            listOf(
                "PROFILE|${esc(p.name)}|${p.general}|${p.redDot}|${p.scope2x}|${p.scope4x}|${p.sniper}|${p.freeLook}"
            ).joinToString("\n")
        }

    fun deserialize(raw: String): List<SensitivityProfile> {
        if (raw.isBlank()) return emptyList()
        return raw.split("====").mapNotNull { block ->
            val line = block.trim().lines().firstOrNull { it.startsWith("PROFILE|") } ?: return@mapNotNull null
            val p = line.split("|")
            SensitivityProfile(
                name = esc(p.getOrNull(1) ?: "Default"),
                general = p.getOrNull(2)?.toIntOrNull() ?: 100,
                redDot = p.getOrNull(3)?.toIntOrNull() ?: 100,
                scope2x = p.getOrNull(4)?.toIntOrNull() ?: 100,
                scope4x = p.getOrNull(5)?.toIntOrNull() ?: 100,
                sniper = p.getOrNull(6)?.toIntOrNull() ?: 100,
                freeLook = p.getOrNull(7)?.toIntOrNull() ?: 100
            )
        }
    }

    private fun esc(s: String) = s.replace("|", "/").replace("\n", " ")
}
