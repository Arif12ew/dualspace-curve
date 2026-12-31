package com.dualspace.curve.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Zero-overhead local storage using SharedPreferences + org.json (no reflection/Room startup hit).
 */
class CloneRepository(context: Context) {
    private val prefs = context.getSharedPreferences("dualspace_curve_store", Context.MODE_PRIVATE)

    fun loadClones(): List<ClonedApp> {
        val raw = prefs.getString(KEY_CLONES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ClonedApp(
                            id = o.getString("id"),
                            packageName = o.getString("packageName"),
                            appName = o.getString("appName"),
                            cloneNumber = o.getInt("cloneNumber"),
                            containerUserId = o.getInt("containerUserId"),
                            customLabel = o.optString("customLabel", ""),
                            description = o.optString("description", ""),
                            accountNote = o.optString("accountNote", ""),
                            accentHex = o.optLong("accentHex", 0xFF3B82F6),
                            pinned = o.optBoolean("pinned", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            lastOpenedAt = if (o.isNull("lastOpenedAt")) null else o.optLong("lastOpenedAt")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveClones(clones: List<ClonedApp>) {
        val arr = JSONArray()
        for (c in clones) {
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("packageName", c.packageName)
                    put("appName", c.appName)
                    put("cloneNumber", c.cloneNumber)
                    put("containerUserId", c.containerUserId)
                    put("customLabel", c.customLabel)
                    put("description", c.description)
                    put("accountNote", c.accountNote)
                    put("accentHex", c.accentHex)
                    put("pinned", c.pinned)
                    put("createdAt", c.createdAt)
                    put("lastOpenedAt", c.lastOpenedAt ?: JSONObject.NULL)
                }
            )
        }
        prefs.edit().putString(KEY_CLONES, arr.toString()).apply()
    }

    fun loadLanguage(): AppLanguage =
        if (prefs.getString(KEY_LANG, "en") == "bn") AppLanguage.BN else AppLanguage.EN

    fun saveLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANG, language.code).apply()
    }

    fun loadDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK, true)

    fun saveDarkTheme(dark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK, dark).apply()
    }

    fun nextCloneNumber(clones: List<ClonedApp>, packageName: String): Int {
        var max = 0
        for (c in clones) {
            if (c.packageName == packageName && c.cloneNumber > max) {
                max = c.cloneNumber
            }
        }
        return max + 1
    }

    fun nextContainerUserId(clones: List<ClonedApp>): Int {
        if (clones.isEmpty()) return 0
        var max = -1
        for (c in clones) {
            if (c.containerUserId > max) {
                max = c.containerUserId
            }
        }
        return max + 1
    }

    private companion object {
        const val KEY_CLONES = "clones_v1"
        const val KEY_LANG = "language_v1"
        const val KEY_DARK = "dark_theme_v1"
    }
}
