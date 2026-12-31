package com.dualspace.curve.admin

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Receives Android Managed Work Profile lifecycle callbacks.
 * Enables the newly provisioned "DualSpace Work" profile and returns to DualSpace Curve.
 */
class DualSpaceDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return
        val admin = componentName(context)
        runCatching {
            dpm.setProfileName(admin, "DualSpace Work")
            dpm.setProfileEnabled(admin)
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (launchIntent != null) {
            runCatching { context.startActivity(launchIntent) }
        }
    }

    companion object {
        fun componentName(context: Context): ComponentName =
            ComponentName(context, DualSpaceDeviceAdminReceiver::class.java)
    }
}
