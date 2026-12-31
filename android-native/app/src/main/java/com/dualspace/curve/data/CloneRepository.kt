package com.dualspace.curve.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class CloneRepository(context: Context) {
    private val prefs = context.getSharedPreferences("dualspace_curve_store", Context.MODE_PRIVATE)

    fun loadClones(): List<ClonedApp> {
        val raw = prefs.getString(KEY_CLONES, null) ?: return emptyList()
        return parseClonesJson(raw)
    }

    fun saveClones(clones: List<ClonedApp>) {
        prefs.edit().putString(KEY_CLONES, serializeClonesJson(clones)).apply()
    }

    fun exportBackupJson(clones: List<ClonedApp>, settings: AppSettings): String {
        return JSONObject().apply {
            put("app", "DualSpace Curve")
            put("version", 2)
            put("exportedAt", System.currentTimeMillis())
            put(
                "settings",
                JSONObject().apply {
                    put("language", settings.language.code)
                    put("numeralStyle", settings.numeralStyle.code)
                    put("darkTheme", settings.darkTheme)
                    put("viewMode", settings.viewMode.code)
                    put("sortMode", settings.sortMode.code)
                    put("groupByApp", settings.groupByApp)
                }
            )
            put("clones", JSONArray(serializeClonesJson(clones)))
        }.toString(2)
    }

    fun parseBackupClones(raw: String): List<ClonedApp>? {
        return runCatching {
            val trimmed = raw.trim()
            if (trimmed.startsWith("[")) {
                parseClonesJson(trimmed)
            } else {
                val obj = JSONObject(trimmed)
                val arr = obj.optJSONArray("clones") ?: return null
                parseClonesJson(arr.toString())
            }
        }.getOrNull()
    }

    private fun serializeClonesJson(clones: List<ClonedApp>): String {
        val arr = JSONArray()
        for (c in clones) {
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("packageName", c.packageName)
                    put("appName", c.appName)
                    put("cloneNumber", c.cloneNumber)
                    put("containerUserId", c.containerUserId)
                    put("engineType", c.engineType.code)
                    put("customLabel", c.customLabel)
                    put("description", c.description)
                    put("accountNote", c.accountNote)
                    put("accentHex", c.accentHex)
                    put("pinned", c.pinned)
                    put("hidden", c.hidden)
                    put("createdAt", c.createdAt)
                    put("lastOpenedAt", c.lastOpenedAt ?: JSONObject.NULL)
                }
            )
        }
        return arr.toString()
    }

    private fun parseClonesJson(raw: String): List<ClonedApp> {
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
                            engineType = if (o.optString("engineType") == CloneEngineType.WORK_PROFILE.code) {
                                CloneEngineType.WORK_PROFILE
                            } else {
                                CloneEngineType.VIRTUAL_SANDBOX
                            },
                            customLabel = o.optString("customLabel", ""),
                            description = o.optString("description", ""),
                            accountNote = o.optString("accountNote", ""),
                            accentHex = o.optLong("accentHex", 0xFF3B82F6L),
                            pinned = o.optBoolean("pinned", false),
                            hidden = o.optBoolean("hidden", false),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            lastOpenedAt = if (o.isNull("lastOpenedAt")) null else o.optLong("lastOpenedAt")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun loadSettings(): AppSettings {
        val lang = if (prefs.getString(KEY_LANG, "en") == "bn") AppLanguage.BN else AppLanguage.EN
        val nums = if (prefs.getString(KEY_NUMERALS, "en") == "bn") NumeralStyle.BN else NumeralStyle.EN
        val dark = prefs.getBoolean(KEY_DARK, true)
        val view = if (prefs.getString(KEY_VIEW_MODE, "grid") == "list") ViewMode.LIST else ViewMode.GRID
        val sort = when (prefs.getString(KEY_SORT_MODE, "recent")) {
            "name" -> SortMode.NAME
            "number" -> SortMode.NUMBER
            else -> SortMode.RECENT
        }
        val group = prefs.getBoolean(KEY_GROUP_BY_APP, false)
        return AppSettings(
            language = lang,
            numeralStyle = nums,
            darkTheme = dark,
            viewMode = view,
            sortMode = sort,
            groupByApp = group
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_LANG, settings.language.code)
            .putString(KEY_NUMERALS, settings.numeralStyle.code)
            .putBoolean(KEY_DARK, settings.darkTheme)
            .putString(KEY_VIEW_MODE, settings.viewMode.code)
            .putString(KEY_SORT_MODE, settings.sortMode.code)
            .putBoolean(KEY_GROUP_BY_APP, settings.groupByApp)
            .apply()
    }

    fun loadVaultPin(): String? = prefs.getString(KEY_VAULT_PIN, null)?.takeIf { it.length == 4 }

    fun saveVaultPin(pin: String?) {
        val editor = prefs.edit()
        if (pin.isNullOrBlank()) editor.remove(KEY_VAULT_PIN) else editor.putString(KEY_VAULT_PIN, pin)
        editor.apply()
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
        val sandboxClones = clones.filter { it.engineType == CloneEngineType.VIRTUAL_SANDBOX }
        if (sandboxClones.isEmpty()) return 0
        var max = -1
        for (c in sandboxClones) {
            if (c.containerUserId > max) {
                max = c.containerUserId
            }
        }
        return max + 1
    }

    fun nextSandboxUserIdForPackage(clones: List<ClonedApp>, packageName: String): Int {
        val used = clones
            .filter { it.engineType == CloneEngineType.VIRTUAL_SANDBOX && it.packageName == packageName }
            .map { it.containerUserId }
            .toSet()
        var candidate = 0
        while (candidate in used) candidate++
        return candidate
    }

    private companion object {
        const val KEY_CLONES = "clones_v1"
        const val KEY_LANG = "language_v1"
        const val KEY_NUMERALS = "numerals_v1"
        const val KEY_DARK = "dark_theme_v1"
        const val KEY_VIEW_MODE = "view_mode_v1"
        const val KEY_SORT_MODE = "sort_mode_v1"
        const val KEY_GROUP_BY_APP = "group_by_app_v1"
        const val KEY_VAULT_PIN = "vault_pin_v1"
    }
}
