package com.banana.booster.core

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences

object Prefs {
    private const val PREF_NAME = "banana_booster_prefs"

    const val ACTION_PREFS_CHANGED = "com.banana.booster.PREFS_CHANGED"

    private fun sp(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isServiceEnabled(ctx: Context): Boolean = sp(ctx).getBoolean("service_enabled", false)
    fun setServiceEnabled(ctx: Context, v: Boolean) {
        sp(ctx).edit().putBoolean("service_enabled", v).apply()
    }

    fun getMode(ctx: Context): String = sp(ctx).getString("mode", "seimbang") ?: "seimbang"
    fun setMode(ctx: Context, mode: String) {
        sp(ctx).edit().putString("mode", mode).apply()
    }

    fun getSide(ctx: Context): String = sp(ctx).getString("side", "kiri") ?: "kiri"
    fun setSide(ctx: Context, v: String) {
        sp(ctx).edit().putString("side", v).apply()
    }

    fun getYPreset(ctx: Context): Int = sp(ctx).getInt("y_preset", 1)
    fun setYPreset(ctx: Context, v: Int) {
        sp(ctx).edit().putInt("y_preset", v).remove("handle_y_ratio").apply()
    }

    fun getHandleYRatio(ctx: Context): Float? {
        val s = sp(ctx)
        return if (s.contains("handle_y_ratio")) s.getFloat("handle_y_ratio", 0.4f) else null
    }

    fun setHandleYRatio(ctx: Context, ratio: Float) {
        sp(ctx).edit().putFloat("handle_y_ratio", ratio.coerceIn(0f, 1f)).apply()
    }

    fun getAlpha(ctx: Context): Int = sp(ctx).getInt("alpha", 95).coerceIn(40, 100)
    fun setAlpha(ctx: Context, v: Int) {
        sp(ctx).edit().putInt("alpha", v.coerceIn(40, 100)).apply()
    }

    fun getSize(ctx: Context): Int = sp(ctx).getInt("size", 100).coerceIn(70, 120)
    fun setSize(ctx: Context, v: Int) {
        sp(ctx).edit().putInt("size", v.coerceIn(70, 120)).apply()
    }

    fun getRadius(ctx: Context): Int = sp(ctx).getInt("radius", 16).coerceIn(0, 28)
    fun setRadius(ctx: Context, v: Int) {
        sp(ctx).edit().putInt("radius", v.coerceIn(0, 28)).apply()
    }

    fun getThermalLimit(ctx: Context): Int = sp(ctx).getInt("thermal_limit", 75).coerceIn(55, 100)
    fun setThermalLimit(ctx: Context, v: Int) {
        sp(ctx).edit().putInt("thermal_limit", v.coerceIn(55, 100)).apply()
    }

    fun getAccent(ctx: Context): Int = sp(ctx).getInt("accent", 0xFFF4C832.toInt())
    fun setAccent(ctx: Context, color: Int) {
        sp(ctx).edit().putInt("accent", color).apply()
    }

    fun isAutoCollapse(ctx: Context): Boolean = sp(ctx).getBoolean("auto_collapse", false)
    fun setAutoCollapse(ctx: Context, v: Boolean) {
        sp(ctx).edit().putBoolean("auto_collapse", v).apply()
    }

    fun isAlwaysShow(ctx: Context): Boolean = sp(ctx).getBoolean("always_show", true)
    fun setAlwaysShow(ctx: Context, v: Boolean) {
        sp(ctx).edit().putBoolean("always_show", v).apply()
    }

    fun isTabVisible(ctx: Context, tab: String): Boolean =
        sp(ctx).getBoolean("tab_$tab", true)

    fun setTabVisible(ctx: Context, tab: String, v: Boolean) {
        sp(ctx).edit().putBoolean("tab_$tab", v).apply()
    }

    fun isAdvEnabled(ctx: Context, key: String, def: Boolean = false): Boolean =
        sp(ctx).getBoolean("adv_$key", def)

    fun setAdvEnabled(ctx: Context, key: String, v: Boolean) {
        sp(ctx).edit().putBoolean("adv_$key", v).apply()
    }

    fun getGames(ctx: Context): Set<String> =
        sp(ctx).getStringSet("games", emptySet()) ?: emptySet()

    fun setGames(ctx: Context, pkgs: Set<String>) {
        sp(ctx).edit().putStringSet("games", pkgs.toSet()).apply()
    }

    private val preferredFloatPackages = listOf(
        "com.whatsapp",
        "org.telegram.messenger",
        "com.discord",
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.google.android.keep",
        "com.google.android.calculator",
        "com.android.calculator2",
        "com.google.android.youtube",
        "com.android.deskclock",
        "com.google.android.deskclock",
        "com.android.settings"
    )

    private fun seedInstalledFloatApps(ctx: Context): List<String> {
        return try {
            val pm = ctx.packageManager
            val picked = LinkedHashSet<String>()
            for (pkg in preferredFloatPackages) {
                if (pkg != ctx.packageName && pm.getLaunchIntentForPackage(pkg) != null) {
                    picked.add(pkg)
                    if (picked.size >= 4) break
                }
            }
            if (picked.size < 4) {
                val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                pm.queryIntentActivities(launcher, 0)
                    .asSequence()
                    .map { it.activityInfo.packageName }
                    .filter { it != ctx.packageName }
                    .distinct()
                    .forEach { pkg ->
                        if (picked.size < 4) picked.add(pkg)
                    }
            }
            picked.toList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun getFloatApps(ctx: Context): List<String> {
        val prefs = sp(ctx)
        if (!prefs.contains("float_apps")) {
            val seeded = seedInstalledFloatApps(ctx)
            setFloatApps(ctx, seeded)
            return seeded
        }
        val raw = prefs.getString("float_apps", "") ?: ""
        val rawTokens = raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val filtered = rawTokens.filter { !it.startsWith("mini:") }
        if (rawTokens.isNotEmpty() && filtered.isEmpty()) {
            val seeded = seedInstalledFloatApps(ctx)
            setFloatApps(ctx, seeded)
            return seeded
        }
        if (filtered.size != rawTokens.size) {
            setFloatApps(ctx, filtered)
        }
        return filtered
    }

    fun setFloatApps(ctx: Context, apps: List<String>) {
        sp(ctx).edit().putString("float_apps", apps.filter { !it.startsWith("mini:") }.joinToString(",")).apply()
    }

    fun getCoolingUntil(ctx: Context): Long = sp(ctx).getLong("cooling_until", 0L)
    fun setCoolingUntil(ctx: Context, ts: Long) {
        sp(ctx).edit().putLong("cooling_until", ts).apply()
    }

    fun resetSidebarDefaults(ctx: Context) {
        sp(ctx).edit()
            .putString("side", "kiri")
            .putInt("y_preset", 1)
            .remove("handle_y_ratio")
            .putInt("alpha", 95)
            .putInt("size", 100)
            .putInt("radius", 16)
            .putInt("thermal_limit", 75)
            .putInt("accent", 0xFFF4C832.toInt())
            .putBoolean("auto_collapse", false)
            .putBoolean("always_show", true)
            .putBoolean("tab_booster", true)
            .putBoolean("tab_music", true)
            .putBoolean("tab_adv", true)
            .putBoolean("tab_apps", true)
            .apply()
    }
}
