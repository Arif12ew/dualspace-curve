package com.dualspace.curve.data

import androidx.compose.runtime.Immutable

enum class AppLanguage(val code: String) {
    EN("en"),
    BN("bn")
}

enum class NumeralStyle(val code: String) {
    EN("en"),
    BN("bn")
}

enum class ViewMode(val code: String) {
    GRID("grid"),
    LIST("list")
}

enum class SortMode(val code: String) {
    RECENT("recent"),
    NAME("name"),
    NUMBER("number")
}

enum class FilterMode {
    ALL,
    PINNED,
    WITH_NOTE
}

enum class AppTab {
    SPACE,
    APPS,
    VAULT,
    SETTINGS
}

enum class EngineMode {
    VIRTUAL_SANDBOX,
    MANAGED_PROFILE
}

enum class CloneEngineType(val code: String) {
    WORK_PROFILE("work_profile"),
    VIRTUAL_SANDBOX("virtual_sandbox")
}

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val accentHex: Long = 0xFF3B82F6L
)

@Immutable
data class AppSettings(
    val language: AppLanguage = AppLanguage.EN,
    val numeralStyle: NumeralStyle = NumeralStyle.EN,
    val darkTheme: Boolean = true,
    val viewMode: ViewMode = ViewMode.GRID,
    val sortMode: SortMode = SortMode.RECENT,
    val groupByApp: Boolean = false
)

@Immutable
data class ClonedApp(
    val id: String,
    val packageName: String,
    val appName: String,
    val cloneNumber: Int,
    val containerUserId: Int,
    val engineType: CloneEngineType = CloneEngineType.VIRTUAL_SANDBOX,
    val customLabel: String = "",
    val description: String = "",
    val accountNote: String = "",
    val accentHex: Long = 0xFF3B82F6L,
    val pinned: Boolean = false,
    val hidden: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long? = null
) {
    val displayTitle: String
        get() = customLabel.trim().ifEmpty { appName }

    fun formattedNumber(language: AppLanguage, numeralStyle: NumeralStyle = NumeralStyle.EN): String {
        val digits = formatDigits(cloneNumber, numeralStyle)
        return if (language == AppLanguage.BN) "নং $digits" else "#$digits"
    }
}

fun formatDigits(value: Int, style: NumeralStyle): String {
    val raw = value.toString()
    if (style == NumeralStyle.EN) return raw
    val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return buildString(raw.length) {
        for (ch in raw) {
            append(if (ch in '0'..'9') bnDigits[ch - '0'] else ch)
        }
    }
}
