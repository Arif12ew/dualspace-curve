package com.dualspace.curve.data

import androidx.compose.runtime.Immutable

enum class AppLanguage(val code: String) {
    EN("en"),
    BN("bn")
}

enum class EngineMode {
    /** Real isolated app instances via a plugged-in Android virtualization engine SDK. */
    VIRTUAL_SANDBOX,
    /** Official Android managed/work profile isolation via LauncherApps + UserManager. */
    MANAGED_PROFILE
}

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val accentHex: Long = 0xFF3B82F6
)

@Immutable
data class ClonedApp(
    val id: String,
    val packageName: String,
    val appName: String,
    val cloneNumber: Int,
    /** Virtual container userId (0, 1, 2...) used by the virtualization engine or profile handle. */
    val containerUserId: Int,
    val customLabel: String = "",
    val description: String = "",
    val accountNote: String = "",
    val accentHex: Long = 0xFF3B82F6,
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long? = null
) {
    val displayTitle: String
        get() = customLabel.trim().ifEmpty { appName }

    fun formattedNumber(language: AppLanguage): String {
        val raw = cloneNumber.toString()
        if (language == AppLanguage.EN) return "#$raw"
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val converted = buildString {
            for (ch in raw) {
                append(if (ch in '0'..'9') bnDigits[ch - '0'] else ch)
            }
        }
        return "নং $converted"
    }
}
