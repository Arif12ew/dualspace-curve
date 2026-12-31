package com.dualspace.curve.engine

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.dualspace.curve.data.ClonedApp
import com.dualspace.curve.data.EngineMode
import com.dualspace.curve.data.InstalledAppInfo
import com.dualspace.curve.data.SandboxLogger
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
            SandboxLogger.log("GMS", "userId=$userId isSupportGms=$supported")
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
                SandboxLogger.log("GMS", "userId=$userId already installed")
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
            val msg = msgField?.get(res) as? String
            SandboxLogger.log("GMS", "userId=$userId install ok=$ok msg=${msg ?: "none"}")
            if (ok) {
                EngineResult.Success(Unit)
            } else {
                EngineResult.Failure(msg ?: "Could not enable Google Play Services in space #$userId.")
            }
        } catch (e: Throwable) {
            SandboxLogger.log("GMS", "userId=$userId error=${e.javaClass.simpleName}: ${e.message}")
            EngineResult.Failure(e.message ?: "Error enabling Google Play Services.")
        }
    }

    override suspend fun createIsolatedClone(packageName: String, userId: Int): EngineResult<Unit> {
        return try {
            val core = BlackBoxCore.get()
            val meta = describePackage(packageName)
            if (core.isInstalled(packageName, userId)) {
                SandboxLogger.log("Clone", "already installed pkg=$packageName userId=$userId $meta")
                return EngineResult.Success(Unit)
            }

            // Do not auto-install GMS here; keep it opt-in from Settings so non-GMS apps
            // (and devices with incompatible GMS) aren't slowed down or left in a bad state.
            val result = core.installPackageAsUser(packageName, userId)
            SandboxLogger.log("Clone", "install pkg=$packageName userId=$userId success=${result.success} msg=${result.msg ?: "none"} $meta")
            if (result.success) {
                EngineResult.Success(Unit)
            } else {
                EngineResult.Failure(result.msg ?: "Could not clone $packageName into isolated space #$userId.")
            }
        } catch (e: Throwable) {
            SandboxLogger.log("Clone", "install error pkg=$packageName userId=$userId ${e.javaClass.simpleName}: ${e.message}")
            EngineResult.Failure(e.message ?: "Virtual engine error while cloning $packageName.")
        }
    }

    override suspend fun launchClone(clone: ClonedApp): EngineResult<Unit> {
        return try {
            val core = BlackBoxCore.get()
            val userId = clone.containerUserId
            val meta = describePackage(clone.packageName)

            val installedBefore = core.isInstalled(clone.packageName, userId)
            SandboxLogger.log("Launch", "start pkg=${clone.packageName} userId=$userId installed=$installedBefore $meta")

            if (!installedBefore) {
                val installRes = core.installPackageAsUser(clone.packageName, userId)
                SandboxLogger.log("Launch", "auto-install pkg=${clone.packageName} userId=$userId success=${installRes.success} msg=${installRes.msg ?: "none"}")
                if (!installRes.success) {
                    return EngineResult.Failure(
                        installRes.msg ?: "Failed to prepare isolated ${clone.displayTitle}."
                    )
                }
            }

            var launched = core.launchApk(clone.packageName, userId)
            SandboxLogger.log("Launch", "launchApk#1 pkg=${clone.packageName} userId=$userId returned=$launched")
            if (!launched) {
                stopPackageSafe(core, clone.packageName, userId)
                val reinstall = runCatching { core.installPackageAsUser(clone.packageName, userId) }.getOrNull()
                SandboxLogger.log("Launch", "retry reinstall pkg=${clone.packageName} userId=$userId ok=${reinstall?.success} msg=${reinstall?.msg ?: "none"}")
                launched = core.launchApk(clone.packageName, userId)
                SandboxLogger.log("Launch", "launchApk#2 pkg=${clone.packageName} userId=$userId returned=$launched")
            }

            if (launched) {
                EngineResult.Success(Unit)
            } else {
                val isSplit = isSplitApk(clone.packageName)
                val hint = if (isSplit) {
                    "${clone.displayTitle} uses Split APKs and failed to start in Sandbox (check Settings -> Sandbox Log)."
                } else {
                    "Failed to launch ${clone.displayTitle} in space $userId (check Settings -> Sandbox Log)."
                }
                EngineResult.Failure(hint)
            }
        } catch (e: Throwable) {
            SandboxLogger.log("Launch", "error pkg=${clone.packageName} ${e.javaClass.simpleName}: ${e.message}")
            EngineResult.Failure(e.message ?: "Error launching isolated ${clone.displayTitle}.")
        }
    }

    override suspend fun removeClone(packageName: String, userId: Int): EngineResult<Unit> {
        return try {
            BlackBoxCore.get().uninstallPackageAsUser(packageName, userId)
            SandboxLogger.log("Remove", "uninstalled pkg=$packageName userId=$userId")
            EngineResult.Success(Unit)
        } catch (e: Throwable) {
            SandboxLogger.log("Remove", "error pkg=$packageName userId=$userId ${e.javaClass.simpleName}: ${e.message}")
            EngineResult.Failure(e.message ?: "Error removing isolated clone data.")
        }
    }

    private fun stopPackageSafe(core: BlackBoxCore, packageName: String, userId: Int) {
        runCatching {
            val m = core.javaClass.methods.firstOrNull {
                it.name == "stopPackage" &&
                    it.parameterTypes.size == 2 &&
                    it.parameterTypes[0] == String::class.java &&
                    it.parameterTypes[1] == Int::class.javaPrimitiveType
            }
            m?.invoke(core, packageName, userId)
        }
    }

    private fun describePackage(packageName: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            val splits = info.splitSourceDirs?.size ?: 0
            "targetSdk=${info.targetSdkVersion} splits=$splits nativeDir=${info.nativeLibraryDir}"
        }.getOrDefault("meta=unavailable")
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
