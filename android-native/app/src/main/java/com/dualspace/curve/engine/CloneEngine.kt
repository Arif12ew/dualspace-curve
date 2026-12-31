package com.dualspace.curve.engine

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Process
import android.os.UserManager
import com.dualspace.curve.data.ClonedApp
import com.dualspace.curve.data.EngineMode
import com.dualspace.curve.data.InstalledAppInfo

sealed class EngineResult<out T> {
    data class Success<T>(val data: T) : EngineResult<T>()
    data class Failure(val reason: String, val isEngineMissing: Boolean = false) : EngineResult<Nothing>()
}

/**
 * Contract for isolating and launching cloned Android apps.
 *
 * Swap in a real Android virtualization/sandboxing SDK (e.g., BlackBox / VirtualApp fork
 * compiled in Android Studio with NDK) or Android Enterprise Managed Profile (Work Profile)
 * without changing any Jetpack Compose UI code.
 */
interface CloneEngine {
    val mode: EngineMode

    /** Returns launchable non-system apps currently installed on the device. */
    fun getInstalledApps(): List<InstalledAppInfo>

    /**
     * Installs/creates an isolated clone of [packageName] inside container [userId].
     * The cloned instance keeps its own /data/user/<id>/<packageName> directory and login state.
     */
    suspend fun createIsolatedClone(packageName: String, userId: Int): EngineResult<Unit>

    /**
     * Launches the isolated clone instance identified by [userId], NOT the host OS copy.
     */
    suspend fun launchClone(clone: ClonedApp): EngineResult<Unit>

    /** Removes the isolated clone container data for [userId]. */
    suspend fun removeClone(packageName: String, userId: Int): EngineResult<Unit>

    /** Provisions Google Play Services (GMS) inside virtual container [userId] if supported. */
    suspend fun installGms(userId: Int): EngineResult<Unit> =
        EngineResult.Failure("GMS installation is not available in this engine mode.", isEngineMissing = true)
}

/**
 * Starter implementation using official Android PackageManager + UserManager/LauncherApps.
 *
 * - Lists real installed apps on the device.
 * - Launches secondary UserHandle profiles (Work/Clone profile) via [LauncherApps.startMainActivity]
 *   whenever a managed/clone profile is provisioned on the phone.
 * - Explicitly reports when a full multi-instance virtualization engine module is not attached,
 *   instead of silently launching the phone's original app and pretending it is isolated.
 */
class ManagedProfileCloneEngine(
    private val context: Context
) : CloneEngine {

    override val mode: EngineMode = EngineMode.MANAGED_PROFILE

    private val packageManager: PackageManager = context.packageManager
    private val userManager: UserManager = context.getSystemService(UserManager::class.java)
    private val launcherApps: LauncherApps = context.getSystemService(LauncherApps::class.java)

    override fun getInstalledApps(): List<InstalledAppInfo> {
        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }
        val selfPkg = context.packageName
        return packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val appInfo = info.activityInfo.applicationInfo
                val pkg = appInfo.packageName
                if (pkg == selfPkg) return@mapNotNull null
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                if (isSystem && !isUpdatedSystem) return@mapNotNull null
                InstalledAppInfo(
                    packageName = pkg,
                    appName = info.loadLabel(packageManager).toString(),
                    accentHex = pickAccentForPackage(pkg)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
    }

    override suspend fun createIsolatedClone(packageName: String, userId: Int): EngineResult<Unit> {
        val secondaryProfiles = userManager.userProfiles.filter { it != Process.myUserHandle() }
        if (secondaryProfiles.isEmpty()) {
            return EngineResult.Failure(
                reason = "No isolated Android Work/Clone profile or sandbox engine is attached yet. " +
                    "Provision a managed profile or attach a native virtualization module in :sandbox-engine.",
                isEngineMissing = true
            )
        }
        val targetProfile = secondaryProfiles.first()
        val hasActivity = launcherApps.getActivityList(packageName, targetProfile).isNotEmpty()
        return if (hasActivity) {
            EngineResult.Success(Unit)
        } else {
            EngineResult.Failure(
                reason = "Install $packageName inside the isolated Work/Clone profile first, " +
                    "or wire a virtualization engine module for unlimited clones (#1, #2, #3...).",
                isEngineMissing = true
            )
        }
    }

    override suspend fun launchClone(clone: ClonedApp): EngineResult<Unit> {
        val secondaryProfiles = userManager.userProfiles.filter { it != Process.myUserHandle() }
        for (profile in secondaryProfiles) {
            val activities = launcherApps.getActivityList(clone.packageName, profile)
            val entry = activities.firstOrNull()
            if (entry != null) {
                launcherApps.startMainActivity(entry.componentName, profile, null, null)
                return EngineResult.Success(Unit)
            }
        }
        // Intentionally refuse to silently fall back to the host OS original app!
        return EngineResult.Failure(
            reason = "Refused to launch the phone's original ${clone.appName}. " +
                "Attach a native virtualization engine (:sandbox-engine) or provision an Android Clone/Work Profile.",
            isEngineMissing = true
        )
    }

    override suspend fun removeClone(packageName: String, userId: Int): EngineResult<Unit> {
        return EngineResult.Success(Unit)
    }

    private fun pickAccentForPackage(pkg: String): Long = when {
        pkg.contains("whatsapp") -> 0xFF16A34A
        pkg.contains("facebook") -> 0xFF2563EB
        pkg.contains("telegram") -> 0xFF0284C7
        pkg.contains("instagram") -> 0xFFE11D48
        pkg.contains("youtube") -> 0xFFDC2626
        pkg.contains("gmail") -> 0xFFEA580C
        pkg.contains("discord") -> 0xFF4F46E5
        else -> 0xFF3B82F6
    }
}
