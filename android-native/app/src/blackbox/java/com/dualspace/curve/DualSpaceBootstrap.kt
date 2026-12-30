package com.dualspace.curve

import android.content.Context
import com.dualspace.curve.engine.BlackBoxCloneEngine
import com.dualspace.curve.engine.CloneEngine
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.app.configuration.ClientConfiguration

object DualSpaceBootstrap {
    fun attachBaseContext(base: Context) {
        try {
            BlackBoxCore.get().doAttachBaseContext(base, object : ClientConfiguration() {
                override fun getHostPackageName(): String = base.packageName
            })
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun onCreate() {
        try {
            BlackBoxCore.get().doCreate()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun createEngine(context: Context): CloneEngine = BlackBoxCloneEngine(context)
}
