package com.dualspace.curve.admin

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager

data class WorkProfileStatus(
    val hasProfile: Boolean,
    val isProfileOwner: Boolean,
    val provisioningAllowed: Boolean
)

/**
 * Official Android Work Profile (Managed Profile) helper for OS-level app isolation.
 * Apps running inside a Work Profile execute natively with zero virtualization overhead
 * (ideal for Facebook, Brave, Chrome, Trust Wallet, and banking apps).
 */
object WorkProfileHelper {

    fun getSecondaryProfiles(context: Context): List<UserHandle> {
        val userManager = context.getSystemService(UserManager::class.java) ?: return emptyList()
        val myHandle = Process.myUserHandle()
        return runCatching {
            userManager.userProfiles.filter { it != myHandle }
        }.getOrDefault(emptyList())
    }

    fun getStatus(context: Context): WorkProfileStatus {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        val hasProfile = getSecondaryProfiles(context).isNotEmpty()
        val isOwner = runCatching {
            dpm?.isProfileOwnerApp(context.packageName) == true
        }.getOrDefault(false)
        val allowed = runCatching {
            dpm?.isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE) == true
        }.getOrDefault(false)
        return WorkProfileStatus(
            hasProfile = hasProfile || isOwner,
            isProfileOwner = isOwner,
            provisioningAllowed = allowed
        )
    }

    fun isAppInstalledInWorkProfile(context: Context, packageName: String): Boolean {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return false
        return getSecondaryProfiles(context).any { profile ->
            runCatching { launcherApps.getActivityList(packageName, profile).isNotEmpty() }
                .getOrDefault(false)
        }
    }

    fun installExistingAppInWorkProfile(context: Context, packageName: String): Result<Unit> {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
            ?: return Result.failure(IllegalStateException("DevicePolicyManager unavailable."))
        if (isAppInstalledInWorkProfile(context, packageName)) {
            return Result.success(Unit)
        }
        if (!dpm.isProfileOwnerApp(context.packageName)) {
            return Result.failure(
                IllegalStateException(
                    "DualSpace is not the owner of the Work Profile. Install the app inside your Work Profile manually, or switch this clone to Virtual Sandbox."
                )
            )
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return Result.failure(
                IllegalStateException(
                    "Automatic Work Profile cloning requires Android 9+. Install the app inside the Work Profile Play Store."
                )
            )
        }
        return runCatching {
            val admin = DualSpaceDeviceAdminReceiver.componentName(context)
            val ok = dpm.installExistingPackage(admin, packageName)
            if (!ok) {
                error("Android could not enable $packageName inside the Work Profile.")
            }
        }
    }

    fun launchAppInWorkProfile(context: Context, packageName: String): Boolean {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return false
        for (profile in getSecondaryProfiles(context)) {
            val entry = runCatching {
                launcherApps.getActivityList(packageName, profile).firstOrNull()
            }.getOrNull()
            if (entry != null) {
                return runCatching {
                    launcherApps.startMainActivity(entry.componentName, profile, null, null)
                    true
                }.getOrDefault(false)
            }
        }
        return false
    }

    fun createProvisionIntent(context: Context): Intent {
        return Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
            putExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                DualSpaceDeviceAdminReceiver.componentName(context)
            )
        }
    }
}
