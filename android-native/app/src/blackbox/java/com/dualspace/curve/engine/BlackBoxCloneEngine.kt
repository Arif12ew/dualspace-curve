package com.dualspace.curve.engine

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.dualspace.curve.data.ClonedApp
import com.dualspace.curve.data.EngineMode
import com.dualspace.curve.data.InstalledAppInfo
import top.niunaijun.blackbox.BlackBoxCore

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

    override suspend fun installGms(userId: Int): EngineResult<Unit> {
        return try {
            val core = BlackBoxCore.get()
            val supportMethod = core.javaClass.methods.firstOrNull {
                it.name == "isSupportGms" && it.parameterTypes.isEmpty()
            }
            val supported = (supportMethod?.invoke(core) as? Boolean) ?: true
            if (!supported) {
                return EngineResult.Failure("This device/engine build does not support virtual GMS.")
            }

            val isInstalledMethod = core.javaClass.methods.firstOrNull {
                it.name == "isInstallGms" &&
                    it.parameterTypes.size == 1 &&
                    it.parameterTypes[0] == Int::class.javaPrimitiveType
            }
            val already = (isInstalledMethod?.invoke(core, userId) as? Boolean) ?: false
            if (already) {
                return EngineResult.Success(Unit)
            }

            val installMethod = core.javaClass.methods.firstOrNull {
                it.name == "installGms" &&
                    it.parameterTypes.size == 1 &&
                    it.parameterTypes[0] == Int::class.javaPrimitiveType
            } ?: return EngineResult.Failure("GMS installer API not found in BlackBox core.")

            val res = installMethod.invoke(core, userId)
            val successField = res?.javaClass?.fields?.firstOrNull { it.name == "success" }
            val msgField = res?.javaClass?.fields?.firstOrNull { it.name == "msg" }
            val ok = when {
                res is Boolean -> res
                successField != null -> (successField.get(res) as? Boolean) ?: true
                else -> true
            }
            if (ok) {
                EngineResult.Success(Unit)
            } else {
                val msg = msgField?.get(res) as? String
                EngineResult.Failure(msg ?: "Could not enable Google Play Services in space #$userId.")
            }
        } catch (e: Throwable) {
            EngineResult.Failure(e.message ?: "Error enabling Google Play Services.")
        }
    }

    override suspend fun createIsolatedClone(packageName: String, userId: Int): EngineResult<Unit> {
        return try {
            val core = BlackBoxCore.get()
            if (core.isInstalled(packageName, userId)) {
                return EngineResult.Success(Unit)
            }
            // Best-effort GMS setup inside the container so Play-dependent apps work better.
            runCatching { installGms(userId) }

            val result = core.installPackageAsUser(packageName, userId)
            if (result.success) {
                EngineResult.Success(Unit)
            } else {
                EngineResult.Failure(result.msg ?: "Could not clone $packageName into isolated space #$userId.")
            }
        } catch (e: Throwable) {
            EngineResult.Failure(e.message ?: "Virtual engine error while cloning $packageName.")
        }
    }

    override suspend fun launchClone(clone: ClonedApp): EngineResult<Unit> {
        return try {
            val core = BlackBoxCore.get()
            val userId = clone.containerUserId

            if (!core.isInstalled(clone.packageName, userId)) {
                val installRes = core.installPackageAsUser(clone.packageName, userId)
                if (!installRes.success) {
                    return EngineResult.Failure(
                        installRes.msg ?: "Failed to prepare isolated ${clone.displayTitle}."
                    )
                }
            }

            // First launch attempt
            var launched = core.launchApk(clone.packageName, userId)
            if (!launched) {
                // Retry once after ensuring GMS & reinstalling the virtual entry cleanly
                runCatching { installGms(userId) }
                runCatching { core.installPackageAsUser(clone.packageName, userId) }
                launched = core.launchApk(clone.packageName, userId)
            }

            if (launched) {
                EngineResult.Success(Unit)
            } else {
                val isSplit = isSplitApk(clone.packageName)
                val hint = if (isSplit) {
                    "${clone.displayTitle} uses Split APKs/isolated processes and failed to start in sandbox (try Lite version or enable GMS in Settings)."
                } else {
                    "Failed to launch ${clone.displayTitle} in space $userId. Try enabling GMS in Settings or using the Lite version."
                }
                EngineResult.Failure(hint)
            }
        } catch (e: Throwable) {
            EngineResult.Failure(e.message ?: "Error launching isolated ${clone.displayTitle}.")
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

    private fun isSplitApk(packageName: String): Boolean {
        return runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            !info.splitSourceDirs.isNullOrEmpty()
        }.getOrDefault(false)
    }

    private fun pickAccentForPackage(pkg: String): Long = when {
        pkg.contains("whatsapp") -> 0xFF16A34AL
        pkg.contains("facebook") -> 0xFF2563EBL
        pkg.contains("messenger") || pkg.contains("orca") -> 0xFF0EA5E9L
        pkg.contains("telegram") -> 0xFF0284C7L
        pkg.contains("instagram") -> 0xFFE11D48L
        pkg.contains("youtube") -> 0xFFDC2626L
        pkg.contains("gmail") || pkg.contains(".gm") -> 0xFFEA580CL
        pkg.contains("discord") -> 0xFF4F46E5L
        pkg.contains("freefire") || pkg.contains("pubg") -> 0xFFD97706L
        else -> 0xFF3B82F6L
    }
}
