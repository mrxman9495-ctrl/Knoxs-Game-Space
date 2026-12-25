package com.xeno.knoxsgamespace.engine

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo

/**
 * Detects installed launcher apps and identifies games.
 * Game heuristic: category == GAME, or package matches a known list.
 * Free Fire / Free Fire MAX are included if installed.
 *
 * Android package-visibility rules may limit the results unless the app
 * declares the appropriate package visibility in its manifest.
 */
class GameLibraryManager(private val ctx: Context) {

    data class GameEntry(
        val packageName: String,
        val label: String,
        val isKnownShooter: Boolean
    )

    private val knownShooters = setOf(
        "com.dts.freefireth",        // Free Fire
        "com.dts.freefiremax",       // Free Fire MAX
        "com.tencent.ig",            // PUBG Mobile
        "com.pubg.krmobile",
        "com.rekoo.pubgm",
        "com.garena.game.kgth"
    )

    fun detectGames(): List<GameEntry> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps: List<ResolveInfo> = try {
            pm.queryIntentActivities(intent, 0)
        } catch (_: Exception) {
            emptyList()
        }

        val entriesByPackage = linkedMapOf<String, GameEntry>()
        for (resolveInfo in apps) {
            val activityInfo = resolveInfo.activityInfo ?: continue
            val packageName = activityInfo.packageName
            val appInfo = try {
                pm.getApplicationInfo(packageName, 0)
            } catch (_: Exception) {
                null
            }

            val isGame = appInfo?.category == ApplicationInfo.CATEGORY_GAME
            val known = packageName in knownShooters
            if (isGame || known) {
                entriesByPackage.putIfAbsent(
                    packageName,
                    GameEntry(
                        packageName = packageName,
                        label = resolveInfo.loadLabel(pm)?.toString()
                            ?.takeIf { it.isNotBlank() } ?: packageName,
                        isKnownShooter = known
                    )
                )
            }
        }

        return entriesByPackage.values.sortedBy { it.label.lowercase() }
    }

    fun launchGame(pkg: String): Boolean {
        return try {
            val launchIntent = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(launchIntent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
