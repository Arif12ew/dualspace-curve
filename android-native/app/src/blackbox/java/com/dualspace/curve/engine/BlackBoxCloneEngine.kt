package com.dualspace.curve.engine

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.dualspace.curve.data.ClonedApp
import com.dualspace.curve.data.EngineMode
import com.dualspace.curve.data.InstalledAppInfo
import top.niunaijun.blackbox.BlackBoxCore

/**
 * Real multi-instance virtualization engine backed by BlackBoxCore (:Bcore).
 *
 * Each clone gets its own isolated containerUserId (0, 1, 2...) with a separate data
 * directory and login state — launching a clone runs ONLY the virtualized instance,
 * never the phone's original host app.
 */
class BlackBoxCloneEngine(
    private val context: Context
) : CloneEngine {

    override val mode: EngineMode = EngineMode.VIRTUAL_SANDBOX

    private val packageManager: PackageManager = context.packageManager

    override fun getInstalledApps(): List<InstalledAppInfo> {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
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
        return try {
            val core = BlackBoxCore.get()
            if (core.isInstalled(packageName, userId)) {
                return EngineResult.Success(Unit)
            }
            val result = core.installPackageAsUser(packageName, userId)
            if (result.success) {
                EngineResult.Success(Unit)
            } else {
                EngineResult.Failure(result.msg ?: "Could not clone $packageName into isolated container #$userId.")
            }
        } catch (e: Throwable) {
            EngineResult.Failure(e.message ?: "Virtual engine error while cloning $packageName.")
        }
    }

    override suspend fun launchClone(clone: ClonedApp): EngineResult<Unit> {
        return try {
            val core = BlackBoxCore.get()
            if (!core.isInstalled(clone.packageName, clone.containerUserId)) {
                val installRes = core.installPackageAsUser(clone.packageName, clone.containerUserId)
                if (!installRes.success) {
                    return EngineResult.Failure(
                        installRes.msg ?: "Failed to prepare isolated clone ${clone.displayTitle}."
                    )
                }
            }
            val launched = core.launchApk(clone.packageName, clone.containerUserId)
            if (launched) {
                EngineResult.Success(Unit)
            } else {
                EngineResult.Failure("Failed to launch isolated ${clone.displayTitle} (space ${clone.containerUserId}).")
            }
        } catch (e: Throwable) {
            EngineResult.Failure(e.message ?: "Error launching isolated clone ${clone.displayTitle}.")
        }
    }

    override suspend fun removeClone(packageName: String, userId: Int): EngineResult<Unit> {
        return try {
            BlackBoxCore.get().uninstallPackageAsUser(packageName, userId)
            EngineResult.Success(Unit)
        } catch (e: Throwable) {
            EngineResult.Failure(e.message ?: "Error removing isolated clone data.")
        }
    }

    private fun pickAccentForPackage(pkg: String): Long = when {
        pkg.contains("whatsapp") -> 0xFF16A34A
        pkg.contains("facebook") -> 0xFF2563EB
        pkg.contains("messenger") || pkg.contains("orca") -> 0xFF0EA5E9
        pkg.contains("telegram") -> 0xFF0284C7
        pkg.contains("instagram") -> 0xFFE11D48
        pkg.contains("youtube") -> 0xFFDC2626
        pkg.contains("gmail") || pkg.contains(".gm") -> 0xFFEA580C
        pkg.contains("discord") -> 0xFF4F46E5
        pkg.contains("freefire") || pkg.contains("pubg") -> 0xFFD97706
        else -> 0xFF3B82F6
    }
}
